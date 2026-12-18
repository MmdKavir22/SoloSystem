package com.solosystem.app.updater

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import com.solosystem.app.BuildConfig
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Preserves the original GitHub Releases update checker, APK downloader, and FileProvider installer,
 * exposing clean callbacks for themed dialogs, status indicators, and progress bars.
 */
class AppUpdater(
    private val activity: Activity,
    private val onStatusText: (String) -> Unit,
    private val onDownloadProgress: (Int?) -> Unit,
    private val onMessage: (title: String, message: String, isError: Boolean) -> Unit,
    private val onUpdateAvailable: (tag: String, onConfirm: () -> Unit) -> Unit
) {

    private val ui = Handler(Looper.getMainLooper())
    var pendingApk: File? = null
        private set

    private fun versionParts(v: String): List<Int> =
        v.trim().removePrefix("v").split(".", "-").map {
            it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0
        }

    private fun isNewer(remote: String, local: String): Boolean {
        val a = versionParts(remote)
        val b = versionParts(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun checkUpdate() {
        if (BuildConfig.REPO == "USERNAME/REPO") {
            onMessage(
                "بروزرسانی سیستم",
                "آدرس ریپو تنظیم نشده (فقط با بیلد گیتهاب کار می‌کنه)",
                true
            )
            return
        }
        ui.post {
            onStatusText("در حال بررسی...")
            onDownloadProgress(null)
        }
        thread {
            try {
                val conn = URL("https://api.github.com/repos/${BuildConfig.REPO}/releases/latest")
                    .openConnection() as HttpURLConnection
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "SoloSystem-App")
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                if (conn.responseCode != 200) {
                    throw Exception("خطای سرور: ${conn.responseCode}")
                }
                val json = JSONObject(conn.inputStream.bufferedReader().readText())
                val tag = json.getString("tag_name")
                val assets = json.getJSONArray("assets")
                var apkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.getString("name")
                    if (name.endsWith(".apk") && !name.contains("debug")) {
                        apkUrl = a.getString("browser_download_url")
                        break
                    }
                }
                if (!isNewer(tag, BuildConfig.VERSION_NAME)) {
                    ui.post {
                        onStatusText("بررسی و نصب بروزرسانی")
                        onMessage("به‌روز هستی", "نسخه فعلی (${BuildConfig.VERSION_NAME}) آخرین نسخه است.", false)
                    }
                    return@thread
                }
                val resolvedUrl = apkUrl ?: throw Exception("فایل APK توی ریلیز پیدا نشد")
                ui.post {
                    onStatusText("بررسی و نصب بروزرسانی")
                    onUpdateAvailable(tag) { downloadApk(resolvedUrl) }
                }
            } catch (e: Exception) {
                ui.post {
                    onStatusText("بررسی و نصب بروزرسانی")
                    onDownloadProgress(null)
                    onMessage("خطا در بررسی بروزرسانی", e.message ?: "خطای نامشخص", true)
                }
            }
        }
    }

    fun downloadApk(url: String) {
        ui.post {
            onStatusText("در حال دانلود: 0%")
            onDownloadProgress(0)
        }
        thread {
            try {
                val dir = File(activity.cacheDir, "updates")
                dir.mkdirs()
                val file = File(dir, "update.apk")
                if (file.exists()) file.delete()

                val conn = URL(url).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "SoloSystem-App")
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                val total = conn.contentLength.toLong()
                var read = 0L
                var lastPct = -1

                conn.inputStream.use { input ->
                    file.outputStream().use { out ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            read += n
                            if (total > 0) {
                                val pct = (read * 100 / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    ui.post {
                                        onStatusText("در حال دانلود: $pct%")
                                        onDownloadProgress(pct)
                                    }
                                }
                            }
                        }
                    }
                }
                pendingApk = file
                ui.post {
                    onStatusText("بررسی و نصب بروزرسانی")
                    onDownloadProgress(null)
                    installApk(file)
                }
            } catch (e: Exception) {
                ui.post {
                    onStatusText("بررسی و نصب بروزرسانی")
                    onDownloadProgress(null)
                    onMessage("دانلود ناموفق", e.message ?: "خطای نامشخص", true)
                }
            }
        }
    }

    fun installApk(file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
            onMessage(
                "نیاز به دسترسی نصب",
                "اجازه نصب از این برنامه رو فعال کن، بعد دوباره دکمه بروزرسانی رو بزن",
                false
            )
            activity.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${activity.packageName}")
                )
            )
            return
        }
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        activity.startActivity(intent)
    }
}
