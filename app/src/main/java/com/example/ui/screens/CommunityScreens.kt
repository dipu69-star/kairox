package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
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
import com.example.data.model.COMMUNITY_POST_TYPES
import com.example.data.model.CommunityPost
import com.example.data.model.PostComment
import com.example.data.model.communityPostTypeLabel
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.theme.AnifamCyan
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.PostComposerViewModel
import com.example.ui.viewmodel.PostDetailViewModel
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private val AdminBadgeColor = Color(0xFFD32F2F)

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
                    color = AnifamCyan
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
        color = AnifamCyan.copy(alpha = 0.15f)
    ) {
        Text(
            text = communityPostTypeLabel(type),
            style = MaterialTheme.typography.labelSmall,
            color = AnifamCyan,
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
                    tint = if (ownVote == 1L) AnifamCyan else MaterialTheme.colorScheme.onSurfaceVariant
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
                    tint = if (ownVote == -1L) AnifamCyan else MaterialTheme.colorScheme.onSurfaceVariant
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
                    color = AnifamCyan
                )
            }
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
    onDelete: () -> Unit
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
                    tint = AnifamCyan,
                    modifier = Modifier.size(14.dp)
                )
            }
            TypeTag(post.type)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = post.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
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
    currentUserId: String,
    isAdmin: Boolean,
    onOpen: () -> Unit,
    onVote: (Int) -> Unit,
    onAnimeClick: (String) -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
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
                onDelete = onDelete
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

@Composable
fun CommunityScreen(
    viewModel: CommunityViewModel,
    onOpenPost: (String) -> Unit,
    onCompose: () -> Unit,
    onSignInRequired: () -> Unit,
    onAnimeClick: (String) -> Unit
) {
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val userVotes by viewModel.userVotes.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedType.collectAsStateWithLifecycle()
    val signedIn = viewModel.isSignedIn

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Community",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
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
                            selectedContainerColor = AnifamCyan,
                            selectedLabelColor = Color(0xFF04131B)
                        )
                    )
                }
                items(COMMUNITY_POST_TYPES, key = { it.first }) { (value, label) ->
                    FilterChip(
                        selected = selectedType == value,
                        onClick = { viewModel.selectType(value) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AnifamCyan,
                            selectedLabelColor = Color(0xFF04131B)
                        )
                    )
                }
            }

            if (posts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No posts yet — start the conversation!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            currentUserId = viewModel.currentUserId,
                            isAdmin = isAdmin,
                            onOpen = { onOpenPost(post.id) },
                            onVote = { direction ->
                                if (signedIn) viewModel.vote(post, direction)
                                else onSignInRequired()
                            },
                            onAnimeClick = onAnimeClick,
                            onTogglePin = { viewModel.setPinned(post, !post.pinned) },
                            onDelete = { viewModel.deletePost(post) }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { if (signedIn) onCompose() else onSignInRequired() },
            containerColor = AnifamCyan,
            contentColor = Color(0xFF04131B),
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
    onSignInRequired: () -> Unit
) {
    val post by viewModel.post.collectAsStateWithLifecycle()
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    val ownVote by viewModel.ownVote.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val sending by viewModel.sending.collectAsStateWithLifecycle()
    var commentText by remember { mutableStateOf("") }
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
                CircularProgressIndicator(color = AnifamCyan)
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
                        onDelete = { viewModel.deletePost() }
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
                items(comments, key = { it.id }) { comment ->
                    CommentRow(
                        comment = comment,
                        canDelete = isAdmin || comment.authorId == viewModel.currentUserId,
                        onDelete = { viewModel.deleteComment(comment) }
                    )
                }
            }
        }

        // Add-comment bar (guests get the sign-in prompt instead)
        if (viewModel.isSignedIn) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 1000) commentText = it },
                    placeholder = { Text("Add a comment…") },
                    maxLines = 3,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        viewModel.addComment(commentText)
                        commentText = ""
                    },
                    enabled = commentText.isNotBlank() && !sending
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send comment",
                        tint = if (commentText.isNotBlank()) AnifamCyan
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Button(
                onClick = onSignInRequired,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AnifamCyan,
                    contentColor = Color(0xFF04131B)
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
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AuthorAvatar(name = comment.authorName, photoUrl = comment.authorPhotoUrl, size = 32)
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
            Text(
                text = comment.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostComposerScreen(
    viewModel: PostComposerViewModel,
    onBack: () -> Unit,
    onPublished: () -> Unit
) {
    val context = LocalContext.current
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val publishing by viewModel.publishing.collectAsStateWithLifecycle()

    var postType by remember { mutableStateOf("general") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var attached by remember { mutableStateOf<Anime?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }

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
                text = "New post",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    viewModel.publish(postType, title, body, attached) { success ->
                        if (success) {
                            onPublished()
                        } else {
                            Toast.makeText(
                                context,
                                "Could not publish. Check your connection and try again.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                },
                enabled = title.isNotBlank() && body.isNotBlank() && !publishing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AnifamCyan,
                    contentColor = Color(0xFF04131B)
                ),
                modifier = Modifier
                    .padding(end = 12.dp)
                    .testTag("composer_publish_button")
            ) {
                Text(if (publishing) "Publishing…" else "Publish")
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Post type chips — the seven supported types only.
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(COMMUNITY_POST_TYPES, key = { it.first }) { (value, label) ->
                    FilterChip(
                        selected = postType == value,
                        onClick = { postType = value },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AnifamCyan,
                            selectedLabelColor = Color(0xFF04131B)
                        )
                    )
                }
            }

            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 150) title = it },
                    label = { Text("Title") },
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
                    label = { Text("What's on your mind?") },
                    minLines = 6,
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

            val attachedAnime = attached
            if (attachedAnime == null) {
                OutlinedButton(
                    onClick = { showPicker = true },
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

    if (showPicker) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.navigationBarsPadding()) {
                Text(
                    text = "Attach an anime",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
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
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    attached = anime
                                    showPicker = false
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
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
