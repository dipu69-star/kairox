package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppUpdateInfo
import com.example.ui.viewmodel.AppUpdateViewModel

/**
 * Shows the "Update available" dialog whenever AppUpdateViewModel reports a
 * newer build in appSettings/mobile. Renders nothing when there is no update,
 * so browsing (guest or signed-in) is never blocked by the check itself.
 * Forced updates cannot be dismissed and have no Later button.
 */
@Composable
fun AppUpdateGate(
    viewModel: AppUpdateViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val current = state) {
        is AppUpdateViewModel.UpdateState.Available -> {
            UpdateDialog(
                info = current.info,
                downloading = false,
                progressPercent = 0,
                onUpdate = viewModel::startUpdate,
                onLater = viewModel::dismiss
            )
        }

        is AppUpdateViewModel.UpdateState.Downloading -> {
            UpdateDialog(
                info = current.info,
                downloading = true,
                progressPercent = current.progressPercent,
                onUpdate = viewModel::startUpdate,
                onLater = viewModel::dismiss
            )
        }

        AppUpdateViewModel.UpdateState.Idle -> Unit
    }
}

@Composable
private fun UpdateDialog(
    info: AppUpdateInfo,
    downloading: Boolean,
    progressPercent: Int,
    onUpdate: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!info.forceUpdate && !downloading) onLater()
        },
        title = { Text("Update available") },
        text = {
            Column {
                Text(
                    text = "KaiRox ${info.latestVersionName} is ready to install.",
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
                if (downloading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Downloading… $progressPercent%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdate,
                enabled = !downloading
            ) {
                Text(if (downloading) "Downloading…" else "Update")
            }
        },
        dismissButton = {
            if (!info.forceUpdate && !downloading) {
                TextButton(onClick = onLater) { Text("Later") }
            }
        }
    )
}
