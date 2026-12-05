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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.GalleryEncodeResult
import com.example.ui.components.KaiRoxStatItem
import com.example.ui.components.decodeProfileImage
import com.example.ui.components.encodeGalleryImage
import com.example.ui.theme.ACCENT_PRESETS
import com.example.ui.theme.KairoxAccent
import com.example.ui.theme.PROFILE_ACCENTS
import com.example.ui.theme.accentColorFromArgb
import com.example.ui.viewmodel.ProfileSettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Profile (1.7.0 rebuild, spec §7 + §11; 1.7.3: banner removed, gallery
 * photo from the header): a clean header — avatar, display name and
 * email, no cover/banner artwork — stats, an edit-profile dialog (name,
 * bio, avatar by URL or gallery pick, profile accent), the settings
 * dashboard essentials that this view model owns (theme, app accent,
 * playback defaults) and quick links to Downloads, Notifications, the
 * full Settings page and About. The full settings page itself is
 * unchanged and still reachable from here. Tapping the header avatar
 * (signed-in) opens the system photo picker; the picked image is
 * compressed and stored on the user's own profile doc (photoData), and
 * an options dialog on the avatar also offers removing the photo.
 * Stored bannerUrl/bannerData values are left untouched by this screen
 * — they are simply no longer displayed or edited anywhere.
 *
 * 1.7.4 fix: picking a photo on-device failed with "Could not use that
 * photo" because the codec only had BitmapFactory decoding — the pick
 * now decodes via ImageDecoder with a sampled BitmapFactory fallback
 * (see ProfileImages), failures are typed (unreadable vs too large vs
 * save failure, each with its own message), a GetContent picker
 * fallback covers phones where the visual picker cannot open, guests
 * tapping the avatar get a sign-in prompt instead of silence, and a
 * labelled "Add/Change profile photo" action sits under the name.
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileSettingsViewModel,
    onSignOutClick: () -> Unit,
    onSignInClick: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenAbout: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val saving by viewModel.savingProfile.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showEdit by remember { mutableStateOf(false) }

    val data = (uiState as? UiState.Success)?.data
    val profile = data?.profile
    val signedIn = profile != null
    val prefs = data?.preferences
    val accent = PROFILE_ACCENTS.firstOrNull { it.key == profile?.accentKey }
        ?: PROFILE_ACCENTS.first()

    // Header avatar gallery pick (1.7.3): the system photo picker needs
    // no storage permission. Encoding runs off the main thread and the
    // typed result goes to the view model — a failed encode is reported
    // with its specific reason, never silently swallowed (1.7.4).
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
    // all (1.7.4): a plain system file picker restricted to images.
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                ProfileHeader(
                    profile = profile,
                    signedIn = signedIn,
                    accentSolid = accent.solid,
                    photoBusy = photoBusy,
                    onAvatarClick = launchHeaderPhotoPicker,
                    onRemovePhoto = { viewModel.removeProfilePhoto() },
                    onEditClick = { showEdit = true },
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
                        KaiRoxStatItem(
                            value = (data?.watchlistCount ?: 0).toString(),
                            label = "In Library"
                        )
                        KaiRoxStatItem(
                            value = (data?.favoritesCount ?: 0).toString(),
                            label = "Favorites"
                        )
                        KaiRoxStatItem(
                            value = (data?.watchedCount ?: 0).toString(),
                            label = "Watched"
                        )
                    }
                }
            }

            if (prefs != null) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SettingsSectionTitle("Appearance")
                        Text(
                            text = "Theme",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.updateThemeMode(mode) },
                                    label = {
                                        Text(
                                            when (mode) {
                                                ThemeMode.SYSTEM -> "System"
                                                ThemeMode.LIGHT -> "Light"
                                                ThemeMode.DARK -> "Dark"
                                            }
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = KairoxAccent,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Accent colour",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val currentAccent = accentColorFromArgb(prefs.accentColorArgb)
                            ACCENT_PRESETS.forEach { preset ->
                                val selected = currentAccent == preset.color
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(preset.color)
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.onBackground,
                                                    CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable {
                                            viewModel.updateAccentColor(
                                                preset.color.toArgb().toLong()
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Text(
                                            text = "✓",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SettingsSectionTitle("Playback")
                        Text(
                            text = "Preferred quality",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Auto", "1080p", "720p", "480p", "360p").forEach { quality ->
                                FilterChip(
                                    selected = prefs.preferredQuality == quality,
                                    onClick = { viewModel.updatePreferredQuality(quality) },
                                    label = { Text(quality) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = KairoxAccent,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Preferred subtitles",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("off" to "Off", "en" to "English").forEach { (value, label) ->
                                FilterChip(
                                    selected = prefs.preferredSubtitleLang == value,
                                    onClick = { viewModel.updatePreferredSubtitleLang(value) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = KairoxAccent,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-play next episode",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Start the next episode automatically",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.autoPlayNext,
                                onCheckedChange = { viewModel.updateAutoPlayNext(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = KairoxAccent
                                )
                            )
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SettingsSectionTitle("Shortcuts")
                    ProfileLinkRow(
                        icon = Icons.Filled.Download,
                        label = "Downloads",
                        subtitle = "Episodes saved on this device",
                        onClick = onOpenDownloads
                    )
                    ProfileLinkRow(
                        icon = Icons.Filled.Notifications,
                        label = "Notifications",
                        subtitle = "Announcements and activity",
                        onClick = onOpenNotifications
                    )
                    ProfileLinkRow(
                        icon = Icons.Filled.Settings,
                        label = "All settings",
                        subtitle = "Account, privacy, accessibility and more",
                        onClick = onOpenSettings
                    )
                    ProfileLinkRow(
                        icon = Icons.Filled.Info,
                        label = "About KaiRox",
                        subtitle = "Version info and credits",
                        onClick = onOpenAbout
                    )
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    if (signedIn) {
                        OutlinedButton(
                            onClick = onSignOutClick,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign out")
                        }
                    } else {
                        Button(
                            onClick = onSignInClick,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KairoxAccent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Sign in")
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

    if (showEdit && profile != null) {
        EditProfileDialog(
            profile = profile,
            saving = saving,
            onDismiss = { showEdit = false },
            onSave = { name, bio, photoUrl, bannerUrl, accentKey, photoData, bannerData ->
                viewModel.saveProfileDetails(
                    displayName = name,
                    bio = bio,
                    photoUrl = photoUrl,
                    bannerUrl = bannerUrl,
                    accentKey = accentKey,
                    photoData = photoData,
                    bannerData = bannerData
                ) { ok -> if (ok) showEdit = false }
            }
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
    onEditClick: () -> Unit,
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
    // below: guests are always told to sign in (never a silent no-op —
    // the pre-1.7.4 guest avatar simply did nothing when tapped).
    val onPhotoAction: () -> Unit = {
        when {
            !signedIn -> showGuestPhotoPrompt = true
            hasPhoto -> showPhotoOptions = true
            else -> onAvatarClick()
        }
    }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(76.dp)) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(accentSolid)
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
                            modifier = Modifier.fillMaxSize()
                        )

                        avatarUrl != null -> AnifamAsyncImage(
                            url = avatarUrl,
                            contentDescription = "Profile photo",
                            modifier = Modifier.fillMaxSize()
                        )

                        else -> {
                            Text(
                                text = displayName.trim().firstOrNull()?.uppercase() ?: "K",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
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
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = profile?.email?.takeIf { it.isNotBlank() }
                    ?: if (signedIn) "Signed in" else "Browsing as guest"
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (signedIn) {
                    // Explicit, easy-to-find photo action (1.7.4) — the
                    // avatar tap works too, but this labels it in words.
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
            }
            if (signedIn) {
                OutlinedButton(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit")
                }
            }
        }
        if (!profile?.bio.isNullOrBlank()) {
            Text(
                text = profile?.bio.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        } else if (!signedIn) {
            Text(
                text = "Sign in to build your library, post in the community and sync " +
                    "your progress across devices.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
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
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
private fun ProfileLinkRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KairoxAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        bio: String,
        photoUrl: String,
        bannerUrl: String,
        accentKey: String,
        photoData: String,
        bannerData: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(profile.id) { mutableStateOf(profile.displayName) }
    var bio by remember(profile.id) { mutableStateOf(profile.bio) }
    var photoUrl by remember(profile.id) { mutableStateOf(profile.photoUrl) }
    var bannerUrl by remember(profile.id) { mutableStateOf(profile.bannerUrl) }
    var accentKey by remember(profile.id) {
        mutableStateOf(profile.accentKey.ifBlank { PROFILE_ACCENTS.first().key })
    }
    // bannerUrl/bannerData are still seeded from the profile and passed
    // through on save so this dialog never wipes them, but since 1.7.3
    // the banner is not displayed or edited anywhere in the app.
    var photoData by remember(profile.id) { mutableStateOf(profile.photoData) }
    var bannerData by remember(profile.id) { mutableStateOf(profile.bannerData) }
    var encoding by remember { mutableStateOf(false) }
    var pickError by remember { mutableStateOf<String?>(null) }

    val handleDialogPick: (Uri) -> Unit = { uri ->
        encoding = true
        pickError = null
        scope.launch {
            when (val result = withContext(Dispatchers.IO) {
                encodeGalleryImage(context, uri, 512, 512, 150_000)
            }) {
                is GalleryEncodeResult.Success -> photoData = result.encoded
                is GalleryEncodeResult.Failure -> pickError = result.message
            }
            encoding = false
        }
    }
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? -> if (uri != null) handleDialogPick(uri) }
    // Same GetContent fallback as the header picker (1.7.4).
    val avatarPickerFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? -> if (uri != null) handleDialogPick(uri) }
    val launchAvatarPicker: () -> Unit = {
        try {
            avatarPicker.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        } catch (e: ActivityNotFoundException) {
            avatarPickerFallback.launch("image/*")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit profile") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
                item {
                    OutlinedTextField(
                        value = photoUrl,
                        onValueChange = { photoUrl = it },
                        label = { Text("Avatar image URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedButton(
                        onClick = launchAvatarPicker,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (photoData.isNotBlank()) "Avatar picked ✓" else "Pick avatar from gallery")
                    }
                    pickError?.let { errorText ->
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (photoData.isNotBlank() || photoUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                photoData = ""
                                photoUrl = ""
                                pickError = null
                            }
                        ) {
                            Text("Remove photo (use initial avatar)")
                        }
                    }
                }
                item {
                    Text(
                        text = "Profile accent",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PROFILE_ACCENTS.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(preset.solid)
                                    .then(
                                        if (accentKey == preset.key) {
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.onBackground,
                                                CircleShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { accentKey = preset.key }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, bio, photoUrl, bannerUrl, accentKey, photoData, bannerData)
                },
                enabled = !saving && !encoding && name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KairoxAccent,
                    contentColor = Color.White
                )
            ) {
                Text(if (saving) "Saving…" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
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
