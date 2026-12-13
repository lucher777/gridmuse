package com.sudokustudio.app.update

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class RemoteReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val fallbackUrl: String?,
    val sha256: String?,
    val notesZh: String,
    val notesEn: String
)

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data class UpToDate(val currentVersion: String) : UpdateStatus
    data class Available(val info: RemoteReleaseInfo) : UpdateStatus
    data class Downloading(val info: RemoteReleaseInfo, val progress: Float) : UpdateStatus
    data class NeedsInstallPermission(val info: RemoteReleaseInfo, val apkFile: File) : UpdateStatus
    data class ReadyToInstall(val info: RemoteReleaseInfo, val apkFile: File) : UpdateStatus
    data class Error(val message: String) : UpdateStatus
}

object AppUpdateState {
    private val _status = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val status: StateFlow<UpdateStatus> = _status.asStateFlow()

    private val _bannerDismissed = MutableStateFlow(false)
    val bannerDismissed: StateFlow<Boolean> = _bannerDismissed.asStateFlow()

    fun update(newStatus: UpdateStatus) {
        if (newStatus is UpdateStatus.Available) {
            _bannerDismissed.value = false
        }
        _status.value = newStatus
    }

    fun dismissBanner() {
        _bannerDismissed.value = true
    }

    suspend fun check(context: Context, currentVersionCode: Int, currentVersionName: String, isZh: Boolean, silent: Boolean) {
        if (!PlatformUpdater.isSupported) return
        if (_status.value is UpdateStatus.Checking || _status.value is UpdateStatus.Downloading) return
        if (!silent) _status.value = UpdateStatus.Checking
        val result = PlatformUpdater.checkForUpdate(currentVersionCode, currentVersionName, isZh)
        if (silent && result is UpdateStatus.Error) return
        if (silent && result is UpdateStatus.UpToDate) return
        update(result)
    }

    suspend fun downloadAndInstall(context: Context, info: RemoteReleaseInfo, isZh: Boolean) {
        if (!PlatformUpdater.isSupported) return
        _status.value = UpdateStatus.Downloading(info, 0f)
        val result = PlatformUpdater.downloadAndInstall(context, info, isZh) { progress ->
            _status.value = UpdateStatus.Downloading(info, progress)
        }
        _status.value = result
    }

    fun retryLaunchInstall(context: Context, info: RemoteReleaseInfo, apkFile: File, isZh: Boolean) {
        if (!PlatformUpdater.isSupported) return
        _status.value = PlatformUpdater.launchInstaller(context, info, apkFile, isZh)
    }
}
