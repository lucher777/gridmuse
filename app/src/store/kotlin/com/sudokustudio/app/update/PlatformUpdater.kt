package com.sudokustudio.app.update

import android.content.Context
import java.io.File

object PlatformUpdater {
    const val isSupported: Boolean = false

    @Suppress("UNUSED_PARAMETER")
    suspend fun checkForUpdate(
        currentVersionCode: Int,
        currentVersionName: String,
        isZh: Boolean
    ): UpdateStatus = UpdateStatus.UpToDate(currentVersionName)

    @Suppress("UNUSED_PARAMETER")
    suspend fun downloadAndInstall(
        context: Context,
        info: RemoteReleaseInfo,
        isZh: Boolean,
        onProgress: (Float) -> Unit
    ): UpdateStatus = UpdateStatus.UpToDate(info.versionName)

    @Suppress("UNUSED_PARAMETER")
    fun launchInstaller(
        context: Context,
        info: RemoteReleaseInfo,
        apkFile: File,
        isZh: Boolean
    ): UpdateStatus = UpdateStatus.UpToDate(info.versionName)

    @Suppress("UNUSED_PARAMETER")
    fun openUnknownSourcesSettings(context: Context) = Unit
}
