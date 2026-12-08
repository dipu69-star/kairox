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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppNotification
import com.example.data.model.NotificationTypes
import com.example.ui.components.XEmptyState
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.NotificationsViewModel
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Notifications inbox (1.9.0, AnimeX theme): in-app only (no push).
 * Each notification is a rounded card with an icon chip picked by
 * type, the actor + action line as its title, the preview as its body
 * and a relative time; unread cards carry an accent-tinted background
 * and dot. Opening the screen marks everything as read; tapping a
 * card opens the related post. Guests never reach this screen (the
 * bell is signed-in only). The notification data has no accept /
 * decline style actions, so cards have no action buttons — the whole
 * card is the tap target, exactly as before.
 */
@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit
) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    // Mark-all-read once the inbox has loaded with anything unread.
    LaunchedEffect(notifications) {
        if (notifications.any { !it.read }) {
            viewModel.markAllRead()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Notifications",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    XEmptyState(
                        title = "No notifications yet",
                        subtitle = "Likes, comments, replies and poll votes on your posts will show up here."
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    NotificationRow(
                        notif = notif,
                        onClick = { onOpenPost(notif.postId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    notif: AppNotification,
    onClick: () -> Unit
) {
    val (icon, verb) = notificationIconAndVerb(notif.type)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (notif.read) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                }
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("notification_${notif.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(KairoxAccent.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KairoxAccent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${notif.actorName} $verb",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (notif.read) FontWeight.Normal else FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (notif.preview.isNotBlank()) {
                Text(
                    text = "“${notif.preview}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = formatNotificationTime(notif.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!notif.read) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(KairoxAccent)
            )
        }
    }
}

private fun notificationIconAndVerb(type: String): Pair<ImageVector, String> = when (type) {
    NotificationTypes.POST_UPVOTE -> Icons.Filled.ThumbUp to "liked your post"
    NotificationTypes.POST_COMMENT -> Icons.Filled.ChatBubbleOutline to "commented on your post"
    NotificationTypes.COMMENT_REPLY -> Icons.AutoMirrored.Filled.Reply to "replied to your comment"
    NotificationTypes.COMMENT_LIKE -> Icons.Filled.Favorite to "liked your comment"
    NotificationTypes.POLL_VOTE -> Icons.Filled.HowToVote to "voted on your poll"
    else -> Icons.Filled.NotificationsNone to "interacted with your post"
}

private fun formatNotificationTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "now"
    val diffMs = System.currentTimeMillis() - timestamp.toDate().time
    if (diffMs < 60_000L) return "now"
    val minutes = diffMs / 60_000L
    if (minutes < 60L) return "${minutes}m ago"
    val hours = minutes / 60L
    if (hours < 24L) return "${hours}h ago"
    val days = hours / 24L
    if (days < 7L) return "${days}d ago"
    return SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(timestamp.toDate())
}
