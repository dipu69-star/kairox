package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.XAvatarCircle
import com.example.ui.components.decodeProfileImage
import com.example.ui.components.encodeGalleryImage
import com.example.ui.theme.KairoxAccent
import com.example.ui.theme.PROFILE_ACCENTS
import com.example.ui.viewmodel.ProfileSettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Profile (1.9.0, AnimeX theme): a sky-gradient header band with the
 * avatar overlapping it, display name, email/handle line and bio, a
 * stats row (library / favourites / watched counts from
 * [com.example.ui.viewmodel.ProfileSettingsData]), then the AnimeX
 * menu list — Edit Profile, My List, Downloads, Notifications, Watch
 * Together, Community Chat, Rewards & Shop, Support, Settings and
 * About — and the sign-in prompt / sign-out actions.
 *
 * Behaviour carried over unchanged from the pre-theme screen: tapping
 * the header avatar (signed-in) opens the system photo picker; the
 * picked image is compressed and stored on the user's own profile doc
 * (photoData) via the view model, an options dialog on the avatar also
 * offers removing the photo, and guests tapping the avatar get a
 * sign-in prompt instead of silence. Editing name / bio / photo URL /
 * profile accent now lives entirely on the Edit Profile screen (the
 * menu's first row), and the appearance / playback quick-settings that
 * used to be inlined here live on the full Settings page — both reach
 * the same view-model methods as before.
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileSettingsViewModel,
    onSignOutClick: () -> Unit,
    onSignInClick: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenShop: () -> Unit = {},
    onOpenChat: () -> Unit = {},
    onOpenRooms: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenMyList: () -> Unit = {},
    onOpenEditProfile: () -> Unit = {},
    onAnimeClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val data = (uiState as? UiState.Success)?.data
    val profile = data?.profile
    val signedIn = profile != null
    val accent = PROFILE_ACCENTS.firstOrNull { it.key == profile?.accentKey }
        ?: PROFILE_ACCENTS.first()

    // Header avatar gallery pick: the system photo picker needs no
    // storage permission. Encoding runs off the main thread and the
    // typed result goes to the view model — a failed encode is reported
    // with its specific reason, never silently swallowed.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photoBusy by remember { mutableStateOf(false) }
    val handlePickedPhoto: (Uri) -> Unit = { uri ->
        if (!photoBusy) {
            photoBusy = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    encodeGalleryImage(context, uri, 512, 512, 150_000)
                }
                photoBusy = false
                viewModel.savePickedProfilePhoto(result)
            }
        }
    }
    val headerPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? -> if (uri != null) handlePickedPhoto(uri) }
    // Fallback for phones where the visual media picker cannot open at
    // all: a plain system file picker restricted to images.
    val headerPhotoFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? -> if (uri != null) handlePickedPhoto(uri) }
    val launchHeaderPhotoPicker: () -> Unit = {
        try {
            headerPhotoPicker.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        } catch (e: ActivityNotFoundException) {
            headerPhotoFallback.launch("image/*")
        }
    }

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            item {
                ProfileHeader(
                    profile = profile,
                    signedIn = signedIn,
                    accentSolid = accent.solid,
                    photoBusy = photoBusy,
                    onAvatarClick = launchHeaderPhotoPicker,
                    onRemovePhoto = { viewModel.removeProfilePhoto() },
                    onSignInClick = onSignInClick
                )
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatItem(
                            value = (data?.watchlistCount ?: 0).toString(),
                            label = "In Library"
                        )
                        ProfileStatItem(
                            value = (data?.favoritesCount ?: 0).toString(),
                            label = "Favorites"
                        )
                        ProfileStatItem(
                            value = (data?.watchedCount ?: 0).toString(),
                            label = "Watched"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    if (signedIn) {
                        ProfileMenuRow(
                            icon = Icons.Filled.Edit,
                            label = "Edit Profile",
                            subtitle = "Name, bio, photo and profile accent",
                            onClick = onOpenEditProfile
                        )
                    }
                    ProfileMenuRow(
                        icon = Icons.Filled.List,
                        label = "My List",
                        subtitle = "Watchlist, favourites and history shelves",
                        onClick = onOpenMyList
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.Download,
                        label = "Downloads",
                        subtitle = "Episodes saved on this device",
                        onClick = onOpenDownloads
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.Notifications,
                        label = "Notifications",
                        subtitle = "Announcements and activity",
                        onClick = onOpenNotifications
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.Groups,
                        label = "Watch Together",
                        subtitle = "Rooms — watch in sync with friends",
                        onClick = onOpenRooms
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.Forum,
                        label = "Community Chat",
                        subtitle = "Live chat with the KaiRox community",
                        onClick = onOpenChat
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.Star,
                        label = "Rewards & Shop",
                        subtitle = "Points, levels and profile items",
                        onClick = onOpenShop
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.SupportAgent,
                        label = "Support",
                        subtitle = "Chat with Kai or open a ticket",
                        onClick = onOpenSupport
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.Settings,
                        label = "Settings",
                        subtitle = "Appearance, playback, account and more",
                        onClick = onOpenSettings
                    )
                    ProfileMenuRow(
                        icon = Icons.Filled.Info,
                        label = "About KaiRox",
                        subtitle = "Version info and credits",
                        onClick = onOpenAbout
                    )
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (signedIn) {
                        OutlinedButton(
                            onClick = onSignOutClick,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    } else {
                        Button(
                            onClick = onSignInClick,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Sign In")
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun ProfileStatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileHeader(
    profile: UserProfile?,
    signedIn: Boolean,
    accentSolid: Color,
    photoBusy: Boolean,
    onAvatarClick: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSignInClick: () -> Unit
) {
    val avatarBytes = decodeProfileImage(profile?.photoData)
    val avatarUrl = profile?.photoUrl?.takeIf { it.isNotBlank() }
    val hasPhoto = avatarBytes != null || avatarUrl != null
    val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
        ?: if (signedIn) "KaiRox User" else "Guest"
    var showPhotoOptions by remember { mutableStateOf(false) }
    var showGuestPhotoPrompt by remember { mutableStateOf(false) }
    // One behaviour for the avatar tap AND the explicit photo action
    // below: guests are always told to sign in (never a silent no-op).
    val onPhotoAction: () -> Unit = {
        when {
            !signedIn -> showGuestPhotoPrompt = true
            hasPhoto -> showPhotoOptions = true
            else -> onAvatarClick()
        }
    }
    Column {
        // AnimeX header band: sky gradient strip, avatar overlapping it.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0C4A6E), MaterialTheme.colorScheme.primary)
                    )
                )
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Box(modifier = Modifier.padding(top = (-28).dp)) {
                Box(modifier = Modifier.size(76.dp)) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(accentSolid)
                            .border(3.dp, MaterialTheme.colorScheme.background, CircleShape)
                            .then(
                                if (!photoBusy) {
                                    Modifier.clickable { onPhotoAction() }
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            avatarBytes != null -> AnifamAsyncImage(
                                data = avatarBytes,
                                contentDescription = "Profile photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            avatarUrl != null -> AnifamAsyncImage(
                                url = avatarUrl,
                                contentDescription = "Profile photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            else -> XAvatarCircle(name = displayName, size = 76)
                        }
                    }
                    if (signedIn) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(KairoxAccent)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Change profile photo",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val sub = profile?.email?.takeIf { it.isNotBlank() }
                ?: if (signedIn) "Signed in" else "Browsing as guest"
            Text(
                text = sub,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (signedIn) {
                // Explicit, easy-to-find photo action — the avatar tap
                // works too, but this labels it in words.
                Text(
                    text = if (hasPhoto) "Change profile photo" else "Add a profile photo",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = KairoxAccent,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable(enabled = !photoBusy) { onPhotoAction() }
                )
            }
            if (!profile?.bio.isNullOrBlank()) {
                Text(
                    text = profile?.bio.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else if (!signedIn) {
                Text(
                    text = "You are browsing as a guest. Sign in to build your library, " +
                        "post in the community and sync your progress across devices.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showPhotoOptions) {
        AlertDialog(
            onDismissRequest = { showPhotoOptions = false },
            title = { Text("Profile photo") },
            text = { Text("Choose a new photo from your gallery, or remove the current one.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPhotoOptions = false
                        onAvatarClick()
                    }
                ) { Text("Choose new photo") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showPhotoOptions = false
                            onRemovePhoto()
                        }
                    ) { Text("Remove photo") }
                    TextButton(onClick = { showPhotoOptions = false }) { Text("Cancel") }
                }
            }
        )
    }

    if (showGuestPhotoPrompt) {
        AlertDialog(
            onDismissRequest = { showGuestPhotoPrompt = false },
            title = { Text("Profile photo") },
            text = { Text("Sign in to add your own profile photo.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showGuestPhotoPrompt = false
                        onSignInClick()
                    }
                ) { Text("Sign in") }
            },
            dismissButton = {
                TextButton(onClick = { showGuestPhotoPrompt = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Shared round avatar (photo bytes, photo URL, or accent initial
 * fallback). Kept from the previous profile implementation —
 * EditProfileScreen's live preview uses it too.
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
            contentScale = androidx.compose.ui.layout.ContentScale.Crop
        )
    } else if (!photoUrl.isNullOrBlank()) {
        AnifamAsyncImage(
            url = photoUrl,
            contentDescription = "User avatar",
            modifier = Modifier
                .size(size.dp)
                .clip(CircleShape),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop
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
