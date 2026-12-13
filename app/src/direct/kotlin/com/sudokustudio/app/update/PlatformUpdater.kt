package com.sudokustudio.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.sudokustudio.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object PlatformUpdater {
    val isSupported: Boolean = BuildConfig.IN_APP_UPDATE_ENABLED

    suspend fun checkForUpdate(
        currentVersionCode: Int,
        currentVersionName: String,
        isZh: Boolean
    ): UpdateStatus = withContext(Dispatchers.IO) {
        val manifestUrl = BuildConfig.UPDATE_MANIFEST_URL
        if (manifestUrl.isBlank()) return@withContext UpdateStatus.UpToDate(currentVersionName)

        runCatching {
            val sep = if ('?' in manifestUrl) "&" else "?"
            val conn = (URL("${manifestUrl}${sep}_t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "GridMuse-Android/${currentVersionName}")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code")
                }
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val json = JSONObject(raw)
                val remoteCode = json.optInt("versionCode", 0)
                val remoteName = json.optString("versionName", "")
                val apkUrl = json.optString("apkUrl", "")
                if (remoteCode > currentVersionCode && apkUrl.startsWith("https://")) {
                    UpdateStatus.Available(
                        RemoteReleaseInfo(
                            versionCode = remoteCode,
                            versionName = remoteName.ifBlank { remoteCode.toString() },
                            apkUrl = apkUrl,
                            fallbackUrl = json.optString("fallbackUrl", "").takeIf { it.startsWith("https://") },
                            sha256 = json.optString("sha256", "").trim().lowercase().takeIf { it.isNotEmpty() },
                            notesZh = json.optString("notesZh", ""),
                            notesEn = json.optString("notesEn", "")
                        )
                    )
                } else {
                    UpdateStatus.UpToDate(currentVersionName)
                }
            } finally {
                conn.disconnect()
            }
        }.getOrElse { err ->
            UpdateStatus.Error(
                if (isZh) "检查更新失败：${err.message ?: "网络异常"}"
                else "Update check failed: ${err.message ?: "Network error"}"
            )
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        info: RemoteReleaseInfo,
        isZh: Boolean,
        onProgress: (Float) -> Unit
    ): UpdateStatus = withContext(Dispatchers.IO) {
        val updateDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean previous cached installers to keep app cache lean
        updateDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.endsWith(".apk")) old.delete()
        }
        val targetFile = File(updateDir, "GridMuse-v${info.versionName}.apk")

        val urls = listOfNotNull(info.apkUrl, info.fallbackUrl)
        var lastErr: Throwable? = null
        var downloaded = false

        for (candidateUrl in urls) {
            val res = runCatching {
                downloadToFile(candidateUrl, targetFile, info.sha256, onProgress)
            }
            if (res.isSuccess) {
                downloaded = true
                break
            } else {
                lastErr = res.exceptionOrNull()
                targetFile.delete()
            }
        }

        if (!downloaded) {
            return@withContext UpdateStatus.Error(
                if (isZh) "下载安装包失败：${lastErr?.message ?: "网络异常"}"
                else "Download failed: ${lastErr?.message ?: "Network error"}"
            )
        }

        withContext(Dispatchers.Main) {
            launchInstaller(context, info, targetFile, isZh)
        }
    }

    private fun downloadToFile(
        urlStr: String,
        targetFile: File,
        expectedSha256: String?,
        onProgress: (Float) -> Unit
    ) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 10000
            readTimeout = 30000
            setRequestProperty("User-Agent", "GridMuse-Android-Updater")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            val total = conn.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")
            var written = 0L

            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        digest.update(buf, 0, read)
                        written += read
                        if (total > 0L) {
                            onProgress((written.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }
            if (written <= 0L) error("Empty APK file")
            if (!expectedSha256.isNullOrBlank()) {
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actual.equals(expectedSha256, ignoreCase = true)) {
                    error("SHA-256 mismatch")
                }
            }
            onProgress(1f)
        } finally {
            conn.disconnect()
        }
    }

    fun launchInstaller(
        context: Context,
        info: RemoteReleaseInfo,
        apkFile: File,
        isZh: Boolean
    ): UpdateStatus {
        if (!apkFile.exists()) {
            return UpdateStatus.Error(if (isZh) "安装包文件已失效，请重新下载" else "Installer file missing, please download again")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            return UpdateStatus.NeedsInstallPermission(info, apkFile)
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            UpdateStatus.ReadyToInstall(info, apkFile)
        }.getOrElse { err ->
            UpdateStatus.Error(
                if (isZh) "无法拉起系统安装：${err.message ?: "未知错误"}"
                else "Cannot open installer: ${err.message ?: "Unknown error"}"
            )
        }
    }

    fun openUnknownSourcesSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
