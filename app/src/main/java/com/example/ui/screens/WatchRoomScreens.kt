package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Anime
import com.example.ui.components.XAvatarCircle
import com.example.ui.components.XBackdropArt
import com.example.ui.components.XChip
import com.example.ui.viewmodel.WatchRoomViewModel
import com.example.ui.viewmodel.WatchRoomsViewModel

/**
 * Watch Together screens (1.9.0), ported 1:1 from the AnimeX theme's
 * Rooms / RoomDetail designs and wired to Firestore watchRooms docs.
 * The host's play/pause writes the room's shared playback state
 * (isPlaying + positionMs); every member observes it live. Opening the
 * player plays the room's episode in the regular KaiRox player.
 */

@Composable
fun WatchRoomsScreen(
    viewModel: WatchRoomsViewModel,
    onOpenRoom: (String) -> Unit,
    onBack: () -> Unit,
    onSignInRequired: () -> Unit
) {
    val rooms by viewModel.rooms.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var roomName by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var joinCode by remember { mutableStateOf("") }
    var selectedAnime by remember { mutableStateOf<Anime?>(null) }

    LaunchedEffect(message) {
        // Message is rendered inline below; nothing else to do.
    }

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
                    "Watch Together",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text("Create a room", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    roomName, { roomName = it },
                    placeholder = { Text("Room name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Pick an anime",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(catalog.take(20), key = { it.id }) { anime ->
                        XChip(
                            label = anime.title,
                            active = selectedAnime?.id == anime.id,
                            onClick = { selectedAnime = anime }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Private room", modifier = Modifier.weight(1f))
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
                Button(
                    onClick = {
                        val anime = selectedAnime
                        if (viewModel.isSignedIn && anime != null) {
                            viewModel.createRoom(roomName, isPrivate, anime) { roomId ->
                                roomName = ""
                                onOpenRoom(roomId)
                            }
                        } else if (!viewModel.isSignedIn) {
                            onSignInRequired()
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Create Room", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
                Text("Join with a code", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        joinCode, { joinCode = it.uppercase() },
                        placeholder = { Text("Room code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (viewModel.isSignedIn) {
                                viewModel.joinByCode(joinCode) { roomId ->
                                    onOpenRoom(roomId)
                                }
                            } else {
                                onSignInRequired()
                            }
                        },
                        enabled = !busy
                    ) {
                        Text("Join")
                    }
                }
                if (message != null) {
                    Text(
                        message!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text("Open rooms — tap to join", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(6.dp))
        }
        items(rooms, key = { it.id }) { room ->
            Row(
                Modifier.fillMaxWidth()
                    .clickable { onOpenRoom(room.id) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.width(96.dp).aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    XBackdropArt(
                        anime = Anime(
                            id = room.animeId,
                            title = room.animeTitle,
                            posterUrl = room.posterUrl
                        ),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        room.name,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                    Text(
                        "${room.animeTitle} · Host: ${room.hostName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Code ${room.code} · ${if (room.isPrivate) "Private" else "Public"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.Filled.PlayArrow, null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun WatchRoomScreen(
    viewModel: WatchRoomViewModel,
    onBack: () -> Unit,
    onPlayEpisode: (animeId: String, episodeId: String) -> Unit,
    onSignInRequired: () -> Unit
) {
    val room by viewModel.room.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    var chatDraft by remember { mutableStateOf("") }

    val current = room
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
                    current?.name ?: "Room",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    if (current == null) {
                        "Loading…"
                    } else {
                        "Room code: ${current.code} · Host controls " +
                            if (viewModel.isHost) "are yours" else "with ${current.hostName}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (current == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "This room could not be loaded.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Column
        }

        val roomState = current
        val canPlay = roomState.episodeId.isNotBlank()

        // Synced player header — mirrors the room's shared play state.
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                .clickable(enabled = canPlay) {
                    onPlayEpisode(roomState.animeId, roomState.episodeId)
                }
        ) {
            XBackdropArt(
                anime = Anime(
                    id = roomState.animeId,
                    title = roomState.animeTitle,
                    posterUrl = roomState.posterUrl
                ),
                modifier = Modifier.fillMaxSize()
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    if (roomState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    null,
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    when {
                        !canPlay -> roomState.animeTitle
                        roomState.isPlaying -> "Playing in sync — tap to open player"
                        else -> "Paused by host — tap to open player"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                if (canPlay) {
                    Text(
                        "Episode ${roomState.episodeNumber}",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    viewModel.setPlaying(!roomState.isPlaying, roomState.positionMs)
                },
                enabled = viewModel.isHost,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    if (roomState.isPlaying) "Pause for everyone" else "Play for everyone"
                )
            }
            OutlinedButton(
                onClick = { onPlayEpisode(roomState.animeId, roomState.episodeId) },
                enabled = canPlay,
                modifier = Modifier.weight(1f)
            ) {
                Text("Open Player")
            }
        }
        if (!viewModel.isHost) {
            Text(
                "Only the host controls play/pause for the room.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        Text(
            "Members (${members.size})",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        val now = System.currentTimeMillis()
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(members, key = { it.id }) { member ->
                val seenMs = member.lastSeenAt?.toDate()?.time ?: 0L
                val online = now - seenMs < 90_000L
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    XAvatarCircle(member.name, 44, online = online, photoUrl = member.photoUrl)
                    Text(
                        member.name.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        Text(
            "Room chat",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(messages, key = { it.id }) { m ->
                Text(
                    "${m.authorName}: ${m.text}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
        if (viewModel.isSignedIn) {
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    chatDraft, { chatDraft = it },
                    placeholder = { Text("Message the room…") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                IconButton(onClick = {
                    if (chatDraft.isNotBlank()) {
                        viewModel.sendMessage(chatDraft)
                        chatDraft = ""
                    }
                }) {
                    Icon(Icons.AutoMirrored.Filled.Send, "Send")
                }
            }
        } else {
            Text(
                "Sign in to chat in this room.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
                    .clickable { onSignInRequired() }
            )
        }
    }
}
