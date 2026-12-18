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

    private val bg = Color.parseColor("#050B19")
    private val cardBg = Color.parseColor("#101D35")
    private val border = Color.parseColor("#24496D")
    private val textColor = Color.parseColor("#A9BCD3")
    private val accent = Color.parseColor("#32C8F2")
    private val warn = Color.parseColor("#FF657A")
    private val good = Color.parseColor("#42E6A4")
    private val muted = Color.parseColor("#71849F")
    private var selectedTab = "overview"

    private lateinit var prefs: SharedPreferences
    private val ui = Handler(Looper.getMainLooper())
    private var updateButton: Button? = null
    private var pendingApk: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = Color.parseColor("#080D1D")
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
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
        gd.cornerRadius = dp(18).toFloat()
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

    private fun sectionTitle(title: String, subtitle: String = "") : LinearLayout {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(2), dp(12), dp(2), dp(10)) }
        box.addView(tv(title.uppercase(Locale.getDefault()), 12f, accent, true))
        if (subtitle.isNotEmpty()) box.addView(tv(subtitle, 12f, muted))
        return box
    }

    private fun metricCard(label: String, value: String, symbol: String, color: Int): LinearLayout {
        val c = card()
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(14), dp(13), dp(14), dp(13))
        c.addView(tv(symbol, 20f, color, true))
        c.addView(tv(label.uppercase(Locale.getDefault()), 10f, muted, true).apply { setPadding(0, dp(7), 0, dp(3)) })
        c.addView(tv(value, 22f, Color.WHITE, true))
        return c
    }

    private fun metricRow(root: LinearLayout, left: LinearLayout, right: LinearLayout) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(4), 0, dp(4), dp(2)) }
        row.addView(left, lp)
        row.addView(right, lp)
        root.addView(row)
    }

    private fun tabButton(label: String, key: String) : Button {
        val active = selectedTab == key
        val b = Button(this)
        b.text = label
        b.textSize = 11f
        b.isAllCaps = false
        b.setTextColor(if (active) Color.WHITE else muted)
        b.setPadding(dp(4), 0, dp(4), 0)
        b.background = GradientDrawable().apply {
            setColor(if (active) Color.parseColor("#1556A5") else Color.TRANSPARENT)
            cornerRadius = dp(12).toFloat()
            if (active) setStroke(dp(1), Color.parseColor("#287BD0"))
        }
        b.setOnClickListener { selectedTab = key; render() }
        return b
    }

    private fun render() {
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bg)
        scroll.isFillViewport = true
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(28), dp(16), dp(28))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(root)

        // System identity / player header
        val eyebrow = tv("S O L O   S Y S T E M", 11f, accent, true).apply { gravity = Gravity.CENTER }
        root.addView(eyebrow)
        root.addView(tv("پنل وضعیت بازیکن", 23f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(7), 0, dp(3))
        })
        root.addView(tv("هر روز قوی‌تر از دیروز", 12f, muted).apply {
            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(20))
        })

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0C172B")); cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#1B3452"))
            }
        }
        val navLp = LinearLayout.LayoutParams(0, dp(46), 1f).apply { setMargins(dp(3), 0, dp(3), 0) }
        nav.addView(tabButton("نمای کلی", "overview"), navLp)
        nav.addView(tabButton("مأموریت‌ها", "quests"), navLp)
        nav.addView(tabButton("وضعیت", "stats"), navLp)
        root.addView(nav)

        when (selectedTab) {
            "quests" -> {
                root.addView(sectionTitle("DAILY QUESTS", "مأموریت‌های امروزت را تکمیل کن"))
                val qc = card()
                qc.addView(tv(if (done()) "تمام مأموریت‌ها با موفقیت انجام شدند." else "برای دریافت پاداش روزانه، همه مأموریت‌ها را کامل کن.", 13f, if (done()) good else textColor, true))
                qc.addView(tv("پاداش تکمیل کامل: ${50 + level() * 10} XP", 12f, accent).apply { setPadding(0, dp(5), 0, dp(8)) })
                for (q in quests()) {
                    val cur = prefs.getFloat("p_${q.key}", 0f)
                    val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(13), 0, dp(4)) }
                    val titleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                    titleRow.addView(tv(q.title, 15f, Color.WHITE, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    titleRow.addView(tv("${fmt(cur)} / ${fmt(q.target)} ${q.unit}", 12f, if (cur >= q.target) good else accent, true))
                    row.addView(titleRow)
                    row.addView(bar(cur / q.target, if (cur >= q.target) good else accent))
                    if (!done() && cur < q.target) {
                        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                        val actionLp = LinearLayout.LayoutParams(0, dp(43), 1f).apply { setMargins(dp(3), dp(5), dp(3), 0) }
                        actions.addView(smallButton("+ ${fmt(q.step)}", Color.parseColor("#1556A5")) { addProgress(q, q.step) }, actionLp)
                        actions.addView(smallButton("تکمیل مأموریت", Color.parseColor("#147B61")) { addProgress(q, q.target) }, actionLp)
                        row.addView(actions)
                    } else if (cur >= q.target) row.addView(tv("✓ تکمیل شد", 11f, good, true))
                    qc.addView(row)
                }
                root.addView(qc)
                if (prefs.getBoolean("penalty", false)) {
                    val warning = card()
                    warning.addView(tv("هشدار سیستم", 14f, warn, true))
                    warning.addView(tv("دیروز مأموریت کامل نشد؛ ۳۰ XP کسر و Streak صفر شد.", 12f, textColor))
                    root.addView(warning)
                }
            }
            "stats" -> {
                root.addView(sectionTitle("PLAYER ATTRIBUTES", "امتیازها را برای ارتقای توانایی‌ها خرج کن"))
                val pointsCard = card()
                pointsCard.addView(tv("امتیازهای آزاد", 12f, muted, true))
                pointsCard.addView(tv("${points()} PTS", 27f, accent, true))
                root.addView(pointsCard)
                val stats = listOf("str" to "قدرت · STR", "agi" to "چابکی · AGI", "vit" to "جان · VIT", "end" to "استقامت · END")
                for ((k, name) in stats) {
                    val c = card()
                    val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                    line.addView(tv(name, 14f, Color.WHITE, true), LinearLayout.LayoutParams(0, dp(42), 1f))
                    line.addView(tv(prefs.getInt(k, 10).toString(), 20f, accent, true).apply { gravity = Gravity.CENTER })
                    if (points() > 0) line.addView(smallButton("+1", Color.parseColor("#1556A5")) { addStat(k) })
                    c.addView(line); root.addView(c)
                }
                root.addView(sectionTitle("SYSTEM UPDATE", "مدیریت نسخه برنامه"))
                val uc = card()
                uc.addView(tv("نسخه فعلی  ${BuildConfig.VERSION_NAME}", 13f, textColor))
                val ub = smallButton("بررسی بروزرسانی", Color.parseColor("#5639B8")) { checkUpdate() }
                updateButton = ub
                uc.addView(ub, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(10) })
                root.addView(uc)
            }
            else -> {
                root.addView(sectionTitle("PLAYER OVERVIEW", "خلاصه وضعیت و پیشرفت فعلی"))
                val hero = card()
                hero.setPadding(dp(18), dp(18), dp(18), dp(18))
                hero.addView(tv("PLAYER LEVEL", 10f, accent, true))
                val heroLine = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                heroLine.addView(tv("${level()}", 48f, Color.WHITE, true), LinearLayout.LayoutParams(0, dp(62), 1f))
                val rankBox = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    setPadding(dp(18), dp(8), dp(18), dp(8))
                    background = GradientDrawable().apply { setColor(Color.parseColor("#172A45")); cornerRadius = dp(12).toFloat(); setStroke(dp(1), Color.parseColor("#41678B")) }
                }
                rankBox.addView(tv("RANK", 9f, muted, true))
                rankBox.addView(tv("${rank()}-RANK", 17f, Color.WHITE, true))
                heroLine.addView(rankBox); hero.addView(heroLine)
                hero.addView(tv("تجربه: ${xp()} / ${xpNeeded()} XP", 12f, textColor))
                hero.addView(bar(xp().toFloat() / xpNeeded(), accent))
                hero.addView(tv("${points()} امتیاز آزاد برای ارتقای ویژگی‌ها", 11f, muted))
                root.addView(hero)

                root.addView(sectionTitle("SYSTEM METRICS", "آمار کلی بازیکن"))
                metricRow(root, metricCard("Current XP", xp().toString(), "✦", Color.parseColor("#5C9DFF")), metricCard("Daily Streak", streak().toString(), "🔥", Color.parseColor("#FFAD55")))
                metricRow(root, metricCard("Completed", prefs.getInt("total", 0).toString(), "✓", good), metricCard("Free Points", points().toString(), "◆", accent))

                root.addView(sectionTitle("TODAY'S QUESTS", "پیشرفت مأموریت‌های امروز"))
                val qc = card()
                val completedCount = quests().count { prefs.getFloat("p_${it.key}", 0f) >= it.target }
                qc.addView(tv("$completedCount از ${quests().size} مأموریت تکمیل شده", 13f, Color.WHITE, true))
                qc.addView(bar(completedCount.toFloat() / quests().size, good))
                for (q in quests()) {
                    val cur = prefs.getFloat("p_${q.key}", 0f)
                    val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(3)) }
                    line.addView(tv(q.title, 13f, textColor), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    line.addView(tv("${fmt(cur)} / ${fmt(q.target)}", 12f, if (cur >= q.target) good else muted, true))
                    qc.addView(line)
                }
                root.addView(qc)
                if (prefs.getBoolean("penalty", false)) {
                    val warning = card(); warning.addView(tv("⚠ هشدار سیستم", 13f, warn, true)); warning.addView(tv("دیروز مأموریت کامل نشد؛ ۳۰ XP کسر شد.", 12f, textColor)); root.addView(warning)
                }
                val go = smallButton("رفتن به مأموریت‌های روزانه  ←", Color.parseColor("#1556A5")) { selectedTab = "quests"; render() }
                root.addView(go, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(4) })
            }
        }

        root.addView(tv("SOLO SYSTEM  •  KEEP MOVING FORWARD", 9f, muted, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(24), 0, dp(8))
        })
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
                    if (a.getString("name").endsWith(".apk") && !a.getString("name").contains("debug")) {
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
