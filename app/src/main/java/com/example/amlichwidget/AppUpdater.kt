package com.example.amlichwidget

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object AppUpdater {

    private const val GITHUB_LATEST_API =
        "https://api.github.com/repos/duytu1207/AmLichWidget/releases/latest"

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    data class ReleaseInfo(
        val versionName: String,
        val notes: String,
        val apkUrl: String
    )

    fun checkForUpdates(activity: Activity, silent: Boolean = false) {
        executor.execute {
            try {
                val url = URL(GITHUB_LATEST_API)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 10000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "AmLichWidget-Android")
                }

                if (conn.responseCode != 200) {
                    if (!silent) {
                        mainHandler.post {
                            if (!activity.isFinishing) {
                                Toast.makeText(
                                    activity,
                                    "Chưa có bản phát hành mới trên GitHub (HTTP ${conn.responseCode})",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                    return@execute
                }

                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseText)

                val tagName = json.optString("tag_name", "").removePrefix("v").removePrefix("V").trim()
                val body = json.optString("body", "Bản cập nhật mới cho Âm Lịch Widget.")
                val assets = json.optJSONArray("assets")

                var apkDownloadUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkDownloadUrl = asset.optString("browser_download_url", "")
                            break
                        }
                    }
                }

                if (tagName.isEmpty() || apkDownloadUrl.isEmpty()) {
                    if (!silent) {
                        mainHandler.post {
                            if (!activity.isFinishing) {
                                Toast.makeText(
                                    activity,
                                    "Bạn đang dùng phiên bản mới nhất (v${BuildConfig.VERSION_NAME})",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                    return@execute
                }

                if (isNewerVersion(tagName, BuildConfig.VERSION_NAME)) {
                    val release = ReleaseInfo(tagName, body, apkDownloadUrl)
                    mainHandler.post {
                        if (!activity.isFinishing) {
                            showUpdateDialog(activity, release)
                        }
                    }
                } else if (!silent) {
                    mainHandler.post {
                        if (!activity.isFinishing) {
                            Toast.makeText(
                                activity,
                                "Bạn đang dùng phiên bản mới nhất (v${BuildConfig.VERSION_NAME})",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } catch (e: Exception) {
                if (!silent) {
                    mainHandler.post {
                        if (!activity.isFinishing) {
                            Toast.makeText(
                                activity,
                                "Không thể kiểm tra cập nhật: ${e.localizedMessage ?: "Lỗi mạng"}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }
    }

    private fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = remote.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val currentParts = current.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun showUpdateDialog(activity: Activity, release: ReleaseInfo) {
        AlertDialog.Builder(activity)
            .setTitle("Có bản cập nhật mới v${release.versionName}")
            .setMessage(
                "Phiên bản hiện tại: v${BuildConfig.VERSION_NAME}\n" +
                    "Phiên bản mới: v${release.versionName}\n\n" +
                    release.notes
            )
            .setPositiveButton("Tải & Cài đặt ngay") { _, _ ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    !activity.packageManager.canRequestPackageInstalls()
                ) {
                    Toast.makeText(
                        activity,
                        "Vui lòng cấp quyền cài đặt ứng dụng không xác định cho Âm Lịch Widget",
                        Toast.LENGTH_LONG
                    ).show()
                    val settingsIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${activity.packageName}")
                    )
                    activity.startActivity(settingsIntent)
                } else {
                    downloadAndInstallApk(activity, release)
                }
            }
            .setNegativeButton("Để sau", null)
            .show()
    }

    private fun downloadAndInstallApk(activity: Activity, release: ReleaseInfo) {
        val pad = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 20f, activity.resources.displayMetrics
        ).toInt()

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val tvProgress = TextView(activity).apply {
            text = "Đang tải bản cập nhật v${release.versionName}... 0%"
            textSize = 14f
        }
        val progressBar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = false
            max = 100
            progress = 0
        }

        container.addView(tvProgress)
        container.addView(progressBar)

        val progressDialog = AlertDialog.Builder(activity)
            .setTitle("Đang cập nhật ứng dụng")
            .setView(container)
            .setCancelable(false)
            .create()
        progressDialog.show()

        executor.execute {
            try {
                val updatesDir = File(activity.cacheDir, "updates").apply { mkdirs() }
                val apkFile = File(updatesDir, "AmLichWidget-v${release.versionName}.apk")
                if (apkFile.exists()) apkFile.delete()

                val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15000
                    readTimeout = 20000
                    setRequestProperty("User-Agent", "AmLichWidget-Android")
                }

                val totalBytes = conn.contentLength
                conn.inputStream.use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buffer = ByteArray(8192)
                        var downloaded = 0L
                        var bytesRead: Int
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            downloaded += bytesRead
                            if (totalBytes > 0) {
                                val percent = ((downloaded * 100) / totalBytes).toInt()
                                mainHandler.post {
                                    progressBar.progress = percent
                                    tvProgress.text =
                                        "Đang tải bản cập nhật v${release.versionName}... $percent%"
                                }
                            }
                        }
                    }
                }

                mainHandler.post {
                    if (progressDialog.isShowing) progressDialog.dismiss()
                    installApkFile(activity, apkFile)
                }
            } catch (e: Exception) {
                mainHandler.post {
                    if (progressDialog.isShowing) progressDialog.dismiss()
                    Toast.makeText(
                        activity,
                        "Lỗi tải bản cập nhật: ${e.localizedMessage ?: "Thử lại sau"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun installApkFile(activity: Activity, apkFile: File) {
        val apkUri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(installIntent)
    }
}
