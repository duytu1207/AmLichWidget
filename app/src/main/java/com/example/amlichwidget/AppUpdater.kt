package com.example.amlichwidget

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val versionCode: Int,
    val notes: String,
    val apkDownloadUrl: String
)

object AppUpdater {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun checkForUpdate(
        context: Context,
        onResult: (hasUpdate: Boolean, release: ReleaseInfo?, message: String) -> Unit
    ) {
        val repo = BuildConfig.GITHUB_REPO
        val currentCode = BuildConfig.VERSION_CODE
        val currentName = BuildConfig.VERSION_NAME

        executor.execute {
            try {
                val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
                val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 10000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "AmLichWidget-Android")
                }

                val code = conn.responseCode
                if (code == 404) {
                    mainHandler.post {
                        onResult(false, null, "Đang dùng bản mới nhất (v$currentName)")
                    }
                    return@execute
                }
                if (code !in 200..299) {
                    mainHandler.post {
                        onResult(false, null, "Không thể kết nối máy chủ cập nhật (HTTP $code)")
                    }
                    return@execute
                }

                val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val root = JSONObject(jsonText)
                val tagName = root.optString("tag_name", "")
                val releaseTitle = root.optString("name", tagName)
                val body = root.optString("body", "").trim()
                val assets = root.optJSONArray("assets")

                var apkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            break
                        }
                    }
                }

                if (apkUrl.isEmpty()) {
                    mainHandler.post {
                        onResult(false, null, "Đang dùng bản mới nhất (v$currentName)")
                    }
                    return@execute
                }

                val remoteVersionName = tagName.removePrefix("v").removePrefix("V").trim()
                val remoteCode = parseBuildCode(releaseTitle, tagName, remoteVersionName)

                val isNewer = if (remoteCode > 0) {
                    remoteCode > currentCode
                } else {
                    compareSemVer(remoteVersionName, currentName) > 0
                }

                val info = ReleaseInfo(
                    tagName = tagName,
                    versionName = remoteVersionName.ifEmpty { tagName },
                    versionCode = remoteCode,
                    notes = body,
                    apkDownloadUrl = apkUrl
                )

                mainHandler.post {
                    if (isNewer) {
                        onResult(true, info, "Có bản cập nhật mới: v${info.versionName}")
                    } else {
                        onResult(false, info, "Bạn đang dùng bản mới nhất (v$currentName)")
                    }
                }
            } catch (e: Exception) {
                mainHandler.post {
                    onResult(false, null, "Lỗi kiểm tra cập nhật: kiểm tra kết nối mạng")
                }
            }
        }
    }

    fun downloadAndInstall(
        context: Context,
        release: ReleaseInfo,
        onProgress: (percent: Int) -> Unit,
        onError: (message: String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            onError("Hãy bật quyền 'Cho phép cài đặt ứng dụng không xác định' cho Âm Lịch Widget rồi bấm cập nhật lại.")
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return
        }

        executor.execute {
            try {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                updatesDir.listFiles()?.forEach { it.delete() }
                val outFile = File(updatesDir, "AmLichWidget-update.apk")

                var urlStr = release.apkDownloadUrl
                var conn: HttpURLConnection
                var redirects = 0
                while (true) {
                    conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 15000
                        readTimeout = 30000
                        setRequestProperty("User-Agent", "AmLichWidget-Android")
                    }
                    val status = conn.responseCode
                    if (status in 301..308) {
                        val nextUrl = conn.getHeaderField("Location")
                        conn.disconnect()
                        if (nextUrl.isNullOrEmpty() || redirects++ > 5) {
                            throw IllegalStateException("Chuyển hướng tải xuống không hợp lệ")
                        }
                        urlStr = nextUrl
                    } else {
                        break
                    }
                }

                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Không tải được gói cập nhật (HTTP ${conn.responseCode})")
                }

                val totalBytes = conn.contentLengthLong
                var downloadedBytes = 0L
                var lastPercent = -1

                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0) {
                                val pct = ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastPercent) {
                                    lastPercent = pct
                                    mainHandler.post { onProgress(pct) }
                                }
                            }
                        }
                        output.flush()
                    }
                }
                conn.disconnect()

                mainHandler.post {
                    onProgress(100)
                    launchPackageInstaller(context, outFile)
                }
            } catch (e: Exception) {
                mainHandler.post {
                    onError("Tải bản cập nhật thất bại: ${e.message ?: "Lỗi mạng"}")
                }
            }
        }
    }

    private fun launchPackageInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
    }

    private fun parseBuildCode(title: String, tag: String, semVer: String): Int {
        val regex = Regex("(?:build|b|code)\\s*[:#-]?\\s*(\\d+)", RegexOption.IGNORE_CASE)
        regex.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }
        regex.find(tag)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it }

        val parts = semVer.split(".")
        val major = parts.getOrNull(0)?.filter { it.isDigit() }?.toIntOrNull() ?: 0
        return if (parts.size == 1 && major > 0) major else 0
    }

    private fun compareSemVer(v1: String, v2: String): Int {
        val p1 = v1.split(".").map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        val p2 = v2.split(".").map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        val maxLen = maxOf(p1.size, p2.size)
        for (i in 0 until maxLen) {
            val a = p1.getOrElse(i) { 0 }
            val b = p2.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }
}
