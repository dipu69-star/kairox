package com.example.ui.screens

import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.SupportMessage
import com.example.data.model.SupportSenders
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketStatus
import com.example.ui.support.KaiSupportBot
import com.example.ui.support.SupportAction
import com.example.ui.support.SupportStrings
import com.example.ui.support.label
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.AppUpdateViewModel
import com.example.ui.viewmodel.SupportChatMessage
import com.example.ui.viewmodel.SupportUiEvent
import com.example.ui.viewmodel.SupportViewModel
import com.example.ui.viewmodel.TicketFormPrefill
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * The "Need Help" screen (1.7.5): Kai the support bot (tab 1) and the
 * user's human support tickets (tab 2). Reached from the floating
 * "Need Help" pill in the main shell. The escalation form is a
 * full-screen dialog over either tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(
    viewModel: SupportViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val tickets by viewModel.tickets.collectAsStateWithLifecycle()
    val openTicketId by viewModel.openTicketId.collectAsStateWithLifecycle()
    val sendingTicket by viewModel.sendingTicket.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var formPrefill by remember { mutableStateOf<TicketFormPrefill?>(null) }

    // The shell-level AppUpdateGate owns the activity-scoped
    // AppUpdateViewModel; retrieving the same instance lets the bot's
    // "Check for updates" action surface the real update prompt.
    val updateViewModel: AppUpdateViewModel =
        viewModel(viewModelStoreOwner = context as ComponentActivity)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SupportUiEvent.TriggerUpdatePrompt -> updateViewModel.promptUpdateCheck()
                SupportUiEvent.OpenSettings -> onOpenSettings()
                is SupportUiEvent.OpenTicketForm -> formPrefill = event.prefill
                is SupportUiEvent.TicketCreated -> {
                    selectedTab = 1
                    viewModel.openTicket(event.ticketId)
                }

                is SupportUiEvent.ShowToast ->
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    BackHandler(enabled = openTicketId != null) { viewModel.closeTicket() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (openTicketId != null) "Support ticket" else "Need Help")
                },
                navigationIcon = {
                    IconButton(
                        onClick = { if (openTicketId != null) viewModel.closeTicket() else onBack() },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (openTicketId == null) {
                        TextButton(
                            onClick = { viewModel.onAction(SupportAction.CONTACT_SUPPORT) }
                        ) {
                            Icon(
                                Icons.Filled.SupportAgent,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Contact support")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (openTicketId != null) {
                val ticket = tickets.firstOrNull { it.id == openTicketId }
                TicketThreadView(
                    viewModel = viewModel,
                    ticket = ticket,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Chat with Kai") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("My Tickets (${tickets.size})") }
                    )
                }
                when (selectedTab) {
                    0 -> BotChatView(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )

                    else -> TicketListView(
                        tickets = tickets,
                        onOpenTicket = { viewModel.openTicket(it) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    formPrefill?.let { prefill ->
        TicketFormDialog(
            viewModel = viewModel,
            prefill = prefill,
            sending = sendingTicket,
            onDismiss = { formPrefill = null },
            onSubmitted = { formPrefill = null }
        )
    }
}

// ------------------------------------------------------------ bot chat tab

@Composable
private fun BotChatView(
    viewModel: SupportViewModel,
    modifier: Modifier = Modifier
) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val busyAction by viewModel.busyAction.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                ChatBubble(
                    message = message,
                    busyAction = busyAction,
                    onTopicClick = { viewModel.onTopicSelected(it) },
                    onActionClick = { viewModel.onAction(it) },
                    onSolved = { viewModel.onFeedbackSolved(message.id) },
                    onNotSolved = { viewModel.onFeedbackNotSolved(message.id) }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Describe your problem…") },
                modifier = Modifier.weight(1f),
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    viewModel.onSendText(input)
                    input = ""
                },
                enabled = input.isNotBlank(),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (input.isNotBlank()) KairoxAccent
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatBubble(
    message: SupportChatMessage,
    busyAction: SupportAction?,
    onTopicClick: (com.example.ui.support.SupportTopic) -> Unit,
    onActionClick: (SupportAction) -> Unit,
    onSolved: () -> Unit,
    onNotSolved: () -> Unit
) {
    val isBot = message.sender == SupportSenders.BOT
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isBot) Alignment.Start else Alignment.End
    ) {
        if (isBot) {
            Text(
                text = KaiSupportBot.BOT_NAME,
                style = MaterialTheme.typography.labelSmall,
                color = KairoxAccent,
                modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isBot) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }

        if (message.showTopicChips) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KaiSupportBot.topics.forEach { topic ->
                    AssistChip(
                        onClick = { onTopicClick(topic) },
                        label = { Text(topic.chipLabel) }
                    )
                }
            }
        }

        if (message.actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.actions.forEach { action ->
                    val busy = busyAction == action
                    OutlinedButton(
                        onClick = { onActionClick(action) },
                        enabled = busyAction == null
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(action.label())
                    }
                }
            }
        }

        if (message.showFeedback) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = SupportStrings.feedbackQuestion(message.lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onSolved) {
                    Text(SupportStrings.feedbackYes(message.lang))
                }
                TextButton(onClick = onNotSolved) {
                    Text(SupportStrings.feedbackNo(message.lang))
                }
            }
        }
    }
}

