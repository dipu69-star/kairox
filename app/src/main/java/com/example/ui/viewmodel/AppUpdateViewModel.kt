package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppUpdateInfo
import com.example.data.remote.CatalogRepository
import com.example.data.update.UpdateDownloadManager
import com.example.data.update.UpdateDownloadService
import com.example.data.update.UpdateDownloadStatus
import com.example.data.update.UpdatePhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * In-app update check + fast download, driven by the Firestore doc
 * appSettings/mobile (guest-readable). The check runs once when the main
 * shell opens; the dialog appears immediately when a newer build exists
 * and stays silent when the installed build is current.
 *
 * Downloads run through [UpdateDownloadManager] / [UpdateDownloadService]
 * (segmented, resumable, foreground-service backed) — never the browser.
 * The browser is only offered as a last-resort fallback when the in-app
 * flow fails irrecoverably.
 */
class AppUpdateViewModel(application: Application) : AndroidViewModel(application) {

    sealed interface UpdateState {
        data object Idle : UpdateState

        /** An update exists and no transfer is running. [partialDownloadedBytes] > 0 means a resumable partial is on disk. */
        data class Available(
            val info: AppUpdateInfo,
            val partialDownloadedBytes: Long = 0L,
            val partialTotalBytes: Long = 0L
        ) : UpdateState

        /** A transfer is probing / downloading / paused in the service. */
        data class Active(val info: AppUpdateInfo, val status: UpdateDownloadStatus) : UpdateState

        /** The APK is fully downloaded and verified; ready to install. */
        data class ReadyToInstall(val info: AppUpdateInfo) : UpdateState

        /** The in-app flow failed; the UI offers Retry and the browser fallback. */
        data class Failed(val info: AppUpdateInfo, val message: String, val resumable: Boolean) : UpdateState
    }

    private enum class PendingAction { NONE, START_DOWNLOAD, INSTALL }

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    /** True when the user hid the progress dialog; the transfer keeps running. */
    private val _progressDialogHidden = MutableStateFlow(false)
    val progressDialogHidden: StateFlow<Boolean> = _progressDialogHidden.asStateFlow()

    private val repository = CatalogRepository(application.applicationContext)

    @Volatile
    private var updateInfo: AppUpdateInfo? = null

    /** "Later" was tapped: hide the prompt for this process session only. */
    @Volatile
    private var dismissedThisSession = false

    @Volatile
    private var pendingAction = PendingAction.NONE

    /**
     * Version code for which the automatic install prompt already fired in
     * this process. Prevents a loop when the user cancels the system
     * installer and returns: the dialog then waits for a manual Install tap.
     */
    @Volatile
    private var installAutoPromptedForVersion = -1L

    init {
        checkForUpdate()
        viewModelScope.launch {
            UpdateDownloadManager.status.collect { syncFromManager() }
        }
    }

    // -------------------------------------------------------------- state sync

    private fun installedVersionCode(): Long {
        val app = getApplication<Application>()
        val info = app.packageManager.getPackageInfo(app.packageName, 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    /**
     * Support-screen hook (1.7.5): re-runs the update check on demand.
     * If a newer build exists, this VM's state flips to Available and
     * the shell-level [com.example.ui.components.AppUpdateGate] (which
     * observes the same activity-scoped instance) surfaces the prompt.
     */
    fun promptUpdateCheck() {
        checkForUpdate()
    }

    private fun checkForUpdate() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val info = repository.getAppUpdateInfo().getOrNull() ?: return@launch
            if (info.latestVersionCode <= installedVersionCode()) {
                // Already current (possibly just updated): drop any stale
                // downloaded-update bookkeeping.
                if (UpdateDownloadManager.completedVersionCode(app) != null) {
                    UpdateDownloadManager.clearCompleted(app)
                }
                return@launch
            }
            updateInfo = info
            syncFromManager()
        }
    }

    /** Recomputes [_state] from the manager's status + what the check found. */
    private fun syncFromManager() {
        val app = getApplication<Application>()
        val status = UpdateDownloadManager.status.value
        val info = updateInfo
            ?: UpdateDownloadManager.activeOrPersistedInfo(app)
            ?: run {
                if (status.phase == UpdatePhase.IDLE) _state.value = UpdateState.Idle
                return
            }
        if (info.latestVersionCode <= installedVersionCode()) return
        updateInfo = info

        _state.value = when (status.phase) {
            UpdatePhase.PROBING, UpdatePhase.DOWNLOADING, UpdatePhase.PAUSED ->
                UpdateState.Active(info, status)

            UpdatePhase.COMPLETED ->
                if (dismissedThisSession) UpdateState.Idle else UpdateState.ReadyToInstall(info)

            UpdatePhase.FAILED -> UpdateState.Failed(
                info = info,
                message = status.errorMessage ?: "The update download failed.",
                resumable = status.resumable
            )

            UpdatePhase.IDLE -> when {
                dismissedThisSession -> UpdateState.Idle

                UpdateDownloadManager.completedVersionCode(app) == info.latestVersionCode ->
                    UpdateState.ReadyToInstall(info)

                else -> availableState(info)
            }
        }
    }

    private fun availableState(info: AppUpdateInfo): UpdateState.Available {
        val app = getApplication<Application>()
        val partial = UpdateDownloadManager.partialProgress(app, info)
        return UpdateState.Available(
            info = info,
            partialDownloadedBytes = partial?.first ?: 0L,
            partialTotalBytes = partial?.second ?: 0L
        )
    }

