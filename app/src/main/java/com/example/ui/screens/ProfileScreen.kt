package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.data.remote.signOut
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.decodeProfileImage
import com.example.ui.theme.AnifamCyan
import com.example.ui.theme.profileAccent
import com.example.ui.theme.AnifamRose
import com.example.ui.theme.AnifamViolet
import com.example.ui.viewmodel.ProfileSettingsViewModel

@Composable
fun ProfileScreen(
    viewModel: ProfileSettingsViewModel,
    isSignedIn: Boolean = true,
    onOpenAuth: () -> Unit = {},
    onOpenWatchlist: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenContinueWatching: () -> Unit,
    onOpenWatchHistory: () -> Unit,
    onOpenDownloads: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenEditProfile: () -> Unit = {},
    onSignedOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when (val current = state) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AnifamCyan)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    AnifamErrorState(message = current.message, onRetry = viewModel::retry)
                }
            }

            is UiState.Success -> {
                val data = current.data
                val profile = data.profile

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(bottom = padding.calculateBottomPadding()),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text(
                            text = "Profile",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // User Card — banner header (1.4.2): the banner image
                    // when one is set, otherwise the gradient of the user's
                    // chosen accent; avatar is the photo when set, otherwise
                    // an initial-letter avatar tinted by the accent.
                    item {
                        val accent = profileAccent(profile?.accentKey)
                        val displayName = if (isSignedIn) {
                            profile?.displayName?.ifBlank { "Anime Fan" } ?: "Anime Fan"
                        } else {
                            "Guest"
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                ) {
                                    if (isSignedIn && !profile?.bannerData.isNullOrBlank()) {
                                        AnifamAsyncImage(
                                            data = decodeProfileImage(profile?.bannerData),
                                            contentDescription = "Profile banner",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else if (isSignedIn && !profile?.bannerUrl.isNullOrBlank()) {
                                        AnifamAsyncImage(
                                            url = profile?.bannerUrl.orEmpty(),
                                            contentDescription = "Profile banner",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Brush.horizontalGradient(accent.gradient))
                                        )
                                    }
                                    if (isSignedIn) {
                                        IconButton(
                                            onClick = onOpenEditProfile,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.35f))
                                                .testTag("profile_edit_button")
                                        ) {
                                            Icon(
                                                Icons.Filled.Edit,
                                                contentDescription = "Edit profile",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    ProfileAvatar(
                                        name = displayName,
                                        photoUrl = if (isSignedIn) profile?.photoUrl else null,
                                        accent = accent.solid,
                                        size = 68,
                                        photoData = if (isSignedIn) {
                                            decodeProfileImage(profile?.photoData)
                                        } else {
                                            null
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isSignedIn && !profile?.email.isNullOrBlank()) {
                                            Text(
                                                text = profile?.email.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (isSignedIn) {
                                                "KaiRox Member • Cloud Synced"
                                            } else {
                                                "Guest • Sign in to sync your lists"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent.solid
                                        )
                                        if (isSignedIn && !profile?.bio.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = profile?.bio.orEmpty(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Stats Row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                label = "Watchlist",
                                count = data.watchlistCount,
                                accent = AnifamCyan,
                                onClick = onOpenWatchlist,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                label = "Favorites",
                                count = data.favoritesCount,
                                accent = AnifamRose,
                                onClick = onOpenFavorites,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                label = "Watched",
                                count = data.watchedCount,
                                accent = AnifamViolet,
                                onClick = onOpenWatchHistory,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Library Shortcuts
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column {
                                ProfileMenuRow(
                                    icon = Icons.Filled.PlayCircle,
                                    title = "Continue Watching",
                                    subtitle = "Pick up unfinished episodes",
                                    onClick = onOpenContinueWatching,
                                    tag = "profile_continue_watching"
                                )
                                ProfileMenuRow(
                                    icon = Icons.Filled.Bookmark,
                                    title = "Watchlist",
                                    subtitle = "${data.watchlistCount} saved titles",
                                    onClick = onOpenWatchlist,
                                    tag = "profile_watchlist"
                                )
                                ProfileMenuRow(
                                    icon = Icons.Filled.Favorite,
                                    title = "Favorites",
                                    subtitle = "${data.favoritesCount} favorite series",
                                    onClick = onOpenFavorites,
                                    tag = "profile_favorites"
                                )
                                ProfileMenuRow(
                                    icon = Icons.Filled.History,
                                    title = "Watch History",
                                    subtitle = "${data.watchedCount} episodes recorded",
                                    onClick = onOpenWatchHistory,
                                    tag = "profile_history"
                                )
                                ProfileMenuRow(
                                    icon = Icons.Filled.Download,
                                    title = "Downloads",
                                    subtitle = "Watch downloaded episodes offline",
                                    onClick = onOpenDownloads,
                                    tag = "profile_downloads"
                                )
                            }
                        }
                    }

                    // App Controls
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column {
                                ProfileMenuRow(
                                    icon = Icons.Filled.Settings,
                                    title = "Settings",
                                    subtitle = "Theme, playback quality & subtitles",
                                    onClick = onOpenSettings,
                                    tag = "profile_settings"
                                )
                                ProfileMenuRow(
                                    icon = Icons.Filled.Info,
                                    title = "About KaiRox",
                                    subtitle = "KaiRox app info & backend status",
                                    onClick = onOpenAbout,
                                    tag = "profile_about"
                                )
                            }
                        }
                    }

                    // Sign in (guests) / Logout (signed-in users)
                    item {
                        if (isSignedIn) {
                            OutlinedButton(
                                onClick = {
                                    signOut(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("profile_logout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign Out", style = MaterialTheme.typography.titleSmall)
                            }
                        } else {
                            Button(
                                onClick = onOpenAuth,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("profile_sign_in_button")
                            ) {
                                Text("Sign In", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
    }

}

/**
 * Profile avatar: the user's photo when one is set, otherwise an
 * initial-letter avatar tinted by their chosen accent. Shared with the
 * Edit Profile screen's preview.
 */
@Composable
fun ProfileAvatar(
    name: String,
    photoUrl: String?,
    accent: androidx.compose.ui.graphics.Color,
    size: Int,
    photoData: ByteArray? = null
) {
    if (photoData != null && photoData.isNotEmpty()) {
        AnifamAsyncImage(
            data = photoData,
            contentDescription = "User avatar",
            modifier = Modifier
                .size(size.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    } else if (!photoUrl.isNullOrBlank()) {
        AnifamAsyncImage(
            url = photoUrl,
            contentDescription = "User avatar",
            modifier = Modifier
                .size(size.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    } else {
        Surface(
            shape = CircleShape,
            color = accent.copy(alpha = 0.18f),
            modifier = Modifier.size(size.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = name.trim().firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleLarge,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    count: Int,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = AnifamCyan, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