// ------------------------------------------------------------- tickets tab

@Composable
private fun TicketListView(
    tickets: List<SupportTicket>,
    onOpenTicket: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tickets.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Icon(
                    Icons.Filled.SupportAgent,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No support tickets yet",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "If Kai can't solve a problem, it becomes a ticket " +
                        "here and the support team replies in the thread.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(tickets, key = { it.id }) { ticket ->
            TicketRow(ticket = ticket, onClick = { onOpenTicket(ticket.id) })
        }
    }
}

@Composable
private fun TicketRow(
    ticket: SupportTicket,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ticket.summary.ifBlank { "(no summary)" },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TicketStatusBadge(ticket.status)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatSupportTime(ticket.lastMessageAt ?: ticket.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TicketStatusBadge(status: String) {
    val resolved = status == SupportTicketStatus.RESOLVED
    Surface(
        shape = RoundedCornerShape(50),
        color = if (resolved) {
            MaterialTheme.colorScheme.surface
        } else {
            KairoxAccent.copy(alpha = 0.15f)
        },
        border = BorderStroke(
            1.dp,
            if (resolved) MaterialTheme.colorScheme.outlineVariant else KairoxAccent
        )
    ) {
        Text(
            text = if (resolved) "Resolved" else "Open",
            style = MaterialTheme.typography.labelSmall,
            color = if (resolved) MaterialTheme.colorScheme.onSurfaceVariant else KairoxAccent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

// -------------------------------------------------------------- thread view

@Composable
private fun TicketThreadView(
    viewModel: SupportViewModel,
    ticket: SupportTicket?,
    modifier: Modifier = Modifier
) {
    val messages by viewModel.threadMessages.collectAsStateWithLifecycle()
    val sendingReply by viewModel.sendingReply.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier) {
        if (ticket != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ticket.summary.ifBlank { "(no summary)" },
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TicketStatusBadge(ticket.status)
                    }
                    if (ticket.details.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ticket.details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Opened " + formatSupportTime(ticket.createdAt) +
                            " • Replies from the support team appear below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                ThreadBubble(message = message)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Reply to support…") },
                modifier = Modifier.weight(1f),
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    viewModel.sendThreadReply(input)
                    input = ""
                },
                enabled = input.isNotBlank() && !sendingReply,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                if (sendingReply) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send reply",
                        tint = if (input.isNotBlank()) KairoxAccent
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ThreadBubble(message: SupportMessage) {
    val isUser = message.sender == SupportSenders.USER
    val isStaff = message.sender == SupportSenders.STAFF
    val label = when {
        isStaff -> message.authorName.ifBlank { "Support team" } + " • Support team"
        message.sender == SupportSenders.BOT -> KaiSupportBot.BOT_NAME + " (bot)"
        else -> message.authorName.ifBlank { "You" }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isStaff) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 2.dp)
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = when {
                isUser -> MaterialTheme.colorScheme.primaryContainer
                isStaff -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                1.dp,
                if (isStaff) KairoxAccent else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(text = message.text, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatSupportTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ------------------------------------------------------------- ticket form

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TicketFormDialog(
    viewModel: SupportViewModel,
    prefill: TicketFormPrefill,
    sending: Boolean,
    onDismiss: () -> Unit,
    onSubmitted: () -> Unit
) {
    var summary by remember(prefill) { mutableStateOf(prefill.summary) }
    var details by remember(prefill) { mutableStateOf(prefill.details) }
    var guestName by remember { mutableStateOf("") }
    val isGuest = !viewModel.isSignedIn
    val canSend = summary.isNotBlank() && (!isGuest || guestName.isNotBlank()) && !sending

    Dialog(
        onDismissRequest = { if (!sending) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Contact support") },
                    navigationIcon = {
                        IconButton(
                            onClick = { if (!sending) onDismiss() },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "The admin and moderators will get this, together " +
                        "with your conversation with Kai. They reply inside " +
                        "the app — check \"My Tickets\" on the Need Help screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isGuest) {
                    OutlinedTextField(
                        value = guestName,
                        onValueChange = { guestName = it },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("What's the problem? (short summary)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Details (what happened, which episode, …)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    minLines = 4
                )
                Text(
                    text = "Your app version, Android version and device " +
                        "model are attached automatically to help the team " +
                        "solve it faster.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        viewModel.submitTicket(summary, details, guestName)
                        onSubmitted()
                    },
                    enabled = canSend,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (sending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Send to support")
                }
            }
        }
    }
}

private fun formatSupportTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return ""
    return SimpleDateFormat("d MMM yyyy, HH:mm", Locale.US).format(date)
}