    // ------------------------------------------------------------ user actions

    /** "Later" — session-only dismissal; forced updates cannot be dismissed. */
    fun dismiss() {
        val info = updateInfo ?: return
        if (info.forceUpdate) return
        when (_state.value) {
            is UpdateState.Available, is UpdateState.Failed -> {
                dismissedThisSession = true
                UpdateDownloadManager.resetToIdle()
                _state.value = UpdateState.Idle
            }

            is UpdateState.ReadyToInstall -> {
                // Keep the downloaded file + marker; the prompt returns on
                // the next launch until the update is actually installed.
                dismissedThisSession = true
                _state.value = UpdateState.Idle
            }

            else -> Unit
        }
    }

    /** Hides the progress dialog; the service keeps the transfer running. */
    fun hideProgress() {
        _progressDialogHidden.value = true
    }

    fun startUpdate() {
        val info = updateInfo ?: return
        if (!canInstallPackages()) {
            pendingAction = PendingAction.START_DOWNLOAD
            routeToInstallPermissionSettings()
            return
        }
        doStartDownload(info)
    }

    fun pauseDownload() {
        UpdateDownloadManager.pause()
    }

    fun resumeDownload() {
        val info = updateInfo ?: return
        _progressDialogHidden.value = false
        UpdateDownloadManager.start(getApplication(), info)
    }

    fun cancelDownload() {
        UpdateDownloadManager.cancel(getApplication())
    }

    fun retryDownload() {
        val info = updateInfo ?: return
        startUpdate()
    }

    /**
     * Called by the gate whenever the host activity resumes: completes a
     * pending permission round-trip and re-syncs dialog visibility (e.g.
     * after the user taps the "download complete" notification).
     */
    fun onHostResumed() {
        _progressDialogHidden.value = false
        if (pendingAction != PendingAction.NONE) {
            val action = pendingAction
            pendingAction = PendingAction.NONE
            if (canInstallPackages()) {
                when (action) {
                    PendingAction.START_DOWNLOAD -> updateInfo?.let { doStartDownload(it) }
                    PendingAction.INSTALL -> doInstall()
                    PendingAction.NONE -> Unit
                }
            } else {
                Toast.makeText(
                    getApplication(),
                    "Install permission is still off — KaiRox cannot install the update yet.",
                    Toast.LENGTH_LONG
                ).show()
                syncFromManager()
            }
            return
        }
        // Keep the foreground shell alive if a transfer is running.
        val phase = UpdateDownloadManager.status.value.phase
        if (phase == UpdatePhase.PROBING || phase == UpdatePhase.DOWNLOADING) {
            UpdateDownloadService.start(getApplication())
        }
        syncFromManager()
    }

    // ---------------------------------------------------------------- download

    private fun doStartDownload(info: AppUpdateInfo) {
        dismissedThisSession = false
        _progressDialogHidden.value = false
        UpdateDownloadManager.start(getApplication(), info)
    }

    // ----------------------------------------------------------------- install

    /**
     * Opens the system installer for the downloaded APK. With
     * [automatic] = true (fired by the UI when the Ready state appears) it
     * runs at most once per download; the manual Install button passes
     * false and always works.
     */
    fun installNow(automatic: Boolean) {
        val info = updateInfo ?: return
        if (automatic) {
            if (installAutoPromptedForVersion == info.latestVersionCode) return
            installAutoPromptedForVersion = info.latestVersionCode
        }
        if (!canInstallPackages()) {
            pendingAction = PendingAction.INSTALL
            routeToInstallPermissionSettings()
            return
        }
        doInstall()
    }

    private fun doInstall() {
        val app = getApplication<Application>()
        val apkFile: File = UpdateDownloadManager.apkFile(app)
        val info = updateInfo
        if (!apkFile.exists()) {
            if (info != null) {
                _state.value = UpdateState.Failed(
                    info = info,
                    message = "The downloaded update file is missing. Please download it again.",
                    resumable = false
                )
            }
            return
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching { app.startActivity(intent) }.isSuccess
        if (launched) {
            // The marker/file are cleaned up by the next launch's check
            // (the installed version will then be current) — keep them for
            // now so a cancelled installer can be re-opened without
            // downloading again.
            dismissedThisSession = true
            _state.value = UpdateState.Idle
        } else if (info != null) {
            fallbackToBrowser(info)
        }
    }

    private fun canInstallPackages(): Boolean {
        val app = getApplication<Application>()
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            app.packageManager.canRequestPackageInstalls()
    }

    private fun routeToInstallPermissionSettings() {
        val app = getApplication<Application>()
        Toast.makeText(
            app,
            "Allow KaiRox to install updates, then you'll return here to continue.",
            Toast.LENGTH_LONG
        ).show()
        val settingsIntent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${app.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(settingsIntent) }
    }

    /** Last-resort fallback: hand the APK URL to the browser (old behaviour). */
    fun fallbackToBrowser() {
        val info = updateInfo ?: return
        fallbackToBrowser(info)
    }

    private fun fallbackToBrowser(info: AppUpdateInfo) {
        val app = getApplication<Application>()
        dismissedThisSession = true
        _state.value = UpdateState.Idle
        Toast.makeText(
            app,
            "Opening the update download page in your browser.",
            Toast.LENGTH_LONG
        ).show()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.updateApkUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(intent) }
    }
}
