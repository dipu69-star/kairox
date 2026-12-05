package com.example.ui.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import com.example.BuildConfig
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.SupportMessage
import com.example.data.model.SupportSenders
import com.example.data.model.SupportTicket
import com.example.data.remote.CatalogRepository
import com.example.data.remote.GeminiSupportBrain
import com.example.data.remote.SupportRepository
import com.example.data.remote.SupportTranscriptLine
import com.example.ui.support.KaiSupportBot
import com.example.ui.support.SupportAction
import com.example.ui.support.SupportAnswerSource
import com.example.ui.support.SupportChatTurn
import com.example.ui.support.SupportLang
import com.example.ui.support.SupportStrings
import com.example.ui.support.SupportTopic
import com.example.ui.support.detectSupportLang
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** One bubble in the bot chat (local UI state; persisted only as a ticket transcript). */
data class SupportChatMessage(
    val id: Long,
    val sender: String,
    val text: String,
    val actions: List<SupportAction> = emptyList(),
    val topicId: String? = null,
    val showFeedback: Boolean = false,
    val showTopicChips: Boolean = false,
    /** Language of this bot message — drives the "Did this solve it?" prompt under it. */
    val lang: SupportLang = SupportLang.EN,
    /** True for the transient "Kai is typing…" placeholder while the AI brain answers. */
    val isTyping: Boolean = false
)

/** Prefilled values for the escalation (ticket) form. */
data class TicketFormPrefill(
    val summary: String = "",
    val details: String = ""
)

/** One-shot events the Support screen must act on with composition context. */
sealed interface SupportUiEvent {
    /** A newer build exists: surface the shell-level AppUpdateGate prompt. */
    data object TriggerUpdatePrompt : SupportUiEvent

    /** Navigate to the real in-app Settings screen. */
    data object OpenSettings : SupportUiEvent

    /** Open the escalation form (optionally prefilled). */
    data class OpenTicketForm(val prefill: TicketFormPrefill) : SupportUiEvent

    /** A ticket was created: switch to My Tickets and open its thread. */
    data class TicketCreated(val ticketId: String) : SupportUiEvent

    data class ShowToast(val message: String) : SupportUiEvent
}

/**
 * "Need Help" assistant (1.7.5): the Kai bot chat, its real device
 * actions (cache clear, update check, connection test), the optional
 * Gemini AI brain for open-ended questions, and the human support
 * tickets behind it (supportTickets, rules v13).
 *
 * Answer order for free text: prepared topic (with its real action
 * buttons) → AI brain when enabled by appSettings/supportConfig →
 * prepared fallback. The user only ever sees friendly bot text —
 * AI/network failures degrade silently to the fallback.
 *
 * Language: prepared answers are carried in English and Bangla; the
 * conversation language follows the user's own messages (Bengali
 * script selects Bangla) and the AI is instructed to reply in
 * whatever language the user wrote in.
 *
 * Guests are fully supported: their tickets use userId "guest" + a
 * DataStore-kept token, and the created ticket ids are kept in
 * DataStore so the threads can be read back by document id.
 */
