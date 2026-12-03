package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppUpdateInfo
import com.example.data.update.UpdateDownloadStatus
import com.example.data.update.UpdatePhase
import com.example.ui.viewmodel.AppUpdateViewModel

/**
 * The in-app update prompt, driven by appSettings/mobile via
 * [AppUpdateViewModel]. Shows the "New version available" dialog as soon
 * as the main shell opens with a newer build published; downloads run
 * inside the app (segmented + resumable, foreground-service backed) with
 * live progress, speed and Pause / Resume / Cancel. Renders nothing when
 * the installed build is current. Forced updates cannot be dismissed and
 * have no Later button.
 */
@Composable
fun AppUpdateGate(
    viewModel: AppUpdateViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val progressHidden by viewModel.progressDialogHidden.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Returning from the install-permission settings screen (or from the
    // "download complete" notification) resumes whatever was pending.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onHostResumed()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Notification permission, requested the way DownloadButton does it:
    // denial is fine — the download proceeds, just without notifications.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.startUpdate() }

    fun onUpdateClicked() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.startUpdate()
        }
    }

    when (val current = state) {
        is AppUpdateViewModel.UpdateState.Available -> {
            AvailableDialog(
                info = current.info,
                partialDownloadedBytes = current.partialDownloadedBytes,
                partialTotalBytes = current.partialTotalBytes,
                onUpdate = ::onUpdateClicked,
                onLater = viewModel::dismiss
            )
        }

        is AppUpdateViewModel.UpdateState.Active -> {
            if (!progressHidden) {
                ProgressDialog(
                    info = current.info,
                    status = current.status,
                    onPause = viewModel::pauseDownload,
                    onResume = viewModel::resumeDownload,
                    onCancel = viewModel::cancelDownload,
                    onHide = viewModel::hideProgress
                )
            }
        }

        is AppUpdateViewModel.UpdateState.ReadyToInstall -> {
            // Fire the installer once automatically; the dialog remains as
            // the manual path if the user backs out of the installer.
            LaunchedEffect(current.info.latestVersionCode) {
                viewModel.installNow(automatic = true)
            }
            ReadyToInstallDialog(
                info = current.info,
                onInstall = { viewModel.installNow(automatic = false) },
                onLater = viewModel::dismiss
            )
        }

        is AppUpdateViewModel.UpdateState.Failed -> {
            FailedDialog(
                info = current.info,
                message = current.message,
                onRetry = viewModel::retryDownload,
                onBrowser = viewModel::fallbackToBrowser,
                onLater = viewModel::dismiss
            )
        }

        AppUpdateViewModel.UpdateState.Idle -> Unit
    }
}

@Composable
private fun AvailableDialog(
    info: AppUpdateInfo,
    partialDownloadedBytes: Long,
    partialTotalBytes: Long,
    onUpdate: () -> Unit,
    onLater: () -> Unit
) {
    val hasPartial = partialDownloadedBytes > 0L && partialTotalBytes > 0L
    AlertDialog(
        onDismissRequest = { if (!info.forceUpdate) onLater() },
        title = { Text("New version available") },
        text = {
            Column {
                Text(
                    text = "KaiRox ${info.latestVersionName} is ready to download.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (info.updateNotes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = info.updateNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasPartial) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val percent = (partialDownloadedBytes * 100L / partialTotalBytes).toInt()
                    Text(
                        text = "A previous download stopped at $percent% " +
                            "(${formatBytes(partialDownloadedBytes)} of ${formatBytes(partialTotalBytes)}). " +
                            "Resuming picks up where it left off.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onUpdate) {
                Text(if (hasPartial) "Resume download" else "Update Now")
            }
        },
        dismissButton = {
            if (!info.forceUpdate) {
                TextButton(onClick = onLater) { Text("Later") }
            }
        }
    )
}

@Composable
private fun ProgressDialog(
    info: AppUpdateInfo,
    status: UpdateDownloadStatus,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onHide: () -> Unit
) {
    val paused = status.phase == UpdatePhase.PAUSED
    val probing = status.phase == UpdatePhase.PROBING
    val percent = if (status.totalBytes > 0L) {
        ((status.downloadedBytes * 100L) / status.totalBytes).toInt().coerceIn(0, 100)
    } else {
        0
    }
    AlertDialog(
        onDismissRequest = onHide,
        title = { Text("Updating KaiRox") },
        text = {
            Column {
                Text(
                    text = "Downloading KaiRox ${info.latestVersionName} — the segmented " +
                        "downloader keeps it fast even on slow connections.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (probing || status.totalBytes <= 0L) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(
                        progress = { percent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when {
                        probing -> "Preparing download…"
                        paused -> "Paused • $percent% • ${formatBytes(status.downloadedBytes)} of ${formatBytes(status.totalBytes)}"
                        else -> "$percent% • ${formatBytes(status.downloadedBytes)} of " +
                            "${formatBytes(status.totalBytes)} • ${formatBytes(status.speedBytesPerSec)}/s"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            if (paused) {
                Button(onClick = onResume) { Text("Resume") }
            } else {
                Button(onClick = onPause, enabled = !probing) { Text("Pause") }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onCancel) { Text("Cancel") }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onHide) { Text("Hide") }
            }
        }
    )
}

@Composable
private fun ReadyToInstallDialog(
    info: AppUpdateInfo,
    onInstall: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!info.forceUpdate) onLater() },
        title = { Text("Update downloaded") },
        text = {
            Text(
                text = "KaiRox ${info.latestVersionName} has been downloaded and verified. " +
                    "Install it now?",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(onClick = onInstall) { Text("Install") }
        },
        dismissButton = {
            if (!info.forceUpdate) {
                TextButton(onClick = onLater) { Text("Later") }
            }
        }
    )
}

@Composable
private fun FailedDialog(
    info: AppUpdateInfo,
    message: String,
    onRetry: () -> Unit,
    onBrowser: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!info.forceUpdate) onLater() },
        title = { Text("Update download failed") },
        text = {
            Column {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "You can retry the in-app download, or open the download page in your browser instead.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onRetry) { Text("Retry") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onBrowser) { Text("Use browser") }
                if (!info.forceUpdate) {
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(onClick = onLater) { Text("Later") }
                }
            }
        }
    )
}

/** "30.8 MB" / "850 KB" style formatting for progress readouts. */
private fun formatBytes(bytes: Long): String {
    if (bytes < 0L) return "?"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return if (unit == 0) {
        "$bytes B"
    } else {
        String.format("%.1f %s", value, units[unit])
    }
}
