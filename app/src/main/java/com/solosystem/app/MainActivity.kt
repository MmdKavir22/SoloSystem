package com.solosystem.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

class Quest(val key: String, val title: String, val unit: String, val target: Float, val step: Float)

class MainActivity : Activity() {

    private val bg = Color.parseColor("#050A18")
    private val cardBg = Color.parseColor("#0B1630")
    private val border = Color.parseColor("#2E7BFF")
    private val textColor = Color.parseColor("#CFE6FF")
    private val accent = Color.parseColor("#4FC3F7")
    private val warn = Color.parseColor("#FF5252")
    private val good = Color.parseColor("#69F0AE")

    private lateinit var prefs: SharedPreferences
    private val ui = Handler(Looper.getMainLooper())
    private var updateButton: Button? = null
    private var pendingApk: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("solo", Context.MODE_PRIVATE)
        checkNewDay()
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) {
            checkNewDay()
            render()
        }
    }

    // ---------- Game state ----------

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private fun level() = prefs.getInt("level", 1)
    private fun xp() = prefs.getInt("xp", 0)
    private fun xpNeeded(l: Int = level()) = 100 * l
    private fun points() = prefs.getInt("points", 0)
    private fun streak() = prefs.getInt("streak", 0)
    private fun done() = prefs.getBoolean("done", false)

    private fun rank(): String {
        val l = level()
        return when {
            l < 5 -> "E"
            l < 10 -> "D"
            l < 20 -> "C"
            l < 30 -> "B"
            l < 45 -> "A"
            else -> "S"
        }
    }

    private fun quests(): List<Quest> {
        val l = level()
        val reps = minOf(100, 10 + l * 3).toFloat()
        val km = minOf(10f, Math.round((1f + l * 0.3f) * 2) / 2f)
        return listOf(
            Quest("pushup", "شنا", "بار", reps, 5f),
            Quest("situp", "دراز و نشست", "بار", reps, 5f),
            Quest("squat", "اسکات", "بار", reps, 5f),
            Quest("run", "دویدن", "کیلومتر", km, 0.5f)
        )
    }

    private fun checkNewDay() {
        val t = today()
        val last = prefs.getString("date", "") ?: ""
        if (last == t) return
        val e = prefs.edit()
        var penalty = false
        if (last.isNotEmpty() && !done()) {
            penalty = true
            e.putInt("xp", maxOf(0, xp() - 30))
            e.putInt("streak", 0)
        }
        for (k in listOf("pushup", "situp", "squat", "run")) e.putFloat("p_$k", 0f)
        e.putBoolean("done", false)
        e.putBoolean("penalty", penalty)
        e.putString("date", t)
        e.apply()
    }

    private fun addProgress(q: Quest, amount: Float) {
        if (done()) return
        val cur = prefs.getFloat("p_${q.key}", 0f)
        prefs.edit().putFloat("p_${q.key}", minOf(q.target, cur + amount)).apply()
        checkCompletion()
        render()
    }

    private fun checkCompletion() {
        if (done()) return
        val all = quests().all { prefs.getFloat("p_${it.key}", 0f) >= it.target }
        if (!all) return
        val reward = 50 + level() * 10
        val e = prefs.edit()
        e.putBoolean("done", true)
        e.putInt("streak", streak() + 1)
        e.putInt("total", prefs.getInt("total", 0) + 1)
        var x = xp() + reward
        var l = level()
        var p = points()
        var leveled = false
        while (x >= xpNeeded(l)) {
            x -= xpNeeded(l)
            l++
            p += 3
            leveled = true
        }
        e.putInt("xp", x).putInt("level", l).putInt("points", p).apply()
        Toast.makeText(
            this,
            if (leveled) "سطحت بالا رفت! الان سطح $l هستی" else "مأموریت روزانه کامل شد! +$reward XP",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun addStat(key: String) {
        if (points() <= 0) return
        prefs.edit().putInt(key, prefs.getInt(key, 10) + 1).putInt("points", points() - 1).apply()
        render()
    }

    // ---------- UI ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tv(text: String, size: Float, color: Int = textColor, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(null, Typeface.BOLD)
        return t
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(14), dp(14), dp(14), dp(14))
        val gd = GradientDrawable()
        gd.setColor(cardBg)
        gd.cornerRadius = dp(10).toFloat()
        gd.setStroke(dp(1), border)
        c.background = gd
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, 0, 0, dp(12))
        c.layoutParams = lp
        return c
    }

    private fun bar(fraction: Float, color: Int): LinearLayout {
        val f = fraction.coerceIn(0f, 1f)
        val row = LinearLayout(this)
        row.layoutDirection = View.LAYOUT_DIRECTION_LTR
        row.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)).apply { setMargins(0, dp(6), 0, dp(6)) }
        val track = GradientDrawable().apply { setColor(Color.parseColor("#13213F")); cornerRadius = dp(4).toFloat() }
        row.background = track
        val fill = View(this)
        fill.setBackgroundColor(color)
        row.addView(fill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, f))
        row.addView(View(this), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f - f))
        return row
    }

    private fun smallButton(text: String, color: Int, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = text
        b.setTextColor(Color.WHITE)
        b.isAllCaps = false
        val gd = GradientDrawable()
        gd.setColor(color)
        gd.cornerRadius = dp(8).toFloat()
        b.background = gd
        b.setOnClickListener { onClick() }
        return b
    }

    private fun fmt(v: Float): String = if (v % 1f == 0f) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

    private fun render() {
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bg)
        scroll.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(32), dp(16), dp(24))
        scroll.addView(root)

        // Header
        val header = tv("[ سیستم ]", 22f, accent, true)
        header.gravity = Gravity.CENTER
        root.addView(header)
        val sub = tv("شما به عنوان بازیکن انتخاب شدید", 13f)
        sub.gravity = Gravity.CENTER
        sub.setPadding(0, dp(4), 0, dp(16))
        root.addView(sub)

        // Player card
        val p = card()
        p.addView(tv("سطح ${level()}   |   رتبه ${rank()}", 20f, Color.WHITE, true))
        p.addView(tv("XP: ${xp()} / ${xpNeeded()}", 13f))
        p.addView(bar(xp().toFloat() / xpNeeded(), accent))
        p.addView(tv("روزهای پشت سر هم: ${streak()}   |   مأموریت‌های کامل: ${prefs.getInt("total", 0)}", 13f))
        root.addView(p)

        // Penalty banner
        if (prefs.getBoolean("penalty", false)) {
            val w = card()
            w.addView(tv("[ هشدار ] دیروز مأموریت رو کامل نکردی. پنالتی: ۳۰- XP و ریست روزهای پشت سر هم.", 13f, warn, true))
            root.addView(w)
        }

        // Quest card
        val qc = card()
        qc.addView(tv("[ مأموریت روزانه ]", 17f, accent, true))
        qc.addView(tv(if (done()) "مأموریت امروز کامل شده. فردا برگرد." else "برای رشد باید کامل بشه. پنالتی داره اگه شکست بخوری!", 12f, if (done()) good else textColor))
        for (q in quests()) {
            val cur = prefs.getFloat("p_${q.key}", 0f)
            val row = LinearLayout(this)
            row.orientation = LinearLayout.VERTICAL
            row.setPadding(0, dp(12), 0, 0)
            row.addView(tv("${q.title}: ${fmt(cur)} / ${fmt(q.target)} ${q.unit}", 15f, if (cur >= q.target) good else Color.WHITE, true))
            row.addView(bar(cur / q.target, if (cur >= q.target) good else border))
            if (!done() && cur < q.target) {
                val btns = LinearLayout(this)
                btns.orientation = LinearLayout.HORIZONTAL
                val lp = LinearLayout.LayoutParams(0, dp(44), 1f).apply { setMargins(dp(3), 0, dp(3), 0) }
                btns.addView(smallButton("+${fmt(q.step)}", border) { addProgress(q, q.step) }, lp)
                btns.addView(smallButton("تکمیل", Color.parseColor("#1B8A5A")) { addProgress(q, q.target) }, lp)
                row.addView(btns)
            }
            qc.addView(row)
        }
        root.addView(qc)

        // Stats card
        val sc = card()
        sc.addView(tv("[ وضعیت ]", 17f, accent, true))
        sc.addView(tv("امتیاز قابل خرج: ${points()}", 13f, if (points() > 0) good else textColor))
        val stats = listOf("str" to "قدرت (STR)", "agi" to "چابکی (AGI)", "vit" to "جان (VIT)", "end" to "استقامت (END)")
        for ((k, name) in stats) {
            val r = LinearLayout(this)
            r.orientation = LinearLayout.HORIZONTAL
            r.gravity = Gravity.CENTER_VERTICAL
            r.setPadding(0, dp(6), 0, 0)
            val label = tv("$name: ${prefs.getInt(k, 10)}", 15f, Color.WHITE)
            r.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (points() > 0) {
                r.addView(smallButton("+", border) { addStat(k) }, LinearLayout.LayoutParams(dp(56), dp(40)))
            }
            sc.addView(r)
        }
        root.addView(sc)

        // Update card
        val uc = card()
        uc.addView(tv("نسخه برنامه: ${BuildConfig.VERSION_NAME}", 13f))
        val ub = smallButton("بررسی و نصب بروزرسانی", Color.parseColor("#6A3DE8")) { checkUpdate() }
        updateButton = ub
        uc.addView(ub, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(8) })
        root.addView(uc)

        setContentView(scroll)
    }

    // ---------- Updater ----------

    private fun setUpdateText(t: String) = ui.post { updateButton?.text = t }

    private fun versionParts(v: String): List<Int> =
        v.trim().removePrefix("v").split(".", "-").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }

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

    private fun checkUpdate() {
        if (BuildConfig.REPO == "USERNAME/REPO") {
            Toast.makeText(this, "آدرس ریپو تنظیم نشده (فقط با بیلد گیتهاب کار می‌کنه)", Toast.LENGTH_LONG).show()
            return
        }
        setUpdateText("در حال بررسی...")
        thread {
            try {
                val conn = URL("https://api.github.com/repos/${BuildConfig.REPO}/releases/latest").openConnection() as HttpURLConnection
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "SoloSystem-App")
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                if (conn.responseCode != 200) throw Exception("خطای سرور: ${conn.responseCode}")
                val json = JSONObject(conn.inputStream.bufferedReader().readText())
                val tag = json.getString("tag_name")
                val assets = json.getJSONArray("assets")
                var apkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.getString("name").endsWith(".apk")) {
                        apkUrl = a.getString("browser_download_url")
                        break
                    }
                }
                if (!isNewer(tag, BuildConfig.VERSION_NAME)) {
                    setUpdateText("بررسی و نصب بروزرسانی")
                    ui.post { Toast.makeText(this, "نسخه‌ات به‌روزه", Toast.LENGTH_SHORT).show() }
                    return@thread
                }
                if (apkUrl == null) throw Exception("فایل APK توی ریلیز پیدا نشد")
                val url = apkUrl
                ui.post {
                    setUpdateText("بررسی و نصب بروزرسانی")
                    AlertDialog.Builder(this)
                        .setTitle("نسخه جدید: $tag")
                        .setMessage("می‌خوای دانلود و نصب بشه؟")
                        .setPositiveButton("بروزرسانی") { _, _ -> downloadApk(url) }
                        .setNegativeButton("بعداً", null)
                        .show()
                }
            } catch (e: Exception) {
                setUpdateText("بررسی و نصب بروزرسانی")
                ui.post { Toast.makeText(this, "خطا: ${e.message}", Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun downloadApk(url: String) {
        thread {
            try {
                val dir = File(cacheDir, "updates")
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
                                val pct = (read * 100 / total).toInt()
                                if (pct != lastPct) {
                                    lastPct = pct
                                    setUpdateText("در حال دانلود: $pct%")
                                }
                            }
                        }
                    }
                }
                setUpdateText("بررسی و نصب بروزرسانی")
                pendingApk = file
                ui.post { installApk(file) }
            } catch (e: Exception) {
                setUpdateText("بررسی و نصب بروزرسانی")
                ui.post { Toast.makeText(this, "دانلود ناموفق: ${e.message}", Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun installApk(file: File) {
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            Toast.makeText(this, "اجازه نصب از این برنامه رو فعال کن، بعد دوباره دکمه بروزرسانی رو بزن", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
        intent.setDataAndType(uri, "application/vnd.android.package-archive")
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }
}
