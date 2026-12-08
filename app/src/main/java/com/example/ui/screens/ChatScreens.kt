package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatMessage
import com.example.ui.components.XAvatarCircle
import com.example.ui.viewmodel.CommunityChatViewModel
import com.example.ui.viewmodel.WatchRoomsViewModel
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Community chat screens (1.9.0), ported 1:1 from the AnimeX theme's
 * ChatList / ChatRoom designs and wired to the live Firestore public
 * chat (communityChat collection, rules v14). The list screen offers
 * the public room plus the user's Watch Together rooms as group
 * chats — KaiRox has no 1:1 friend DMs, so none are shown.
 */

@Composable
fun ChatListScreen(
    roomsViewModel: WatchRoomsViewModel,
    onOpenChat: () -> Unit,
    onOpenRoom: (String) -> Unit,
    onBack: () -> Unit
) {
    val rooms by roomsViewModel.rooms.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Text(
                    "Chats",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        item {
            ChatListRow(
                title = "Community — Public Chat",
                subtitle = "Everyone on KaiRox, one room",
                isGroup = true,
                onClick = onOpenChat
            )
        }
        if (rooms.isNotEmpty()) {
            item {
                Text(
                    "Watch Together rooms",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
            items(rooms, key = { it.id }) { room ->
                ChatListRow(
                    title = room.name,
                    subtitle = "${room.animeTitle} · Host: ${room.hostName}",
                    isGroup = true,
                    onClick = { onOpenRoom(room.id) }
                )
            }
        }
    }
}

@Composable
private fun ChatListRow(
    title: String,
    subtitle: String,
    isGroup: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isGroup) {
            Box(
                Modifier.size(46.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Groups, null, tint = MaterialTheme.colorScheme.onPrimary)
            }
        } else {
            XAvatarCircle(title, 46)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CommunityChatScreen(
    viewModel: CommunityChatViewModel,
    onBack: () -> Unit,
    onSignInRequired: () -> Unit
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<String?>(null) }
    var actionsFor by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Community — Public Chat",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    "Live · be kind, no spoilers without warning",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF22C55E)
                )
            }
        }

        if (error != null) {
            Text(
                error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    msg = msg,
                    mine = msg.authorId == viewModel.currentUserId &&
                        viewModel.currentUserId.isNotBlank(),
                    showActions = actionsFor == msg.id,
                    onToggleActions = {
                        actionsFor = if (actionsFor == msg.id) null else msg.id
                    },
                    onReply = {
                        replyTo = msg.text.ifBlank { "GIF" }
                        actionsFor = null
                    }
                )
            }
        }

        if (replyTo != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Replying to: $replyTo",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                TextButton(onClick = { replyTo = null }) { Text("Cancel") }
            }
        }

        if (viewModel.isSignedIn) {
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    viewModel.send("", gif = true, replyToText = replyTo ?: "")
                    replyTo = null
                }) {
                    Icon(Icons.Filled.Gif, "Send GIF")
                }
                OutlinedTextField(
                    draft,
                    { draft = it },
                    placeholder = { Text("Message…") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                IconButton(onClick = {
                    if (draft.isNotBlank()) {
                        viewModel.send(draft, replyToText = replyTo ?: "")
                        draft = ""
                        replyTo = null
                    }
                }) {
                    Icon(Icons.AutoMirrored.Filled.Send, "Send")
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    "Sign in to join the conversation — reading is open to everyone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onSignInRequired,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Sign In", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    msg: ChatMessage,
    mine: Boolean,
    showActions: Boolean,
    onToggleActions: () -> Unit,
    onReply: () -> Unit
) {
    val timeLabel = remember(msg.createdAt) {
        msg.createdAt?.toDate()?.let {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(it)
        } ?: ""
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
            if (!mine) {
                XAvatarCircle(msg.authorName, 28, photoUrl = msg.authorPhotoUrl)
                Spacer(Modifier.width(8.dp))
            }
            Column(
                Modifier.clip(RoundedCornerShape(16.dp))
                    .background(
                        if (mine) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onToggleActions() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (!mine) {
                    Text(
                        msg.authorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (msg.replyToText.isNotBlank()) {
                    Text(
                        "↪ ${msg.replyToText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mine) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (msg.gif) {
                    Box(
                        Modifier.size(120.dp, 84.dp).clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Gif, "GIF",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                } else {
                    Text(
                        msg.text,
                        color = if (mine) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (timeLabel.isNotBlank()) {
                    Text(
                        timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mine) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
        if (showActions) {
            Row(
                Modifier.padding(start = 36.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(onClick = onReply) { Text("Reply") }
            }
        }
    }
}
