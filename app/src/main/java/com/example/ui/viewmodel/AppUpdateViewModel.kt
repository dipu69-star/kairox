package com.example.ui.viewmodel

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppUpdateInfo
import com.example.data.remote.CatalogRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * In-app update check + download, driven by the Firestore doc
 * appSettings/mobile (guest-readable). Runs once when the main shell opens;
 * stays silent when there is no update info or the installed build is current.
 */
class AppUpdateViewModel(application: Application) : AndroidViewModel(application) {

    sealed interface UpdateState {
        data object Idle : UpdateState
        data class Available(val info: AppUpdateInfo) : UpdateState
        data class Downloading(val info: AppUpdateInfo, val progressPercent: Int) : UpdateState
    }

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val repository = CatalogRepository(application.applicationContext)
    private var downloadId: Long = -1L

    init {
        checkForUpdate()
    }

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

    private fun checkForUpdate() {
        viewModelScope.launch {
            val info = repository.getAppUpdateInfo().getOrNull() ?: return@launch
            if (info.latestVersionCode > installedVersionCode()) {
                _state.value = UpdateState.Available(info)
            }
        }
    }

    /** "Later" — never wired for forced updates (the dialog hides the button). */
    fun dismiss() {
        _state.value = UpdateState.Idle
    }

    fun startUpdate() {
        val current = _state.value
        val info = when (current) {
            is UpdateState.Available -> current.info
            is UpdateState.Downloading -> current.info
            else -> return
        }
        val app = getApplication<Application>()

        // Android 8+ requires the per-app "install unknown apps" grant before
        // the installer can run; send the user to that toggle first if needed.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !app.packageManager.canRequestPackageInstalls()
        ) {
            Toast.makeText(
                app,
                "Allow KaiRox to install updates, then tap Update again.",
                Toast.LENGTH_LONG
            ).show()
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${app.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { app.startActivity(settingsIntent) }
            return
        }

        val downloadManager =
            app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val targetDir = app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val targetFile = File(targetDir, UPDATE_FILE_NAME)
        if (targetFile.exists()) targetFile.delete()

        val request = DownloadManager.Request(Uri.parse(info.updateApkUrl))
            .setTitle("KaiRox ${info.latestVersionName}")
            .setDescription("Downloading KaiRox update")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            .setDestinationInExternalFilesDir(
                app,
                Environment.DIRECTORY_DOWNLOADS,
                UPDATE_FILE_NAME
            )

        downloadId = try {
            downloadManager.enqueue(request)
        } catch (e: Exception) {
            fallbackToBrowser(info)
            return
        }
        _state.value = UpdateState.Downloading(info, 0)
        pollDownload(downloadManager, info, targetFile)
    }

    private fun pollDownload(
        downloadManager: DownloadManager,
        info: AppUpdateInfo,
        targetFile: File
    ) {
        viewModelScope.launch {
            while (true) {
                delay(500L)
                val cursor = downloadManager.query(
                    DownloadManager.Query().setFilterById(downloadId)
                )
                val advanced = cursor?.moveToFirst() == true
                if (!advanced) {
                    cursor?.close()
                    fallbackToBrowser(info)
                    return@launch
                }
                val status = cursor.getInt(
                    cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                )
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        cursor.close()
                        _state.value = UpdateState.Idle
                        openInstaller(targetFile)
                        return@launch
                    }

                    DownloadManager.STATUS_FAILED -> {
                        cursor.close()
                        fallbackToBrowser(info)
                        return@launch
                    }

                    else -> {
                        val downloaded = cursor.getLong(
                            cursor.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR
                            )
                        )
                        val total = cursor.getLong(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                        )
                        cursor.close()
                        val percent = if (total > 0L) {
                            ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        _state.value = UpdateState.Downloading(info, percent)
                    }
                }
            }
        }
    }

    private fun openInstaller(apkFile: File) {
        val app = getApplication<Application>()
        if (!apkFile.exists()) {
            val info = (_state.value as? UpdateState.Available)?.info
            if (info != null) fallbackToBrowser(info)
            return
        }
        val uri = FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(intent) }
    }

    /** Download failed: tell the user and hand the URL to the browser. */
    private fun fallbackToBrowser(info: AppUpdateInfo) {
        val app = getApplication<Application>()
        _state.value = UpdateState.Idle
        Toast.makeText(
            app,
            "Update download failed — opening the download page instead.",
            Toast.LENGTH_LONG
        ).show()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.updateApkUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(intent) }
    }

    private companion object {
        const val UPDATE_FILE_NAME = "KaiRox-update.apk"
    }
}