class SupportViewModel(
    application: Application,
    private val repository: SupportRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val currentUserId: String
) : AndroidViewModel(application) {

    val isSignedIn: Boolean = currentUserId.isNotBlank()

    private val authUser = Firebase.auth.currentUser
    private val accountName: String =
        authUser?.displayName?.takeIf { it.isNotBlank() }
            ?: authUser?.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
            ?: ""

    private var nextMessageId = 1L

    /** The conversation's current language — follows the user's messages. */
    private var currentLang: SupportLang = SupportLang.EN

    /** The cloud AI brain, present only when the runtime config enables it. */
    @Volatile
    private var aiBrain: SupportAnswerSource? = null

    private val _chatMessages = MutableStateFlow<List<SupportChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<SupportChatMessage>> = _chatMessages.asStateFlow()

    private val _tickets = MutableStateFlow<List<SupportTicket>>(emptyList())
    val tickets: StateFlow<List<SupportTicket>> = _tickets.asStateFlow()

    private val _openTicketId = MutableStateFlow<String?>(null)
    val openTicketId: StateFlow<String?> = _openTicketId.asStateFlow()

    private val _threadMessages = MutableStateFlow<List<SupportMessage>>(emptyList())
    val threadMessages: StateFlow<List<SupportMessage>> = _threadMessages.asStateFlow()

    /** The action currently running (shows a spinner on its button). */
    private val _busyAction = MutableStateFlow<SupportAction?>(null)
    val busyAction: StateFlow<SupportAction?> = _busyAction.asStateFlow()

    private val _sendingTicket = MutableStateFlow(false)
    val sendingTicket: StateFlow<Boolean> = _sendingTicket.asStateFlow()

    private val _sendingReply = MutableStateFlow(false)
    val sendingReply: StateFlow<Boolean> = _sendingReply.asStateFlow()

    private val _events = MutableSharedFlow<SupportUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<SupportUiEvent> = _events.asSharedFlow()

    /** True after "Report a broken episode": the next user text fills the report form. */
    private var awaitingBrokenEpisode = false

    private var threadJob: Job? = null

    init {
        addBotMessage(
            text = KaiSupportBot.greeting(accountName.ifBlank { null }, currentLang),
            showTopicChips = true
        )
        // AI brain config: fetched once, silently. Any failure or a
        // disabled/keyless config just leaves aiBrain null.
        viewModelScope.launch {
            val config = repository.getSupportAiConfig()
            if (config != null && config.isUsable) {
                aiBrain = GeminiSupportBrain(config.apiKey, config.model)
            }
        }
        if (isSignedIn) {
            viewModelScope.launch {
                repository.observeUserTickets(currentUserId).collect { _tickets.value = it }
            }
        } else {
            viewModelScope.launch {
                val ids = preferencesDataStore.guestTicketIds()
                if (ids.isNotEmpty()) {
                    repository.observeGuestTickets(ids).collect { _tickets.value = it }
                }
            }
        }
    }

    // ------------------------------------------------------------- bot chat

    private fun addBotMessage(
        text: String,
        actions: List<SupportAction> = emptyList(),
        topicId: String? = null,
        showFeedback: Boolean = false,
        showTopicChips: Boolean = false,
        lang: SupportLang = currentLang,
        isTyping: Boolean = false
    ): Long {
        val id = nextMessageId++
        _chatMessages.value = _chatMessages.value + SupportChatMessage(
            id = id,
            sender = SupportSenders.BOT,
            text = text,
            actions = actions,
            topicId = topicId,
            showFeedback = showFeedback,
            showTopicChips = showTopicChips,
            lang = lang,
            isTyping = isTyping
        )
        return id
    }

    private fun replaceMessage(id: Long, transform: (SupportChatMessage) -> SupportChatMessage) {
        _chatMessages.value = _chatMessages.value.map {
            if (it.id == id) transform(it) else it
        }
    }

    private fun addUserMessage(text: String) {
        _chatMessages.value = _chatMessages.value + SupportChatMessage(
            id = nextMessageId++,
            sender = SupportSenders.USER,
            text = text
        )
    }

    fun onTopicSelected(topic: SupportTopic) {
        addUserMessage(topic.chipLabel)
        answerWithTopic(topic)
    }

    fun onSendText(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank()) return
        // The answer language follows the user's own language.
        currentLang = detectSupportLang(text)
        // Snapshot the conversation BEFORE this question lands in it —
        // the AI brain receives the question separately.
        val historyBefore = _chatMessages.value
            .filter { !it.isTyping }
            .map { SupportChatTurn(sender = it.sender, text = it.text) }
        addUserMessage(text)
        if (awaitingBrokenEpisode) {
            awaitingBrokenEpisode = false
            addBotMessage(text = SupportStrings.brokenEpisodeFilled(currentLang))
            _events.tryEmit(
                SupportUiEvent.OpenTicketForm(
                    TicketFormPrefill(
                        summary = "Broken episode: " + text.take(120),
                        details = text
                    )
                )
            )
            return
        }
        val topic = KaiSupportBot.route(text)
        if (topic != null) {
            answerWithTopic(topic)
            return
        }
        val brain = aiBrain
        if (brain != null) {
            askAiBrain(brain, text, historyBefore)
        } else {
            addFallbackMessage()
        }
    }

    private fun addFallbackMessage() {
        addBotMessage(
            text = KaiSupportBot.fallbackAnswer(currentLang),
            actions = listOf(SupportAction.CONTACT_SUPPORT),
            showTopicChips = true
        )
    }

    /**
     * Asks the cloud AI brain with a typing placeholder in the chat.
     * Whatever happens — success, refusal, timeout, quota — the
     * placeholder is replaced by either the AI's answer (with the
     * standard feedback row) or the prepared fallback. No error text
     * ever reaches the user.
     */
    private fun askAiBrain(
        brain: SupportAnswerSource,
        question: String,
        history: List<SupportChatTurn>
    ) {
        val lang = currentLang
        val placeholderId = addBotMessage(
            text = SupportStrings.typing(lang),
            lang = lang,
            isTyping = true
        )
        viewModelScope.launch {
            val answer = runCatching { brain.answer(question, history, lang) }.getOrNull()
            if (answer != null) {
                replaceMessage(placeholderId) {
                    it.copy(text = answer, isTyping = false, showFeedback = true)
                }
            } else {
                replaceMessage(placeholderId) {
                    it.copy(
                        text = KaiSupportBot.fallbackAnswer(lang),
                        isTyping = false,
                        actions = listOf(SupportAction.CONTACT_SUPPORT),
                        showTopicChips = true
                    )
                }
            }
        }
    }

    private fun answerWithTopic(topic: SupportTopic) {
        addBotMessage(
            text = topic.answer(currentLang),
            actions = topic.actions,
            topicId = topic.id,
            showFeedback = true
        )
    }

    fun onFeedbackSolved(messageId: Long) {
        val lang = _chatMessages.value.firstOrNull { it.id == messageId }?.lang ?: currentLang
        clearFeedback(messageId)
        addBotMessage(text = SupportStrings.solvedThanks(lang), lang = lang)
    }

    fun onFeedbackNotSolved(messageId: Long) {
        val message = _chatMessages.value.firstOrNull { it.id == messageId }
        val lang = message?.lang ?: currentLang
        clearFeedback(messageId)
        val topic = KaiSupportBot.topicById(message?.topicId)
        addBotMessage(text = SupportStrings.notSolvedIntro(lang), lang = lang)
        _events.tryEmit(
            SupportUiEvent.OpenTicketForm(
                TicketFormPrefill(summary = topic?.chipLabel ?: "")
            )
        )
    }

    private fun clearFeedback(messageId: Long) {
        _chatMessages.value = _chatMessages.value.map {
            if (it.id == messageId) it.copy(showFeedback = false) else it
        }
    }

    // --------------------------------------------------------- bot actions

    fun onAction(action: SupportAction) {
        when (action) {
            SupportAction.CLEAR_CACHE -> runCacheClear()
            SupportAction.CHECK_UPDATE -> runUpdateCheck()
            SupportAction.TEST_CONNECTION -> runConnectionTest()
            SupportAction.REPORT_BROKEN_EPISODE -> {
                awaitingBrokenEpisode = true
                addBotMessage(text = SupportStrings.brokenEpisodeAsk(currentLang))
            }

            SupportAction.OPEN_SETTINGS -> _events.tryEmit(SupportUiEvent.OpenSettings)
            SupportAction.CONTACT_SUPPORT ->
                _events.tryEmit(SupportUiEvent.OpenTicketForm(TicketFormPrefill()))
        }
    }

    private fun runCacheClear() {
        if (_busyAction.value != null) return
        _busyAction.value = SupportAction.CLEAR_CACHE
        val lang = currentLang
        viewModelScope.launch {
            val freed = clearAppCache()
            _busyAction.value = null
            addBotMessage(
                text = if (freed > 0L) {
                    SupportStrings.cacheCleared(formatBytes(freed), lang)
                } else {
                    SupportStrings.cacheAlreadyClean(lang)
                },
                lang = lang
            )
        }
    }

    private fun runUpdateCheck() {
        if (_busyAction.value != null) return
        _busyAction.value = SupportAction.CHECK_UPDATE
        val lang = currentLang
        viewModelScope.launch {
            val app = getApplication<Application>()
            val result = CatalogRepository(app.applicationContext).getAppUpdateInfo()
            _busyAction.value = null
            val info = result.getOrNull()
            when {
                result.isFailure -> addBotMessage(
                    text = SupportStrings.updateCheckFailed(lang),
                    lang = lang
                )

                info != null && info.latestVersionCode > BuildConfig.VERSION_CODE -> {
                    addBotMessage(
                        text = SupportStrings.updateAvailable(info.latestVersionName, lang),
                        lang = lang
                    )
                    _events.tryEmit(SupportUiEvent.TriggerUpdatePrompt)
                }

                else -> addBotMessage(
                    text = SupportStrings.upToDate(BuildConfig.VERSION_NAME, lang),
                    lang = lang
                )
            }
        }
    }

    private fun runConnectionTest() {
        if (_busyAction.value != null) return
        _busyAction.value = SupportAction.TEST_CONNECTION
        val lang = currentLang
        viewModelScope.launch {
            val result = repository.testConnection()
            _busyAction.value = null
            val ms = result.getOrNull()
            addBotMessage(
                text = if (ms != null) {
                    SupportStrings.connectionPassed(ms, lang)
                } else {
                    SupportStrings.connectionFailed(lang)
                },
                lang = lang
            )
        }
    }

    /**
     * Clears the app's image/video cache directories (cacheDir,
     * externalCacheDir, codeCacheDir) plus Coil's image caches through
     * their API, and returns the freed bytes. Deliberately NOT touched:
     * downloaded episodes (the Media3 cache under the app's external
     * files dir — the Downloads screen manages those), filesDir (the
     * update APK store) and all settings/DataStore.
     */
    private suspend fun clearAppCache(): Long = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        val dirs = listOfNotNull(app.cacheDir, app.externalCacheDir, app.codeCacheDir)
            .distinctBy { it.absolutePath }
        val before = dirs.sumOf { dirSize(it) }
        runCatching {
            val loader = app.imageLoader
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
        dirs.forEach { dir -> runCatching { deleteContents(dir) } }
        val after = dirs.sumOf { dirSize(it) }
        (before - after).coerceAtLeast(0L)
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun deleteContents(dir: File) {
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }

    private fun formatBytes(bytes: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024.0 && unit < units.lastIndex) {
            value /= 1024.0
            unit++
        }
        return if (unit == 0) "$bytes B" else String.format("%.1f %s", value, units[unit])
    }

    // -------------------------------------------------------------- tickets

    fun submitTicket(summary: String, details: String, guestName: String) {
        val cleanSummary = summary.trim()
        if (cleanSummary.isBlank() || _sendingTicket.value) return
        _sendingTicket.value = true
        val lang = currentLang
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            val isGuest = !isSignedIn
            var token = ""
            if (isGuest) {
                token = preferencesDataStore.guestSupportToken().orEmpty()
                if (token.isBlank()) {
                    token = UUID.randomUUID().toString()
                    preferencesDataStore.setGuestSupportToken(token)
                }
            }
            val transcript = _chatMessages.value
                .filter {
                    !it.isTyping &&
                        (it.sender == SupportSenders.USER || it.sender == SupportSenders.BOT)
                }
                .map { message ->
                    SupportTranscriptLine(
                        sender = message.sender,
                        text = message.text,
                        authorName = if (message.sender == SupportSenders.BOT) {
                            KaiSupportBot.BOT_NAME
                        } else {
                            ""
                        }
                    )
                }
            val result = repository.createTicket(
                userId = if (isGuest) "guest" else currentUserId,
                userEmail = user?.email.orEmpty(),
                displayName = accountName,
                guestName = if (isGuest) guestName.trim() else "",
                guestToken = token,
                summary = cleanSummary,
                details = details.trim(),
                diagnostics = diagnostics(),
                transcript = transcript
            )
            _sendingTicket.value = false
            val ticketId = result.getOrNull()
            if (ticketId != null) {
                if (isGuest) {
                    preferencesDataStore.addGuestTicketId(ticketId)
                    // Restart the guest ticket observation with the new id.
                    val ids = preferencesDataStore.guestTicketIds()
                    viewModelScope.launch {
                        repository.observeGuestTickets(ids).collect { _tickets.value = it }
                    }
                }
                addBotMessage(
                    text = SupportStrings.ticketCreated(lang),
                    lang = lang
                )
                _events.tryEmit(SupportUiEvent.TicketCreated(ticketId))
            } else {
                _events.tryEmit(
                    SupportUiEvent.ShowToast(
                        "Could not send your message. Check your connection and try again."
                    )
                )
            }
        }
    }

    private fun diagnostics(): Map<String, String> = mapOf(
        "appVersion" to BuildConfig.VERSION_NAME.take(40),
        "versionCode" to BuildConfig.VERSION_CODE.toString(),
        "androidVersion" to (Build.VERSION.RELEASE ?: "").take(40),
        "sdkInt" to Build.VERSION.SDK_INT.toString(),
        "deviceModel" to (Build.MODEL ?: "").take(40),
        "deviceBrand" to (Build.BRAND ?: Build.MANUFACTURER ?: "").take(40)
    )

    // --------------------------------------------------------------- thread

    fun openTicket(ticketId: String) {
        _openTicketId.value = ticketId
        threadJob?.cancel()
        threadJob = viewModelScope.launch {
            repository.observeMessages(ticketId).collect { _threadMessages.value = it }
        }
    }

    fun closeTicket() {
        _openTicketId.value = null
        threadJob?.cancel()
        _threadMessages.value = emptyList()
    }

    fun sendThreadReply(rawText: String) {
        val ticketId = _openTicketId.value ?: return
        val text = rawText.trim()
        if (text.isBlank() || _sendingReply.value) return
        _sendingReply.value = true
        viewModelScope.launch {
            val ticket = _tickets.value.firstOrNull { it.id == ticketId }
            val author = if (isSignedIn) {
                accountName.ifBlank { "KaiRox User" }
            } else {
                ticket?.guestName?.ifBlank { "Guest" } ?: "Guest"
            }
            val result = repository.postMessage(
                ticketId = ticketId,
                sender = SupportSenders.USER,
                text = text,
                authorName = author
            )
            _sendingReply.value = false
            if (result.isFailure) {
                _events.tryEmit(
                    SupportUiEvent.ShowToast("Could not send. Check your connection and try again.")
                )
            }
        }
    }
}
