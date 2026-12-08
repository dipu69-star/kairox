package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Anime
import com.example.data.model.ChatMessage
import com.example.data.model.PointsWallet
import com.example.data.model.RoomMember
import com.example.data.model.RoomMessage
import com.example.data.model.ShopItemDef
import com.example.data.model.WatchRoom
import com.example.data.remote.CatalogRepository
import com.example.data.remote.SocialRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModels for the 1.9.0 AnimeX-theme social features: live community
 * chat, Watch Together and the points shop. Same construction pattern
 * as the other KaiRox view models (repository + currentUserId, created
 * through viewModelFactory in the NavHost).
 */

class CommunityChatViewModel(
    private val repository: SocialRepository,
    val currentUserId: String
) : ViewModel() {

    val isSignedIn: Boolean get() = currentUserId.isNotBlank()

    val messages: StateFlow<List<ChatMessage>> = repository.observeChatMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun send(text: String, gif: Boolean = false, replyToText: String = "") {
        val body = text.trim()
        if (!isSignedIn || (body.isEmpty() && !gif) || _sending.value) return
        _sending.value = true
        viewModelScope.launch {
            repository.sendChatMessage(currentUserId, body, gif, replyToText)
                .onFailure { _error.value = "Message failed to send. Check your connection." }
            _sending.value = false
        }
    }

    fun clearError() {
        _error.value = null
    }
}

class WatchRoomsViewModel(
    private val repository: SocialRepository,
    catalogRepository: CatalogRepository,
    val currentUserId: String
) : ViewModel() {

    val isSignedIn: Boolean get() = currentUserId.isNotBlank()

    val rooms: StateFlow<List<WatchRoom>> = repository.observeRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Catalog slice offered in the create-room picker. */
    val catalog: StateFlow<List<Anime>> = catalogRepository.observePublishedAnime(60)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun createRoom(
        name: String,
        isPrivate: Boolean,
        anime: Anime,
        onCreated: (String) -> Unit
    ) {
        if (!isSignedIn || name.isBlank() || _busy.value) return
        _busy.value = true
        viewModelScope.launch {
            repository.createRoom(currentUserId, name, isPrivate, anime, null)
                .onSuccess { roomId -> onCreated(roomId) }
                .onFailure { _message.value = "Could not create the room. Try again." }
            _busy.value = false
        }
    }

    fun joinByCode(code: String, onJoined: (String) -> Unit) {
        if (!isSignedIn || code.isBlank() || _busy.value) return
        _busy.value = true
        viewModelScope.launch {
            repository.findRoomByCode(code)
                .onSuccess { room ->
                    if (room != null) {
                        onJoined(room.id)
                    } else {
                        _message.value = "No room found for that code."
                    }
                }
                .onFailure { _message.value = "Could not look up that code." }
            _busy.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}

class WatchRoomViewModel(
    private val repository: SocialRepository,
    private val roomId: String,
    val currentUserId: String
) : ViewModel() {

    val isSignedIn: Boolean get() = currentUserId.isNotBlank()

    val room: StateFlow<WatchRoom?> = repository.observeRoom(roomId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val messages: StateFlow<List<RoomMessage>> = repository.observeRoomMessages(roomId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val members: StateFlow<List<RoomMember>> = repository.observeRoomMembers(roomId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isHost: Boolean get() = room.value?.hostId == currentUserId && currentUserId.isNotBlank()

    init {
        // Presence heartbeat while the room screen is alive.
        if (isSignedIn) {
            viewModelScope.launch {
                while (isActive) {
                    repository.heartbeat(roomId, currentUserId)
                    delay(30_000)
                }
            }
        }
    }

    fun sendMessage(text: String) {
        val body = text.trim()
        if (!isSignedIn || body.isEmpty()) return
        viewModelScope.launch {
            repository.sendRoomMessage(roomId, currentUserId, body)
        }
    }

    /** Host control: mirrors the AnimeX room's "Play/Pause for everyone".
     *  Writes the shared playback state doc; every member's room screen
     *  observes it live. */
    fun setPlaying(playing: Boolean, positionMs: Long) {
        if (!isHost) return
        viewModelScope.launch {
            repository.updateRoomPlayback(roomId, playing, positionMs)
        }
    }
}

class ShopViewModel(
    private val repository: SocialRepository,
    val currentUserId: String
) : ViewModel() {

    val isSignedIn: Boolean get() = currentUserId.isNotBlank()

    val wallet: StateFlow<PointsWallet> =
        if (isSignedIn) {
            repository.observeWallet(currentUserId)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PointsWallet())
        } else {
            MutableStateFlow(PointsWallet())
        }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun claimDaily() {
        if (!isSignedIn || _busy.value) return
        _busy.value = true
        viewModelScope.launch {
            repository.claimDailyReward(currentUserId)
                .onSuccess { gained ->
                    _message.value = if (gained > 0L) {
                        "Daily reward claimed: +$gained pts"
                    } else {
                        "Daily reward already claimed today."
                    }
                }
                .onFailure { _message.value = "Could not claim the reward. Try again." }
            _busy.value = false
        }
    }

    fun buy(item: ShopItemDef) {
        if (!isSignedIn || _busy.value) return
        _busy.value = true
        viewModelScope.launch {
            repository.buyItem(currentUserId, item)
                .onSuccess { _message.value = "Purchased ${item.name}!" }
                .onFailure { error ->
                    _message.value = error.message ?: "Purchase failed."
                }
            _busy.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
