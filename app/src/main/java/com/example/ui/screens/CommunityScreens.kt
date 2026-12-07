package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ModeComment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Anime
import com.example.data.model.COMMUNITY_BUILDER_TYPES
import com.example.data.model.COMMUNITY_POST_TYPES
import com.example.data.model.CommunityPost
import com.example.data.model.PostComment
import com.example.data.model.TierRow
import com.example.data.model.communityPostTypeLabel
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.FeedSort
import com.example.ui.viewmodel.PostComposerViewModel
import com.example.ui.viewmodel.PostDetailViewModel
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

// The Admin badge follows the app accent (sky blue by default since
// the 1.8.0 colour correction) so community surfaces carry the one
// app colour identity.
private val AdminBadgeColor: Color
    @Composable get() = KairoxAccent

private fun formatRelativeTime(timestamp: Timestamp?): String {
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

@Composable
private fun AuthorAvatar(name: String, photoUrl: String, size: Int = 40) {
    if (photoUrl.isNotBlank()) {
        AnifamAsyncImage(
            url = photoUrl,
            contentDescription = "$name avatar",
            modifier = Modifier
                .size(size.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    } else {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(size.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = name.trim().firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleSmall,
                    color = KairoxAccent
                )
            }
        }
    }
}

@Composable
private fun AdminBadge() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = AdminBadgeColor
    ) {
        Text(
            text = "Admin",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun TypeTag(type: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = KairoxAccent.copy(alpha = 0.15f)
    ) {
        Text(
            text = communityPostTypeLabel(type),
            style = MaterialTheme.typography.labelSmall,
            color = KairoxAccent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun VotePill(
    score: Long,
    ownVote: Long,
    onVote: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onVote(1) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Upvote",
                    tint = if (ownVote == 1L) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = { onVote(-1) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Downvote",
                    tint = if (ownVote == -1L) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AttachedAnimeCard(
    animeId: String,
    animeTitle: String,
    posterUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(8.dp)
        ) {
            AnifamAsyncImage(
                url = posterUrl,
                contentDescription = "$animeTitle poster",
                modifier = Modifier
                    .size(width = 36.dp, height = 50.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = animeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "View anime",
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoxAccent
                )
            }
        }
    }
}

private val TIER_LABELS: List<String> = listOf("S", "A", "B", "C", "D")

/** AniFam-style tier row colours (the app accent stays cyan everywhere else). */
private val TierLabelColors: Map<String, Color> = mapOf(
    "S" to Color(0xFFFF7F7F),
    "A" to Color(0xFFFFBF7F),
    "B" to Color(0xFFFFDF7F),
    "C" to Color(0xFFBFFF7F),
    "D" to Color(0xFF7FBFFF)
)

/** Poll options as tappable rows with percentage bars; tapping votes (or un-votes). */
@Composable
private fun PollSection(
    post: CommunityPost,
    ownChoice: String?,
    onChoice: (String) -> Unit
) {
    val total = post.pollTotalVotes
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        post.pollOptions.forEachIndexed { index, option ->
            val count = post.pollCounts.getOrElse(index) { 0L }
            val pct = if (total > 0L) (count * 100L / total).toInt() else 0
            val selected = ownChoice == index.toString()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .then(
                        if (selected) Modifier.background(KairoxAccent.copy(alpha = 0.14f))
                        else Modifier
                    )
                    .clickable { onChoice(index.toString()) }
                    .testTag("poll_option_${post.id}_$index")
            ) {
                if (total > 0L) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(pct / 100f)
                            .background(
                                if (selected) KairoxAccent.copy(alpha = 0.40f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                            )
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Text(
            text = if (total == 1L) "1 vote" else "$total votes",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Matchup: two posters head to head with a VS badge and a percentage split bar. */
@Composable
private fun MatchupSection(
    post: CommunityPost,
    ownChoice: String?,
    onChoice: (String) -> Unit
) {
    val total = post.matchupTotalVotes
    val pctA = if (total > 0L) (post.votesA * 100L / total).toInt() else 0
    val pctB = if (total > 0L) 100 - pctA else 0
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(36.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MatchupSide(
                    title = post.animeATitle,
                    posterUrl = post.animeAPoster,
                    votes = post.votesA,
                    pct = if (total > 0L) pctA else null,
                    selected = ownChoice == "a",
                    onVote = { onChoice("a") },
                    modifier = Modifier.weight(1f)
                )
                MatchupSide(
                    title = post.animeBTitle,
                    posterUrl = post.animeBPoster,
                    votes = post.votesB,
                    pct = if (total > 0L) pctB else null,
                    selected = ownChoice == "b",
                    onVote = { onChoice("b") },
                    modifier = Modifier.weight(1f)
                )
            }
            Surface(
                shape = CircleShape,
                color = KairoxAccent,
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.Center)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        // Split bar (50/50 neutral until the first vote lands).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            val aWeight = if (total > 0L) pctA.toFloat() else 50f
            val bWeight = if (total > 0L) pctB.toFloat() else 50f
            if (aWeight > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(aWeight)
                        .background(KairoxAccent)
                )
            }
            if (bWeight > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(bWeight)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                )
            }
        }
        Text(
            text = if (total == 1L) "1 vote" else "$total votes",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MatchupSide(
    title: String,
    posterUrl: String,
    votes: Long,
    pct: Int?,
    selected: Boolean,
    onVote: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(2.dp, KairoxAccent) else null,
        modifier = modifier.clickable { onVote() }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(8.dp)
        ) {
            AnifamAsyncImage(
                url = posterUrl,
                contentDescription = "$title poster",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (pct != null) "$pct% · $votes" else "$votes votes",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Tier list: one coloured label + horizontal poster strip per non-empty row. */
@Composable
private fun TierListSection(
    post: CommunityPost,
    onAnimeClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        post.tierRows.filter { it.animeIds.isNotEmpty() }.forEach { row ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TierLabelColors[row.label] ?: MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = row.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1A1A1A)
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(row.animeIds.indices.toList(), key = { index -> row.animeIds[index] }) { index ->
                        AnifamAsyncImage(
                            url = row.animePosters.getOrElse(index) { "" },
                            contentDescription = row.animeTitles.getOrElse(index) { "" },
                            modifier = Modifier
                                .size(width = 46.dp, height = 62.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onAnimeClick(row.animeIds[index]) },
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}

/** Renders the builder payload of a post (poll / matchup / tier list), if any. */
@Composable
private fun BuilderSection(
    post: CommunityPost,
    ownPollChoice: String?,
    onBuilderVote: (String) -> Unit,
    onAnimeClick: (String) -> Unit
) {
    when (post.type) {
        "poll" -> if (post.pollOptions.size >= 2) {
            PollSection(post = post, ownChoice = ownPollChoice, onChoice = onBuilderVote)
        }

        "matchup" -> if (post.animeAId.isNotBlank() && post.animeBId.isNotBlank()) {
            MatchupSection(post = post, ownChoice = ownPollChoice, onChoice = onBuilderVote)
        }

        "tier_list" -> if (post.tierRows.any { it.animeIds.isNotEmpty() }) {
            TierListSection(post = post, onAnimeClick = onAnimeClick)
        }
    }
}

/** Shared post header block used by both the feed card and the detail screen. */
@Composable
private fun PostHeader(
    post: CommunityPost,
    fullBody: Boolean,
    canModerate: Boolean,
    isAdmin: Boolean,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onEdit: (() -> Unit)? = null
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AuthorAvatar(name = post.authorName, photoUrl = post.authorPhotoUrl)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (post.authorRole == "admin") AdminBadge()
                }
                Text(
                    text = formatRelativeTime(post.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (canModerate) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Post actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        if (isAdmin) {
                            DropdownMenuItem(
                                text = { Text(if (post.pinned) "Unpin post" else "Pin post") },
                                onClick = {
                                    menuOpen = false
                                    onTogglePin()
                                }
                            )
                        }
                        if (onEdit != null) {
                            DropdownMenuItem(
                                text = { Text("Edit post") },
                                onClick = {
                                    menuOpen = false
                                    onEdit()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete post") },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (post.pinned) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = "Pinned",
                    tint = KairoxAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
            TypeTag(post.type)
        }

        // Builder posts (matchup / tier list) may carry no title — skip it then.
        if (post.title.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (post.body.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = post.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (fullBody) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PostCard(
    post: CommunityPost,
    ownVote: Long,
    ownPollChoice: String?,
    currentUserId: String,
    isAdmin: Boolean,
    onOpen: () -> Unit,
    onVote: (Int) -> Unit,
    onBuilderVote: (String) -> Unit,
    onAnimeClick: (String) -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .testTag("community_post_${post.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            PostHeader(
                post = post,
                fullBody = false,
                canModerate = isAdmin || post.authorId == currentUserId,
                isAdmin = isAdmin,
                onTogglePin = onTogglePin,
                onDelete = onDelete,
                onEdit = if (post.authorId == currentUserId) onEdit else null
            )
            if (post.animeId.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                AttachedAnimeCard(
                    animeId = post.animeId,
                    animeTitle = post.animeTitle,
                    posterUrl = post.posterUrl,
                    onClick = { onAnimeClick(post.animeId) }
                )
            }
            if (post.type in COMMUNITY_BUILDER_TYPES) {
                Spacer(modifier = Modifier.height(10.dp))
                BuilderSection(
                    post = post,
                    ownPollChoice = ownPollChoice,
                    onBuilderVote = onBuilderVote,
                    onAnimeClick = onAnimeClick
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                VotePill(
                    score = post.score,
                    ownVote = ownVote,
                    onVote = onVote
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onOpen() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ModeComment,
                        contentDescription = "Comments",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = post.commentCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    viewModel: CommunityViewModel,
    onOpenPost: (String) -> Unit,
    onCompose: () -> Unit,
    onSignInRequired: () -> Unit,
    onAnimeClick: (String) -> Unit,
    onEditPost: (String) -> Unit = {}
) {
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val userVotes by viewModel.userVotes.collectAsStateWithLifecycle()
    val userPollVotes by viewModel.userPollVotes.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedType.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val signedIn = viewModel.isSignedIn

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Community",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp)
            )
            Text(
                text = "Posts, polls, matchups and tier lists from KaiRox fans",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { viewModel.selectType(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KairoxAccent,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(COMMUNITY_POST_TYPES, key = { it.first }) { (value, label) ->
                    FilterChip(
                        selected = selectedType == value,
                        onClick = { viewModel.selectType(value) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KairoxAccent,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Sort toggle: Newest (pinned first) / Top by score.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Sort",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilterChip(
                    selected = sort == FeedSort.NEWEST,
                    onClick = { viewModel.setSort(FeedSort.NEWEST) },
                    label = { Text("Newest") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KairoxAccent,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("community_sort_newest")
                )
                FilterChip(
                    selected = sort == FeedSort.TOP,
                    onClick = { viewModel.setSort(FeedSort.TOP) },
                    label = { Text("Top") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KairoxAccent,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("community_sort_top")
                )
            }

            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                if (posts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selectedType != null) {
                                "No ${communityPostTypeLabel(selectedType!!)} posts yet — be the first to share one!"
                            } else {
                                "No posts yet — start the conversation!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(posts, key = { it.id }) { post ->
                            PostCard(
                                post = post,
                                ownVote = userVotes[post.id] ?: 0L,
                                ownPollChoice = userPollVotes[post.id],
                                currentUserId = viewModel.currentUserId,
                                isAdmin = isAdmin,
                                onOpen = { onOpenPost(post.id) },
                                onVote = { direction ->
                                    if (signedIn) viewModel.vote(post, direction)
                                    else onSignInRequired()
                                },
                                onBuilderVote = { choice ->
                                    if (signedIn) viewModel.builderVote(post, choice)
                                    else onSignInRequired()
                                },
                                onAnimeClick = onAnimeClick,
                                onTogglePin = { viewModel.setPinned(post, !post.pinned) },
                                onDelete = { viewModel.deletePost(post) },
                                onEdit = { onEditPost(post.id) }
                            )
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { if (signedIn) onCompose() else onSignInRequired() },
            containerColor = KairoxAccent,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("community_new_post_fab")
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("New post")
        }
    }
}

@Composable
fun PostDetailScreen(
    viewModel: PostDetailViewModel,
    onBack: () -> Unit,
    onAnimeClick: (String) -> Unit,
    onSignInRequired: () -> Unit,
    onEditPost: (String) -> Unit = {}
) {
    val post by viewModel.post.collectAsStateWithLifecycle()
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    val ownVote by viewModel.ownVote.collectAsStateWithLifecycle()
    val ownPollChoice by viewModel.ownPollChoice.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val sending by viewModel.sending.collectAsStateWithLifecycle()
    val likedCommentIds by viewModel.likedCommentIds.collectAsStateWithLifecycle()
    var commentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<PostComment?>(null) }
    var wasLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(post) {
        if (post != null) wasLoaded = true
    }
    // The post was deleted (by its author or an admin): leave the screen.
    LaunchedEffect(wasLoaded, post) {
        if (wasLoaded && post == null) onBack()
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
                text = "Post",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        val currentPost = post
        if (currentPost == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = KairoxAccent)
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    PostHeader(
                        post = currentPost,
                        fullBody = true,
                        canModerate = isAdmin || currentPost.authorId == viewModel.currentUserId,
                        isAdmin = isAdmin,
                        onTogglePin = { viewModel.setPinned(!currentPost.pinned) },
                        onDelete = { viewModel.deletePost() },
                        onEdit = if (currentPost.authorId == viewModel.currentUserId) {
                            { onEditPost(currentPost.id) }
                        } else {
                            null
                        }
                    )
                    if (currentPost.animeId.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AttachedAnimeCard(
                            animeId = currentPost.animeId,
                            animeTitle = currentPost.animeTitle,
                            posterUrl = currentPost.posterUrl,
                            onClick = { onAnimeClick(currentPost.animeId) }
                        )
                    }
                    if (currentPost.type in COMMUNITY_BUILDER_TYPES) {
                        Spacer(modifier = Modifier.height(12.dp))
                        BuilderSection(
                            post = currentPost,
                            ownPollChoice = ownPollChoice,
                            onBuilderVote = { choice ->
                                if (viewModel.isSignedIn) viewModel.builderVote(choice)
                                else onSignInRequired()
                            },
                            onAnimeClick = onAnimeClick
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    VotePill(
                        score = currentPost.score,
                        ownVote = ownVote,
                        onVote = { direction ->
                            if (viewModel.isSignedIn) viewModel.vote(direction)
                            else onSignInRequired()
                        }
                    )
                }
            }

            item {
                Text(
                    text = "Comments (${comments.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (comments.isEmpty()) {
                item {
                    Text(
                        text = "No comments yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // One-level threading: top-level comments in order, each
                // followed by its replies (indented in the row layout).
                val topLevel = comments.filter { it.parentId.isBlank() }
                val repliesByParent = comments
                    .filter { it.parentId.isNotBlank() }
                    .groupBy { it.parentId }
                items(topLevel, key = { it.id }) { comment ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CommentRow(
                            comment = comment,
                            isReply = false,
                            liked = comment.id in likedCommentIds,
                            canDelete = isAdmin || comment.authorId == viewModel.currentUserId,
                            onLike = {
                                if (viewModel.isSignedIn) viewModel.toggleCommentLike(comment)
                                else onSignInRequired()
                            },
                            onReply = {
                                if (viewModel.isSignedIn) replyingTo = comment
                                else onSignInRequired()
                            },
                            onDelete = { viewModel.deleteComment(comment) }
                        )
                        val replies = repliesByParent[comment.id].orEmpty()
                        if (replies.isNotEmpty()) {
                            // YouTube-style thread: a vertical connector
                            // line under the parent's avatar, with the
                            // replies indented beside it.
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .padding(start = 15.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(1.dp))
                                        .background(
                                            MaterialTheme.colorScheme.outlineVariant
                                        )
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    replies.forEach { reply ->
                                        CommentRow(
                                            comment = reply,
                                            isReply = true,
                                            replyingToName = comment.authorName,
                                            liked = reply.id in likedCommentIds,
                                            canDelete = isAdmin ||
                                                reply.authorId == viewModel.currentUserId,
                                            onLike = {
                                                if (viewModel.isSignedIn) {
                                                    viewModel.toggleCommentLike(reply)
                                                } else {
                                                    onSignInRequired()
                                                }
                                            },
                                            onReply = null,
                                            onDelete = { viewModel.deleteComment(reply) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add-comment bar (guests get the sign-in prompt instead). When a
        // reply is in progress a chip above the bar names the target and
        // can cancel it; sending then posts a one-level reply.
        if (viewModel.isSignedIn) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                val replyTarget = replyingTo
                if (replyTarget != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = "Replying to ${replyTarget.authorName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = KairoxAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { replyingTo = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cancel reply",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { if (it.length <= 1000) commentText = it },
                        placeholder = {
                            Text(if (replyTarget != null) "Write a reply…" else "Add a comment…")
                        },
                        maxLines = 3,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val parent = replyingTo
                            if (parent != null) {
                                viewModel.addReply(parent, commentText)
                            } else {
                                viewModel.addComment(commentText)
                            }
                            commentText = ""
                            replyingTo = null
                        },
                        enabled = commentText.isNotBlank() && !sending
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send comment",
                            tint = if (commentText.isNotBlank()) KairoxAccent
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            Button(
                onClick = onSignInRequired,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KairoxAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text("Sign in to comment")
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: PostComment,
    isReply: Boolean,
    liked: Boolean,
    canDelete: Boolean,
    onLike: () -> Unit,
    onReply: (() -> Unit)?,
    onDelete: () -> Unit,
    replyingToName: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AuthorAvatar(
            name = comment.authorName,
            photoUrl = comment.authorPhotoUrl,
            size = if (isReply) 28 else 32
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = comment.authorName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatRelativeTime(comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isReply && !replyingToName.isNullOrBlank()) {
                Text(
                    text = "Replying to $replyingToName",
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoxAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = comment.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            // Like + reply actions (rules v6): the heart reflects the
            // commentVotes doc; the count is the comment's likeCount.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onLike,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (liked) "Unlike comment" else "Like comment",
                        tint = if (liked) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (comment.likeCount > 0L) {
                    Text(
                        text = comment.likeCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (liked) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onReply != null) {
                    TextButton(onClick = onReply) {
                        Text(
                            text = "Reply",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (canDelete) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete comment",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/** Which catalog selection the composer picker sheet is currently serving. */
private sealed interface PickerTarget {
    data object Attach : PickerTarget
    data object MatchupA : PickerTarget
    data object MatchupB : PickerTarget
    data class Tier(val label: String) : PickerTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostComposerScreen(
    viewModel: PostComposerViewModel,
    onBack: () -> Unit,
    onPublished: () -> Unit,
    editingPostId: String = ""
) {
    val context = LocalContext.current
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val publishing by viewModel.publishing.collectAsStateWithLifecycle()
    val editingPost by viewModel.editingPost.collectAsStateWithLifecycle()
    val isEditMode = editingPostId.isNotBlank()

    var postType by remember { mutableStateOf("general") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var attached by remember { mutableStateOf<Anime?>(null) }
    // Poll builder state: 2–4 option fields.
    var pollOptions by remember { mutableStateOf(listOf("", "")) }
    // Matchup builder state: the two titles going head to head.
    var matchupA by remember { mutableStateOf<Anime?>(null) }
    var matchupB by remember { mutableStateOf<Anime?>(null) }
    // Tier-list builder state: row label -> picked titles, in pick order.
    var tierPicks by remember { mutableStateOf<Map<String, List<Anime>>>(emptyMap()) }
    var pickerTarget by remember { mutableStateOf<PickerTarget?>(null) }
    var pickerQuery by remember { mutableStateOf("") }

    // Edit mode: seed every field from the post being edited, once per post.
    var seededEditId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(editingPost?.id) {
        val post = editingPost
        if (post != null && seededEditId != post.id) {
            seededEditId = post.id
            postType = post.type
            title = post.title
            body = post.body
            attached = if (post.animeId.isNotBlank()) {
                Anime(id = post.animeId, title = post.animeTitle, posterUrl = post.posterUrl)
            } else {
                null
            }
            if (post.pollOptions.isNotEmpty()) {
                pollOptions = post.pollOptions
            }
            matchupA = if (post.animeAId.isNotBlank()) {
                Anime(id = post.animeAId, title = post.animeATitle, posterUrl = post.animeAPoster)
            } else {
                null
            }
            matchupB = if (post.animeBId.isNotBlank()) {
                Anime(id = post.animeBId, title = post.animeBTitle, posterUrl = post.animeBPoster)
            } else {
                null
            }
            tierPicks = post.tierRows.associate { row ->
                row.label to row.animeIds.indices.map { index ->
                    Anime(
                        id = row.animeIds[index],
                        title = row.animeTitles.getOrElse(index) { "" },
                        posterUrl = row.animePosters.getOrElse(index) { "" }
                    )
                }
            }
        }
    }

    val isBuilder = postType in COMMUNITY_BUILDER_TYPES
    // The rules validator (isValidPost) requires title AND body of at
    // least 1 char for EVERY post type — the old composer let matchup /
    // tier-list (and poll bodies) go out blank, and those publishes were
    // silently denied. All types now require both fields.
    val canPublish = title.isNotBlank() && body.isNotBlank() && when (postType) {
        "poll" -> pollOptions.size in 2..4 &&
            pollOptions.all { it.isNotBlank() }

        "matchup" -> matchupA != null && matchupB != null && matchupA?.id != matchupB?.id
        "tier_list" -> tierPicks.values.any { it.isNotEmpty() }
        else -> true
    } && !publishing && (!isEditMode || editingPost != null)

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
                text = if (isEditMode) "Edit post" else "New post",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    viewModel.publish(
                        type = postType,
                        title = title,
                        body = body,
                        anime = if (isBuilder) null else attached,
                        pollOptions = if (postType == "poll") {
                            pollOptions.map { it.trim() }
                        } else {
                            emptyList()
                        },
                        matchupA = if (postType == "matchup") matchupA else null,
                        matchupB = if (postType == "matchup") matchupB else null,
                        tierRows = if (postType == "tier_list") {
                            TIER_LABELS.map { label ->
                                val picks = tierPicks[label].orEmpty()
                                TierRow(
                                    label = label,
                                    animeIds = picks.map { it.id },
                                    animeTitles = picks.map { it.title },
                                    animePosters = picks.map { it.posterUrl }
                                )
                            }
                        } else {
                            emptyList()
                        },
                        clearAttachment = editingPost?.let {
                            it.animeId.isNotBlank() && attached == null
                        } ?: false
                    ) { success ->
                        if (success) {
                            onPublished()
                        } else {
                            Toast.makeText(
                                context,
                                if (isEditMode) {
                                    "Could not save changes. Check your connection and try again."
                                } else {
                                    "Could not publish. Check your connection and try again."
                                },
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                },
                enabled = canPublish,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KairoxAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .padding(end = 12.dp)
                    .testTag("composer_publish_button")
            ) {
                Text(
                    when {
                        publishing && isEditMode -> "Saving…"
                        publishing -> "Publishing…"
                        isEditMode -> "Save changes"
                        else -> "Publish"
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Post type chips — all ten types; the three builders switch the
            // composer into their dedicated modes below. In edit mode the
            // type is fixed (the builder payloads are type-specific).
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(COMMUNITY_POST_TYPES, key = { it.first }) { (value, label) ->
                    FilterChip(
                        selected = postType == value,
                        onClick = { postType = value },
                        enabled = !isEditMode,
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KairoxAccent,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 150) title = it },
                    label = {
                        Text(
                            when (postType) {
                                "poll" -> "Question"
                                "matchup", "tier_list" -> "Title / caption"
                                else -> "Title"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "${title.length}/150",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }

            Column {
                OutlinedTextField(
                    value = body,
                    onValueChange = { if (it.length <= 5000) body = it },
                    label = {
                        Text(
                            when (postType) {
                                "poll" -> "Details"
                                "matchup", "tier_list" -> "Caption"
                                else -> "What's on your mind?"
                            }
                        )
                    },
                    minLines = if (isBuilder) 3 else 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "${body.length}/5000",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }

            // ---- Builder modes -------------------------------------------------
            if (postType == "poll") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Poll options",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    pollOptions.forEachIndexed { index, option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = option,
                                onValueChange = { newValue ->
                                    if (newValue.length <= 80) {
                                        pollOptions = pollOptions.toMutableList()
                                            .also { it[index] = newValue }
                                    }
                                },
                                label = { Text("Option ${index + 1}") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (pollOptions.size > 2) {
                                IconButton(
                                    onClick = {
                                        pollOptions = pollOptions.filterIndexed { i, _ -> i != index }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove option",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    if (pollOptions.size < 4) {
                        OutlinedButton(onClick = { pollOptions = pollOptions + "" }) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add option")
                        }
                    }
                }
            }

            if (postType == "matchup") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pick the two titles going head to head",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MatchupPickRow(
                        label = "First title",
                        anime = matchupA,
                        onPick = { pickerTarget = PickerTarget.MatchupA },
                        onClear = { matchupA = null },
                        editable = !isEditMode
                    )
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = KairoxAccent,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    MatchupPickRow(
                        label = "Second title",
                        anime = matchupB,
                        onPick = { pickerTarget = PickerTarget.MatchupB },
                        onClear = { matchupB = null },
                        editable = !isEditMode
                    )
                    if (isEditMode) {
                        Text(
                            text = "The two titles can't be changed after posting.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (matchupA != null && matchupA?.id == matchupB?.id) {
                        Text(
                            text = "Pick two different titles.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (postType == "tier_list") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    TIER_LABELS.forEach { label ->
                        val picks = tierPicks[label].orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            TierLabelColors[label]
                                                ?: MaterialTheme.colorScheme.surfaceVariant
                                        )
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFF1A1A1A)
                                    )
                                }
                                Text(
                                    text = "$label tier",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = { pickerTarget = PickerTarget.Tier(label) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add anime")
                                }
                            }
                            if (picks.isEmpty()) {
                                Text(
                                    text = "No titles in this row yet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(picks, key = { it.id }) { anime ->
                                        Box {
                                            AnifamAsyncImage(
                                                url = anime.posterUrl,
                                                contentDescription = "${anime.title} poster",
                                                modifier = Modifier
                                                    .size(width = 46.dp, height = 62.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surface,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(20.dp)
                                                    .clickable {
                                                        tierPicks = tierPicks +
                                                            (label to picks.filter { it.id != anime.id })
                                                    }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Remove ${anime.title}",
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---- Single-anime attachment (text post types only) ----------------
            if (!isBuilder) {
                val attachedAnime = attached
                if (attachedAnime == null) {
                    OutlinedButton(
                        onClick = { pickerTarget = PickerTarget.Attach },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Attach an anime")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            AnifamAsyncImage(
                                url = attachedAnime.posterUrl,
                                contentDescription = "${attachedAnime.title} poster",
                                modifier = Modifier
                                    .size(width = 36.dp, height = 50.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = attachedAnime.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { attached = null }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove attachment",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activeTarget = pickerTarget
    if (activeTarget != null) {
        val sheetState = rememberModalBottomSheetState()
        val multiSelect = activeTarget is PickerTarget.Tier
        ModalBottomSheet(
            onDismissRequest = { pickerTarget = null },
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.navigationBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = when (activeTarget) {
                            PickerTarget.Attach -> "Attach an anime"
                            PickerTarget.MatchupA -> "Choose the first title"
                            PickerTarget.MatchupB -> "Choose the second title"
                            is PickerTarget.Tier -> "Add anime to the ${activeTarget.label} tier"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    if (multiSelect) {
                        Button(
                            onClick = { pickerTarget = null },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KairoxAccent,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Done")
                        }
                    }
                }
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    label = { Text("Search the catalog") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
                val filtered = remember(pickerQuery, catalog) {
                    if (pickerQuery.isBlank()) catalog
                    else catalog.filter {
                        it.title.contains(pickerQuery, ignoreCase = true)
                    }
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { anime ->
                        val alreadyPicked = when (activeTarget) {
                            is PickerTarget.Tier ->
                                tierPicks[activeTarget.label].orEmpty().any { it.id == anime.id }

                            else -> false
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when (activeTarget) {
                                        PickerTarget.Attach -> {
                                            attached = anime
                                            pickerTarget = null
                                        }

                                        PickerTarget.MatchupA -> {
                                            matchupA = anime
                                            pickerTarget = null
                                        }

                                        PickerTarget.MatchupB -> {
                                            matchupB = anime
                                            pickerTarget = null
                                        }

                                        is PickerTarget.Tier -> {
                                            // Multi-add: the sheet stays open so
                                            // several titles can go into the row.
                                            val current = tierPicks[activeTarget.label].orEmpty()
                                            if (current.none { it.id == anime.id }) {
                                                tierPicks = tierPicks +
                                                    (activeTarget.label to (current + anime))
                                            }
                                        }
                                    }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                AnifamAsyncImage(
                                    url = anime.posterUrl,
                                    contentDescription = "${anime.title} poster",
                                    modifier = Modifier
                                        .size(width = 36.dp, height = 50.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = anime.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (alreadyPicked) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Added",
                                        tint = KairoxAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One side of the matchup composer: a choose-button or the picked title with a clear action. */
@Composable
private fun MatchupPickRow(
    label: String,
    anime: Anime?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    editable: Boolean = true
) {
    if (anime == null) {
        OutlinedButton(
            onClick = onPick,
            enabled = editable,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.Movie,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(label)
        }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(8.dp)
            ) {
                AnifamAsyncImage(
                    url = anime.posterUrl,
                    contentDescription = "${anime.title} poster",
                    modifier = Modifier
                        .size(width = 36.dp, height = 50.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = KairoxAccent
                    )
                    Text(
                        text = anime.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (editable) {
                    IconButton(onClick = onClear) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear $label",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
