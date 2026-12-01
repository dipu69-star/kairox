package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.decodeProfileImage
import com.example.ui.components.encodeGalleryImage
import com.example.ui.theme.AnifamCyan
import com.example.ui.theme.PROFILE_ACCENTS
import com.example.ui.theme.profileAccent
import com.example.ui.viewmodel.ProfileSettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Edit Profile (1.4.2; gallery picking added 1.4.4): display name, bio,
 * photo/banner by gallery pick or URL, and the preset accent that drives
 * the banner gradient + avatar tint. There is no Firebase Storage in
 * this project, so a gallery photo is compressed to a small JPEG and
 * stored Base64-encoded on the profile doc itself (photoData /
 * bannerData); the URL fields remain as an alternative. Display priority
 * is gallery data > URL > initial/accent fallback. Guests get the
 * sign-in prompt instead.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    viewModel: ProfileSettingsViewModel,
    isSignedIn: Boolean = true,
    onOpenAuth: () -> Unit = {},
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val saving by viewModel.savingProfile.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var displayName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var bannerUrl by remember { mutableStateOf("") }
    var photoData by remember { mutableStateOf("") }
    var bannerData by remember { mutableStateOf("") }
    var accentKey by remember { mutableStateOf("cyan") }
    var seeded by remember { mutableStateOf(false) }
    var processingImage by remember { mutableStateOf(false) }

    val profile = (state as? UiState.Success)?.data?.profile

    // Seed the form once, from the loaded profile doc.
    LaunchedEffect(profile?.userId) {
        if (!seeded && profile != null) {
            displayName = profile.displayName
            bio = profile.bio
            photoUrl = profile.photoUrl
            bannerUrl = profile.bannerUrl
            photoData = profile.photoData
            bannerData = profile.bannerData
            accentKey = profile.accentKey.ifBlank { "cyan" }
            seeded = true
        }
    }

    // Gallery picking (1.4.4): the Android Photo Picker needs no storage
    // permission. A pick is decoded/cropped/compressed off the main
    // thread; a cancelled pick is a no-op and a failed one just toasts.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && !processingImage) {
            processingImage = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeGalleryImage(
                        context = context,
                        uri = uri,
                        targetWidth = 256,
                        targetHeight = 256,
                        maxChars = 120_000
                    )
                }
                processingImage = false
                if (encoded != null) {
                    photoData = encoded
                    photoUrl = ""
                    snackbarHostState.showSnackbar("Photo added — tap Save profile")
                } else {
                    snackbarHostState.showSnackbar("Could not use that photo")
                }
            }
        }
    }

    val bannerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && !processingImage) {
            processingImage = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeGalleryImage(
                        context = context,
                        uri = uri,
                        targetWidth = 1024,
                        targetHeight = 576,
                        maxChars = 300_000
                    )
                }
                processingImage = false
                if (encoded != null) {
                    bannerData = encoded
                    bannerUrl = ""
                    snackbarHostState.showSnackbar("Banner added — tap Save profile")
                } else {
                    snackbarHostState.showSnackbar("Could not use that image")
                }
            }
        }
    }

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            !isSignedIn -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Sign in to edit your profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Your name, bio, photo and banner live on your account.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onOpenAuth,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AnifamCyan,
                            contentColor = Color(0xFF04131B)
                        )
                    ) {
                        Text("Sign In")
                    }
                }
            }

            state is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    AnifamErrorState(
                        message = (state as UiState.Error).message,
                        onRetry = viewModel::retry
                    )
                }
            }

            !seeded -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AnifamCyan)
                }
            }

            else -> {
                val accent = profileAccent(accentKey)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Live preview of the header as it will look.
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            if (bannerData.isNotBlank()) {
                                AnifamAsyncImage(
                                    data = decodeProfileImage(bannerData),
                                    contentDescription = "Banner preview",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else if (bannerUrl.isNotBlank()) {
                                AnifamAsyncImage(
                                    url = bannerUrl,
                                    contentDescription = "Banner preview",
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
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProfileAvatar(
                                name = displayName.ifBlank { "Anime Fan" },
                                photoUrl = photoUrl.ifBlank { null },
                                accent = accent.solid,
                                size = 52,
                                photoData = decodeProfileImage(photoData)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = displayName.ifBlank { "Anime Fan" },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (bio.isNotBlank()) {
                                    Text(
                                        text = bio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }

                    Column {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { if (it.length <= 80) displayName = it },
                            label = { Text("Display name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${displayName.length}/80",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        )
                    }

                    Column {
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { if (it.length <= 300) bio = it },
                            label = { Text("Bio") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${bio.length}/300",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Profile photo",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            enabled = !processingImage,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("edit_profile_photo_gallery_button")
                        ) {
                            if (processingImage) {
                                CircularProgressIndicator(
                                    color = AnifamCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Processing…")
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Choose photo from gallery")
                            }
                        }
                        if (photoData.isNotBlank()) {
                            Text(
                                text = "Gallery photo selected — it is stored compressed on your profile.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = photoUrl,
                            onValueChange = { photoUrl = it; if (it.isNotBlank()) photoData = "" },
                            label = { Text("…or photo URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (photoUrl.isNotBlank() || photoData.isNotBlank()) {
                            TextButton(
                                onClick = { photoUrl = ""; photoData = "" },
                                modifier = Modifier.testTag("edit_profile_photo_remove_button")
                            ) {
                                Text("Remove photo (use initial avatar)")
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Banner (optional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = {
                                bannerPicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            enabled = !processingImage,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("edit_profile_banner_gallery_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose banner from gallery")
                        }
                        if (bannerData.isNotBlank()) {
                            Text(
                                text = "Gallery banner selected — it is stored compressed on your profile.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = bannerUrl,
                            onValueChange = { bannerUrl = it; if (it.isNotBlank()) bannerData = "" },
                            label = { Text("…or banner URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (bannerUrl.isNotBlank() || bannerData.isNotBlank()) {
                            TextButton(
                                onClick = { bannerUrl = ""; bannerData = "" },
                                modifier = Modifier.testTag("edit_profile_banner_remove_button")
                            ) {
                                Text("Remove banner")
                            }
                        }
                        Text(
                            text = "Leave the banner blank to use your accent gradient below.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Accent & banner gradient",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(PROFILE_ACCENTS, key = { it.key }) { preset ->
                                val selected = accentKey == preset.key
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable { accentKey = preset.key }
                                        .testTag("accent_preset_${preset.key}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(preset.gradient))
                                            .then(
                                                if (selected) {
                                                    Modifier.border(
                                                        2.dp,
                                                        MaterialTheme.colorScheme.onSurface,
                                                        CircleShape
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.saveProfileDetails(
                                displayName = displayName,
                                bio = bio,
                                photoUrl = photoUrl,
                                bannerUrl = bannerUrl,
                                accentKey = accentKey,
                                photoData = photoData,
                                bannerData = bannerData
                            ) { success ->
                                if (success) onBack()
                            }
                        },
                        enabled = !saving && !processingImage && displayName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AnifamCyan,
                            contentColor = Color(0xFF04131B)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("edit_profile_save_button")
                    ) {
                        Text(if (saving) "Saving…" else "Save profile")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}
