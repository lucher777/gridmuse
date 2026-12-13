package com.sudokustudio.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.sudokustudio.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.Socket
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

object PlatformUpdater {
    private const val TAG = "GridMuseUpdater"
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
            val requestUrl = "${manifestUrl}${sep}_t=${System.currentTimeMillis()}"
            val raw = openWithDohFallback(requestUrl, "GridMuse-Android/$currentVersionName") { conn ->
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP $code")
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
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
        }.getOrElse { err ->
            Log.e(TAG, "checkForUpdate failed", err)
            val detail = "${err.javaClass.simpleName}: ${err.message ?: ""}".trim()
            UpdateStatus.Error(
                if (isZh) "检查更新失败（$detail）"
                else "Update check failed ($detail)"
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
                Log.e(TAG, "Download failed for $candidateUrl", lastErr)
                targetFile.delete()
            }
        }

        if (!downloaded) {
            val detail = "${lastErr?.javaClass?.simpleName}: ${lastErr?.message ?: "Network error"}"
            return@withContext UpdateStatus.Error(
                if (isZh) "下载安装包失败（$detail）"
                else "Download failed ($detail)"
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
        openWithDohFallback(urlStr, "GridMuse-Android-Updater", readTimeoutMs = 30000) { conn ->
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
        }
    }

    internal fun <T> openWithDohFallback(
        urlStr: String,
        userAgent: String,
        readTimeoutMs: Int = 10000,
        method: String = "GET",
        jsonBody: String? = null,
        block: (HttpURLConnection) -> T
    ): T {
        val primaryErr: Throwable = try {
            return openSingleUrl(urlStr, null, userAgent, readTimeoutMs, method, jsonBody, block)
        } catch (e: IOException) {
            Log.w(TAG, "Direct request failed for $urlStr, trying DoH fallback: ${e.message}")
            e
        }

        val parsed = URL(urlStr)
        val resolvedIps = resolveIpv4ViaAliDoh(parsed.host)
        if (resolvedIps.isEmpty()) throw primaryErr

        var lastDohErr: Throwable = primaryErr
        for (ip in resolvedIps) {
            try {
                return openSingleUrl(urlStr, ip, userAgent, readTimeoutMs, method, jsonBody, block)
            } catch (e: IOException) {
                lastDohErr = e
                Log.w(TAG, "DoH IP $ip failed for $urlStr: ${e.message}")
            }
        }
        throw lastDohErr
    }

    private fun <T> openSingleUrl(
        urlStr: String,
        overrideIp: String?,
        userAgent: String,
        readTimeoutMs: Int,
        method: String = "GET",
        jsonBody: String? = null,
        block: (HttpURLConnection) -> T,
        redirectsLeft: Int = 4
    ): T {
        val parsed = URL(urlStr)
        val conn = if (overrideIp != null && parsed.protocol.equals("https", ignoreCase = true)) {
            val portPart = if (parsed.port != -1) ":${parsed.port}" else ""
            val directUrl = URL("${parsed.protocol}://$overrideIp$portPart${parsed.file}")
            (directUrl.openConnection() as HttpsURLConnection).apply {
                sslSocketFactory = SniSslSocketFactory(parsed.host)
                hostnameVerifier = HostnameVerifier { _, session ->
                    HttpsURLConnection.getDefaultHostnameVerifier().verify(parsed.host, session)
                }
                setRequestProperty("Host", parsed.host)
            }
        } else {
            parsed.openConnection() as HttpURLConnection
        }

        conn.apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = 8000
            readTimeout = readTimeoutMs
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", userAgent)
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            }
        }

        return try {
            val code = conn.responseCode
            if (code in 300..399 && redirectsLeft > 0) {
                val loc = conn.getHeaderField("Location")
                if (!loc.isNullOrBlank()) {
                    val nextUrl = URL(parsed, loc).toString()
                    conn.disconnect()
                    return openSingleUrl(nextUrl, null, userAgent, readTimeoutMs, method, jsonBody, block, redirectsLeft - 1)
                }
            }
            block(conn)
        } finally {
            conn.disconnect()
        }
    }

    private fun resolveIpv4ViaAliDoh(host: String): List<String> = runCatching {
        val dohUrl = URL("https://223.5.5.5/resolve?name=$host&type=A")
        val conn = (dohUrl.openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("Accept", "application/dns-json")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching emptyList()
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val answers = JSONObject(body).optJSONArray("Answer") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until answers.length()) {
                    val item = answers.optJSONObject(i) ?: continue
                    if (item.optInt("type") == 1) {
                        val ip = item.optString("data", "").trim()
                        if (ip.isNotEmpty()) add(ip)
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(emptyList())

    private class SniSslSocketFactory(private val sniHost: String) : SSLSocketFactory() {
        private val delegate: SSLSocketFactory = SSLContext.getDefault().socketFactory

        private fun configureSni(socket: Socket): Socket {
            if (socket is SSLSocket) {
                val params = socket.sslParameters
                params.serverNames = listOf(SNIHostName(sniHost))
                socket.sslParameters = params
            }
            return socket
        }

        override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
        override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites
        override fun createSocket(s: Socket, host: String, port: Int, autoClose: Boolean): Socket =
            configureSni(delegate.createSocket(s, host, port, autoClose))
        override fun createSocket(host: String, port: Int): Socket =
            configureSni(delegate.createSocket(host, port))
        override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket =
            configureSni(delegate.createSocket(host, port, localHost, localPort))
        override fun createSocket(host: InetAddress, port: Int): Socket =
            configureSni(delegate.createSocket(host, port))
        override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket =
            configureSni(delegate.createSocket(address, port, localAddress, localPort))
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
