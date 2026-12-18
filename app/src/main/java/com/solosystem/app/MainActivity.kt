package com.solosystem.app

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
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.solosystem.app.ui.components.AtmosphericBackgroundView
import com.solosystem.app.ui.components.GlassDrawables
import com.solosystem.app.ui.components.IconKind
import com.solosystem.app.ui.components.ThemePreviewCard
import com.solosystem.app.ui.components.ThemedDialog
import com.solosystem.app.ui.components.VectorIconView
import com.solosystem.app.ui.theme.AppThemeId
import com.solosystem.app.ui.theme.ThemeManager
import com.solosystem.app.ui.theme.ThemeTokens
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

class Quest(val key: String, val title: String, val unit: String, val target: Float, val step: Float)

class MainActivity : android.app.Activity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var themeManager: ThemeManager
    private val ui = Handler(Looper.getMainLooper())

    private var selectedTab = "overview"
    private var updateButton: Button? = null
    private var updateProgressFill: View? = null
    private var updateProgressTrack: View? = null
    private var updateStatusText: TextView? = null
    private var updateDownloadFraction: Float = 0f
    private var updateStatusLabel: String = "بررسی و نصب بروزرسانی"
    private var isDownloadingUpdate: Boolean = false
    private var pendingApk: File? = null

    // Persistent chrome containers for smooth live transitions
    private lateinit var rootFrame: FrameLayout
    private lateinit var bgView: AtmosphericBackgroundView
    private lateinit var scrollView: ScrollView
    private lateinit var contentContainer: LinearLayout
    private lateinit var navWrapper: FrameLayout
    private lateinit var navBar: LinearLayout
    private lateinit var transitionVeil: View

    private var insetTopPx = 0
    private var insetBottomPx = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }

        prefs = getSharedPreferences("solo", Context.MODE_PRIVATE)
        themeManager = ThemeManager(this)

        buildShell()
        applySystemBars()
        checkNewDay()
        renderContent(animate = false)
        renderNavBar()
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) {
            checkNewDay()
            renderContent(animate = false)
            renderNavBar()
        }
    }

    private fun buildShell() {
        val tokens = themeManager.tokens

        rootFrame = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 1. Atmospheric gradient + ambient lighting orbs + subtle Midnight Galaxy stars
        bgView = AtmosphericBackgroundView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            applyTheme(tokens, themeManager.reducedEffects)
        }
        rootFrame.addView(bgView)

        // 2. Scrollable content area
        scrollView = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scrollView.addView(contentContainer)
        rootFrame.addView(scrollView)

        // 3. Floating glass bottom navigation bar
        navWrapper = FrameLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }
        navBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(66)
            ).apply {
                leftMargin = dp(16)
                rightMargin = dp(16)
                bottomMargin = dp(12)
            }
        }
        navWrapper.addView(navBar)
        rootFrame.addView(navWrapper)

        // 4. Lightweight cross-fade overlay for smooth theme transitions
        transitionVeil = View(this).apply {
            alpha = 0f
            visibility = View.GONE
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        rootFrame.addView(transitionVeil)

        ViewCompat.setOnApplyWindowInsetsListener(rootFrame) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            insetTopPx = bars.top
            insetBottomPx = bars.bottom
            applyInsetsPadding()
            insets
        }

        setContentView(rootFrame)
        applyInsetsPadding()
    }

    private fun applyInsetsPadding() {
        val topPad = insetTopPx + dp(18)
        val bottomPad = insetBottomPx + dp(104)
        contentContainer.setPadding(dp(16), topPad, dp(16), bottomPad)

        val navLp = navBar.layoutParams as FrameLayout.LayoutParams
        navLp.bottomMargin = insetBottomPx + dp(12)
        navBar.layoutParams = navLp
    }

    private fun applySystemBars() {
        val tokens = themeManager.tokens
        window.statusBarColor = tokens.statusBarColor
        window.navigationBarColor = tokens.navBarSystemColor
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = tokens.useLightSystemBars
        controller.isAppearanceLightNavigationBars = tokens.useLightSystemBars
    }

    /**
     * Smooth live theme switcher — never restarts Activity or resets app data.
     */
    private fun switchTheme(newTheme: AppThemeId) {
        if (!themeManager.setTheme(newTheme)) return
        val newTokens = themeManager.tokens

        transitionVeil.animate().cancel()
        transitionVeil.setBackgroundColor(newTokens.transitionScrim)
        transitionVeil.alpha = 0f
        transitionVeil.visibility = View.VISIBLE

        transitionVeil.animate()
            .alpha(0.38f)
            .setDuration(110L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                bgView.applyTheme(newTokens, themeManager.reducedEffects)
                applySystemBars()
                renderNavBar()
                renderContent(animate = false)
                transitionVeil.animate()
                    .alpha(0f)
                    .setDuration(220L)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction {
                        transitionVeil.visibility = View.GONE
                    }
                    .start()
            }
            .start()
    }

    private fun toggleReducedEffects(enabled: Boolean) {
        themeManager.setReducedEffects(enabled)
        bgView.applyTheme(themeManager.tokens, enabled)
        renderNavBar()
        renderContent(animate = false)
    }

    private fun switchTab(tabKey: String) {
        if (selectedTab == tabKey) return
        selectedTab = tabKey
        scrollView.smoothScrollTo(0, 0)
        renderNavBar()
        renderContent(animate = true)
    }

    // ---------- Game state (100% preserved) ----------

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
        renderContent(animate = false)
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
        renderContent(animate = false)
    }

    // ---------- Design-system UI helpers ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
    private fun fmt(v: Float): String = if (v % 1f == 0f) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

    private fun tv(
        text: String,
        size: Float,
        color: Int = themeManager.tokens.textSecondary,
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        this.text = text
        this.textSize = size
        this.setTextColor(color)
        if (bold) setTypeface(null, Typeface.BOLD)
    }

    private fun glassCard(
        elevated: Boolean = false,
        subtle: Boolean = false,
        strokeColor: Int = themeManager.tokens.borderGlass,
        paddingH: Int = 16,
        paddingV: Int = 15,
        bottomMargin: Int = 12
    ): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(paddingH), dp(paddingV), dp(paddingH), dp(paddingV))
        background = GlassDrawables.glassCard(
            context = this@MainActivity,
            tokens = themeManager.tokens,
            elevated = elevated,
            subtle = subtle,
            strokeColor = strokeColor,
            reducedEffects = themeManager.reducedEffects
        )
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            this.bottomMargin = dp(bottomMargin)
        }
    }

    private fun progressBar(
        fraction: Float,
        startColor: Int,
        endColor: Int = startColor,
        heightDp: Int = 8,
        marginTopDp: Int = 8,
        marginBottomDp: Int = 6
    ): LinearLayout {
        val tokens = themeManager.tokens
        val f = fraction.coerceIn(0f, 1f)
        val row = LinearLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            background = GlassDrawables.progressTrack(this@MainActivity, tokens)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(heightDp)
            ).apply {
                setMargins(0, dp(marginTopDp), 0, dp(marginBottomDp))
            }
        }
        val fill = View(this).apply {
            background = GlassDrawables.progressFill(
                this@MainActivity,
                startColor,
                endColor,
                tokens.progressRadiusDp
            )
        }
        row.addView(fill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, f))
        row.addView(View(this), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f - f))
        return row
    }

    private fun primaryButton(
        label: String,
        startColor: Int = themeManager.tokens.buttonPrimaryStart,
        endColor: Int = themeManager.tokens.buttonPrimaryEnd,
        heightDp: Int = 46,
        onClick: () -> Unit
    ): Button = Button(this).apply {
        text = label
        textSize = 13f
        isAllCaps = false
        setTypeface(null, Typeface.BOLD)
        setTextColor(themeManager.tokens.textOnAccent)
        background = GlassDrawables.gradientButton(this@MainActivity, themeManager.tokens, startColor, endColor)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(heightDp)
        )
        setOnClickListener { onClick() }
        GlassDrawables.attachPressScale(this)
    }

    private fun secondaryButton(
        label: String,
        heightDp: Int = 44,
        onClick: () -> Unit
    ): Button = Button(this).apply {
        val tokens = themeManager.tokens
        text = label
        textSize = 13f
        isAllCaps = false
        setTypeface(null, Typeface.BOLD)
        setTextColor(tokens.textPrimary)
        background = GlassDrawables.neutralGlassButton(this@MainActivity, tokens)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(heightDp)
        )
        setOnClickListener { onClick() }
        GlassDrawables.attachPressScale(this)
    }

    private fun iconBadge(kind: IconKind, tint: Int, bgSoft: Int, sizeDp: Int = 36): LinearLayout =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER
            background = GlassDrawables.chipDrawable(
                this@MainActivity,
                bgSoft,
                GlassDrawables.adjustAlpha(tint, 0.35f),
                11f
            )
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
            addView(
                VectorIconView(this@MainActivity, kind, tint, 1.9f),
                LinearLayout.LayoutParams(dp((sizeDp * 0.56f).toInt()), dp((sizeDp * 0.56f).toInt()))
            )
        }

    private fun sectionHeader(eyebrow: String, subtitle: String = ""): LinearLayout {
        val tokens = themeManager.tokens
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(14), dp(4), dp(10))
            addView(tv(eyebrow, 10.5f, tokens.accent, true).apply {
                letterSpacing = 0.12f
                gravity = Gravity.START
            })
            if (subtitle.isNotEmpty()) {
                addView(tv(subtitle, 12.5f, tokens.textMuted).apply {
                    setPadding(0, dp(2), 0, 0)
                    gravity = Gravity.START
                })
            }
        }
    }

    private fun metricTile(label: String, value: String, kind: IconKind, color: Int): LinearLayout {
        val tokens = themeManager.tokens
        val c = glassCard(paddingH = 14, paddingV = 14, bottomMargin = 8)
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(iconBadge(kind, color, GlassDrawables.adjustAlpha(color, 0.14f), 32))
        top.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        c.addView(top)
        c.addView(tv(value, 22f, tokens.textPrimary, true).apply {
            setPadding(0, dp(10), 0, dp(1))
            gravity = Gravity.START
        })
        c.addView(tv(label, 10.5f, tokens.textMuted, true).apply {
            letterSpacing = 0.04f
            gravity = Gravity.START
        })
        return c
    }

    private fun metricRow(root: LinearLayout, left: LinearLayout, right: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        row.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(5) })
        row.addView(right, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(5) })
        root.addView(row)
    }

    private fun penaltyBanner(): LinearLayout {
        val tokens = themeManager.tokens
        val c = glassCard(
            subtle = true,
            strokeColor = tokens.warningBorder,
            paddingH = 14,
            paddingV = 13,
            bottomMargin = 12
        )
        c.background = GlassDrawables.glassCard(
            context = this,
            tokens = tokens,
            subtle = true,
            strokeColor = tokens.warningBorder,
            reducedEffects = themeManager.reducedEffects
        )
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(iconBadge(IconKind.WARNING, tokens.warning, tokens.warningSoft, 34))
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }
        textCol.addView(tv("هشدار سیستم", 13.5f, tokens.warning, true).apply { gravity = Gravity.START })
        textCol.addView(
            tv("دیروز مأموریت روزانه کامل نشد؛ ۳۰ XP کسر و Streak صفر شد.", 12f, tokens.textSecondary)
                .apply { gravity = Gravity.START; setPadding(0, dp(2), 0, 0) }
        )
        row.addView(textCol)
        c.addView(row)
        return c
    }

    private fun questIconFor(key: String): IconKind = when (key) {
        "pushup" -> IconKind.PUSHUP
        "situp" -> IconKind.SITUP
        "squat" -> IconKind.SQUAT
        "run" -> IconKind.RUN
        else -> IconKind.QUESTS
    }

    // ---------- Floating Glass Navigation Bar ----------

    private fun renderNavBar() {
        val tokens = themeManager.tokens
        navBar.background = GlassDrawables.navContainer(this, tokens, themeManager.reducedEffects)
        navBar.removeAllViews()

        val items = listOf(
            Triple("overview", "نمای کلی", IconKind.OVERVIEW),
            Triple("quests", "مأموریت‌ها", IconKind.QUESTS),
            Triple("stats", "وضعیت", IconKind.STATS),
            Triple("settings", "تنظیمات", IconKind.SETTINGS)
        )

        for ((key, label, iconKind) in items) {
            val active = selectedTab == key
            val tint = if (active) tokens.accent else tokens.textMuted

            val tab = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(7), dp(4), dp(6))
                background = if (active) GlassDrawables.navActivePill(this@MainActivity, tokens) else null
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                isClickable = true
                isFocusable = true
                setOnClickListener { switchTab(key) }
            }
            GlassDrawables.attachPressScale(tab, 0.94f)

            tab.addView(
                VectorIconView(this, iconKind, tint, if (active) 2.1f else 1.75f),
                LinearLayout.LayoutParams(dp(20), dp(20)).apply { bottomMargin = dp(3) }
            )
            tab.addView(
                tv(label, 10.5f, if (active) tokens.textPrimary else tokens.textMuted, active).apply {
                    gravity = Gravity.CENTER
                    maxLines = 1
                }
            )
            navBar.addView(tab)
        }
    }

    // ---------- Top Chrome Header ----------

    private fun buildTopHeader(): LinearLayout {
        val tokens = themeManager.tokens
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        left.addView(tv("SOLO SYSTEM", 10.5f, tokens.accent, true).apply {
            letterSpacing = 0.18f
            gravity = Gravity.START
        })
        val pageTitle = when (selectedTab) {
            "quests" -> "مأموریت‌های روزانه"
            "stats" -> "ویژگی‌های بازیکن"
            "settings" -> "تنظیمات و تم"
            else -> "پنل وضعیت بازیکن"
        }
        left.addView(tv(pageTitle, 22f, tokens.textPrimary, true).apply {
            gravity = Gravity.START
            setPadding(0, dp(2), 0, 0)
        })
        header.addView(left)

        // Live rank / theme quick pill
        val chip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(11), dp(7), dp(11), dp(7))
            background = GlassDrawables.glassCard(
                context = this@MainActivity,
                tokens = tokens,
                elevated = true,
                radiusDp = 999f,
                strokeColor = tokens.borderGlassStrong,
                reducedEffects = themeManager.reducedEffects
            )
            isClickable = true
            isFocusable = true
            setOnClickListener {
                switchTab(if (selectedTab == "settings") "overview" else "settings")
            }
        }
        GlassDrawables.attachPressScale(chip, 0.94f)
        if (selectedTab == "settings") {
            chip.addView(
                VectorIconView(this, IconKind.SPARKLE, tokens.accent, 1.9f),
                LinearLayout.LayoutParams(dp(14), dp(14)).apply { marginEnd = dp(5) }
            )
            chip.addView(tv(themeManager.currentTheme.displayName, 11f, tokens.textPrimary, true))
        } else {
            chip.addView(tv("${rank()}-RANK", 11f, tokens.accent, true).apply { letterSpacing = 0.06f })
        }
        header.addView(chip)

        return header
    }

    // ---------- Screen Router ----------

    private fun renderContent(animate: Boolean) {
        updateButton = null
        updateProgressFill = null
        updateProgressTrack = null
        updateStatusText = null

        contentContainer.removeAllViews()
        contentContainer.addView(buildTopHeader())

        when (selectedTab) {
            "quests" -> renderQuestsScreen(contentContainer)
            "stats" -> renderStatsScreen(contentContainer)
            "settings" -> renderSettingsScreen(contentContainer)
            else -> renderOverviewScreen(contentContainer)
        }

        contentContainer.addView(
            tv("SOLO SYSTEM  •  ${themeManager.currentTheme.displayName.uppercase(Locale.US)}", 9.5f, themeManager.tokens.textMuted, true)
                .apply {
                    letterSpacing = 0.14f
                    gravity = Gravity.CENTER
                    setPadding(0, dp(22), 0, dp(6))
                }
        )

        if (animate && !themeManager.reducedEffects) {
            contentContainer.alpha = 0.0f
            contentContainer.translationY = dp(8).toFloat()
            contentContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(200L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        } else {
            contentContainer.alpha = 1f
            contentContainer.translationY = 0f
        }
    }

    // ---------- Screen 1: Overview ----------

    private fun renderOverviewScreen(root: LinearLayout) {
        val tokens = themeManager.tokens

        // Hero Player Level & Rank Card
        val hero = glassCard(elevated = true, strokeColor = tokens.borderGlassStrong, paddingH = 18, paddingV = 18, bottomMargin = 14)

        val heroTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val levelCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        levelCol.addView(tv("PLAYER LEVEL", 10f, tokens.accent, true).apply {
            letterSpacing = 0.14f
            gravity = Gravity.START
        })
        levelCol.addView(tv("${level()}", 46f, tokens.textPrimary, true).apply {
            gravity = Gravity.START
            includeFontPadding = false
        })
        heroTop.addView(levelCol)

        val rankBadge = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(10), dp(18), dp(10))
            background = GlassDrawables.chipDrawable(
                this@MainActivity,
                tokens.accentSoft,
                GlassDrawables.adjustAlpha(tokens.accent, 0.55f),
                14f
            )
        }
        rankBadge.addView(tv("RANK", 9f, tokens.textMuted, true).apply { letterSpacing = 0.12f })
        rankBadge.addView(tv("${rank()}", 22f, tokens.accent, true))
        heroTop.addView(rankBadge)
        hero.addView(heroTop)

        val xpRatio = xp().toFloat() / xpNeeded().coerceAtLeast(1)
        val xpRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
        }
        xpRow.addView(
            tv("تجربه: ${xp()} / ${xpNeeded()} XP", 12.5f, tokens.textSecondary, true).apply { gravity = Gravity.START },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        xpRow.addView(tv("${(xpRatio * 100).toInt()}%", 11.5f, tokens.accent, true))
        hero.addView(xpRow)
        hero.addView(progressBar(xpRatio, tokens.buttonPrimaryStart, tokens.accent, heightDp = 9))

        val pointsHint = tv(
            if (points() > 0) "${points()} امتیاز آزاد آمادهٔ خرج در بخش وضعیت" else "هر روز قوی‌تر از دیروز — مأموریت‌ها را کامل کن",
            11.5f,
            if (points() > 0) tokens.accent else tokens.textMuted,
            points() > 0
        ).apply { gravity = Gravity.START }
        hero.addView(pointsHint)
        root.addView(hero)

        // Metrics 2x2 Grid
        root.addView(sectionHeader("SYSTEM METRICS", "خلاصهٔ آمار کلی بازیکن"))
        metricRow(
            root,
            metricTile("CURRENT XP", xp().toString(), IconKind.XP, tokens.xpColor),
            metricTile("DAILY STREAK", "${streak()} روز", IconKind.STREAK, tokens.streakColor)
        )
        metricRow(
            root,
            metricTile("COMPLETED", prefs.getInt("total", 0).toString(), IconKind.CHECK, tokens.success),
            metricTile("FREE POINTS", points().toString(), IconKind.DIAMOND, tokens.pointsColor)
        )

        // Today's Quests Summary Card
        root.addView(sectionHeader("TODAY'S QUESTS", "پیشرفت مأموریت‌های امروز"))
        val qc = glassCard(paddingH = 16, paddingV = 15, bottomMargin = 12)
        val qList = quests()
        val completedCount = qList.count { prefs.getFloat("p_${it.key}", 0f) >= it.target }

        val qHead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        qHead.addView(
            tv("$completedCount از ${qList.size} مأموریت تکمیل شده", 13.5f, tokens.textPrimary, true).apply { gravity = Gravity.START },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        if (done()) {
            qHead.addView(
                tv("✓ کامل", 10.5f, tokens.success, true).apply {
                    setPadding(dp(8), dp(3), dp(8), dp(3))
                    background = GlassDrawables.chipDrawable(
                        this@MainActivity,
                        tokens.successSoft,
                        GlassDrawables.adjustAlpha(tokens.success, 0.45f)
                    )
                }
            )
        }
        qc.addView(qHead)
        qc.addView(progressBar(completedCount.toFloat() / qList.size, tokens.buttonSuccessStart, tokens.success, heightDp = 8))

        for (q in qList) {
            val cur = prefs.getFloat("p_${q.key}", 0f)
            val isDone = cur >= q.target
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(2))
            }
            line.addView(
                VectorIconView(this, questIconFor(q.key), if (isDone) tokens.success else tokens.accent, 1.8f),
                LinearLayout.LayoutParams(dp(16), dp(16)).apply { marginEnd = dp(8) }
            )
            line.addView(
                tv(q.title, 13f, if (isDone) tokens.textPrimary else tokens.textSecondary, isDone).apply { gravity = Gravity.START },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            line.addView(
                tv("${fmt(cur)} / ${fmt(q.target)} ${q.unit}", 11.5f, if (isDone) tokens.success else tokens.textMuted, true)
            )
            qc.addView(line)
        }
        root.addView(qc)

        if (prefs.getBoolean("penalty", false)) {
            root.addView(penaltyBanner())
        }

        val goBtn = primaryButton("رفتن به مأموریت‌های روزانه  ←") { switchTab("quests") }
        root.addView(goBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(4) })
    }

    // ---------- Screen 2: Quests ----------

    private fun renderQuestsScreen(root: LinearLayout) {
        val tokens = themeManager.tokens
        val reward = 50 + level() * 10

        // Status & Reward Banner
        val statusCard = glassCard(
            elevated = true,
            strokeColor = if (done()) GlassDrawables.adjustAlpha(tokens.success, 0.55f) else tokens.borderGlassStrong,
            paddingH = 16,
            paddingV = 15
        )
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(
            iconBadge(
                if (done()) IconKind.CHECK else IconKind.SPARKLE,
                if (done()) tokens.success else tokens.accent,
                if (done()) tokens.successSoft else tokens.accentSoft,
                40
            )
        )
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }
        col.addView(
            tv(
                if (done()) "مأموریت‌های امروز با موفقیت انجام شدند" else "برای دریافت پاداش روزانه همه را کامل کن",
                13.5f,
                if (done()) tokens.success else tokens.textPrimary,
                true
            ).apply { gravity = Gravity.START }
        )
        col.addView(
            tv("پاداش تکمیل کامل: +$reward XP", 12f, tokens.accent, true).apply {
                gravity = Gravity.START
                setPadding(0, dp(3), 0, 0)
            }
        )
        row.addView(col)
        statusCard.addView(row)
        root.addView(statusCard)

        root.addView(sectionHeader("DAILY QUESTS", "پیشرفت هر مأموریت را ثبت کن"))

        for (q in quests()) {
            val cur = prefs.getFloat("p_${q.key}", 0f)
            val completed = cur >= q.target
            val pct = (cur / q.target).coerceIn(0f, 1f)

            val qc = glassCard(
                elevated = !completed,
                strokeColor = if (completed) GlassDrawables.adjustAlpha(tokens.success, 0.45f) else tokens.borderGlass,
                paddingH = 15,
                paddingV = 14
            )

            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            top.addView(
                iconBadge(
                    questIconFor(q.key),
                    if (completed) tokens.success else tokens.accent,
                    if (completed) tokens.successSoft else tokens.accentSoft,
                    38
                )
            )
            val titleCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(12)
                }
            }
            titleCol.addView(tv(q.title, 15.5f, tokens.textPrimary, true).apply { gravity = Gravity.START })
            titleCol.addView(
                tv("${fmt(cur)} / ${fmt(q.target)} ${q.unit}", 12f, if (completed) tokens.success else tokens.textMuted, true)
                    .apply { gravity = Gravity.START }
            )
            top.addView(titleCol)

            val pctChip = tv(
                if (completed) "✓ انجام شد" else "${(pct * 100).toInt()}%",
                11f,
                if (completed) tokens.success else tokens.accent,
                true
            ).apply {
                setPadding(dp(9), dp(4), dp(9), dp(4))
                background = GlassDrawables.chipDrawable(
                    this@MainActivity,
                    if (completed) tokens.successSoft else tokens.accentSoft,
                    GlassDrawables.adjustAlpha(if (completed) tokens.success else tokens.accent, 0.4f)
                )
            }
            top.addView(pctChip)
            qc.addView(top)

            qc.addView(
                progressBar(
                    pct,
                    if (completed) tokens.buttonSuccessStart else tokens.buttonPrimaryStart,
                    if (completed) tokens.success else tokens.accent,
                    heightDp = 8,
                    marginTopDp = 12,
                    marginBottomDp = if (!done() && !completed) 10 else 2
                )
            )

            if (!done() && !completed) {
                val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val stepBtn = primaryButton("+ ${fmt(q.step)} ${q.unit}", heightDp = 42) { addProgress(q, q.step) }
                val doneBtn = primaryButton(
                    "تکمیل مأموریت",
                    startColor = tokens.buttonSuccessStart,
                    endColor = tokens.buttonSuccessEnd,
                    heightDp = 42
                ) { addProgress(q, q.target) }
                actions.addView(stepBtn, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(4) })
                actions.addView(doneBtn, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(4) })
                qc.addView(actions)
            }
            root.addView(qc)
        }

        if (prefs.getBoolean("penalty", false)) {
            root.addView(penaltyBanner())
        }
    }

    // ---------- Screen 3: Stats ----------

    private fun renderStatsScreen(root: LinearLayout) {
        val tokens = themeManager.tokens

        // Free Points Hero Card
        val pointsCard = glassCard(elevated = true, strokeColor = tokens.borderGlassStrong, paddingH = 18, paddingV = 18)
        val pRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val pLeft = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        pLeft.addView(tv("امتیازهای آزاد برای ارتقا", 12f, tokens.textMuted, true).apply { gravity = Gravity.START })
        pLeft.addView(tv("${points()} PTS", 30f, tokens.accent, true).apply {
            gravity = Gravity.START
            setPadding(0, dp(3), 0, 0)
        })
        pRow.addView(pLeft)
        pRow.addView(iconBadge(IconKind.DIAMOND, tokens.pointsColor, tokens.accentSoft, 46))
        pointsCard.addView(pRow)
        root.addView(pointsCard)

        root.addView(sectionHeader("PLAYER ATTRIBUTES", "امتیازها را روی توانایی‌ها سرمایه‌گذاری کن"))

        val stats = listOf(
            Triple("str", "قدرت بدنی", "STR"),
            Triple("agi", "چابکی و سرعت", "AGI"),
            Triple("vit", "جان و انرژی", "VIT"),
            Triple("end", "استقامت", "END")
        )
        for ((k, faName, code) in stats) {
            val value = prefs.getInt(k, 10)
            val ratio = ((value - 10).coerceAtLeast(0) / 30f).coerceIn(0.08f, 1f)

            val c = glassCard(paddingH = 15, paddingV = 13, bottomMargin = 10)
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val codeChip = tv(code, 11f, tokens.accent, true).apply {
                letterSpacing = 0.08f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(36)).apply { marginEnd = dp(12) }
                background = GlassDrawables.chipDrawable(
                    this@MainActivity,
                    tokens.accentSoft,
                    GlassDrawables.adjustAlpha(tokens.accent, 0.4f),
                    10f
                )
            }
            line.addView(codeChip)

            val infoCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(10)
                }
            }
            infoCol.addView(tv(faName, 14f, tokens.textPrimary, true).apply { gravity = Gravity.START })
            infoCol.addView(progressBar(ratio, tokens.buttonPrimaryStart, tokens.accentSecondary, heightDp = 5, marginTopDp = 6, marginBottomDp = 0))
            line.addView(infoCol)

            line.addView(tv(value.toString(), 20f, tokens.textPrimary, true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(4), 0, dp(10), 0)
            })

            if (points() > 0) {
                val addBtn = primaryButton("+1", heightDp = 38) { addStat(k) }
                line.addView(addBtn, LinearLayout.LayoutParams(dp(58), dp(38)))
            } else {
                val mutedChip = tv("+1", 12f, tokens.textMuted, true).apply {
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(dp(58), dp(38))
                    background = GlassDrawables.chipDrawable(this@MainActivity, tokens.surfaceChip, tokens.divider, 10f)
                }
                line.addView(mutedChip)
            }

            c.addView(line)
            root.addView(c)
        }

        // System Update quick card (preserved access from Stats tab)
        root.addView(sectionHeader("SYSTEM UPDATE", "مدیریت نسخه برنامه"))
        root.addView(buildUpdateCard())
    }

    // ---------- Screen 4: Settings & Multi-Theme Switcher ----------

    private fun renderSettingsScreen(root: LinearLayout) {
        val tokens = themeManager.tokens

        // 1. Dedicated Multi-Theme Selector
        root.addView(sectionHeader("APPEARANCE & THEMES", "ظاهر دلخواه را انتخاب کن — تغییر فوری و بدون حذف اطلاعات"))

        for (id in AppThemeId.values()) {
            val preview = ThemePreviewCard.create(
                context = this,
                themeId = id,
                activeTokens = tokens,
                isSelected = themeManager.currentTheme == id,
                reducedEffects = themeManager.reducedEffects,
                onSelect = { switchTheme(id) }
            )
            root.addView(preview)
        }

        // 2. Visual Effects & Performance Control
        root.addView(sectionHeader("PERFORMANCE", "بهینه‌سازی جلوه‌های شیشه‌ای و مصرف انرژی"))
        val perfCard = glassCard(paddingH = 15, paddingV = 14)
        val perfRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        perfRow.addView(iconBadge(IconKind.PALETTE, tokens.accentSecondary, tokens.accentSoft, 36))
        val perfText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
                marginEnd = dp(10)
            }
        }
        perfText.addView(tv("حالت سبک (Reduced Effects)", 13.5f, tokens.textPrimary, true).apply { gravity = Gravity.START })
        perfText.addView(
            tv(
                if (themeManager.reducedEffects) "فعال — مناسب گوشی‌های ضعیف‌تر و مصرف باتری کمتر"
                else "غیرفعال — نمایش کامل نور محیطی، بازتاب شیشه و ستاره‌ها",
                11.5f,
                tokens.textMuted
            ).apply { gravity = Gravity.START; setPadding(0, dp(2), 0, 0) }
        )
        perfRow.addView(perfText)

        val toggleBtn = Button(this).apply {
            text = if (themeManager.reducedEffects) "روشن" else "خاموش"
            textSize = 11.5f
            isAllCaps = false
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (themeManager.reducedEffects) tokens.textOnAccent else tokens.textSecondary)
            background = if (themeManager.reducedEffects) {
                GlassDrawables.gradientButton(this@MainActivity, tokens, tokens.buttonPrimaryStart, tokens.buttonPrimaryEnd, 999f)
            } else {
                GlassDrawables.neutralGlassButton(this@MainActivity, tokens, 999f)
            }
            setOnClickListener { toggleReducedEffects(!themeManager.reducedEffects) }
        }
        GlassDrawables.attachPressScale(toggleBtn, 0.94f)
        perfRow.addView(toggleBtn, LinearLayout.LayoutParams(dp(74), dp(36)))
        perfCard.addView(perfRow)
        root.addView(perfCard)

        // 3. System Update Card
        root.addView(sectionHeader("SYSTEM UPDATE", "بررسی و نصب آخرین نسخه از گیتهاب"))
        root.addView(buildUpdateCard())

        // 4. App Info & Data Integrity Card
        root.addView(sectionHeader("ABOUT SOLO SYSTEM", "اطلاعات سیستم و وضعیت داده‌ها"))
        val infoCard = glassCard(subtle = true, paddingH = 15, paddingV = 14)
        val infoRows = listOf(
            "نسخه فعلی" to "v${BuildConfig.VERSION_NAME}",
            "تم فعال" to themeManager.currentTheme.displayName,
            "پیشرفت ذخیره‌شده" to "سطح ${level()}  •  Streak ${streak()} روز",
            "حفظ داده‌ها" to "تغییر تم اطلاعات بازی را ریست نمی‌کند"
        )
        for ((index, pair) in infoRows.withIndex()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, dp(6))
            }
            row.addView(tv(pair.first, 12.5f, tokens.textMuted).apply { gravity = Gravity.START }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(tv(pair.second, 12.5f, tokens.textPrimary, true))
            infoCard.addView(row)
            if (index < infoRows.lastIndex) {
                infoCard.addView(View(this).apply {
                    setBackgroundColor(tokens.divider)
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxOf(1, dp(1)))
                })
            }
        }
        root.addView(infoCard)
    }

    private fun buildUpdateCard(): LinearLayout {
        val tokens = themeManager.tokens
        val uc = glassCard(paddingH = 16, paddingV = 15)

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        }
        head.addView(iconBadge(IconKind.UPDATE, tokens.accentSecondary, tokens.accentSoft, 36))
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }
        textCol.addView(tv("نسخه فعلی  ${BuildConfig.VERSION_NAME}", 13.5f, tokens.textPrimary, true).apply { gravity = Gravity.START })
        val st = tv(
            if (isDownloadingUpdate) "در حال دانلود: ${(updateDownloadFraction * 100).toInt()}%" else "آماده بررسی نسخه جدید",
            11.5f,
            tokens.textMuted
        ).apply { gravity = Gravity.START }
        updateStatusText = st
        textCol.addView(st)
        head.addView(textCol)
        uc.addView(head)

        // Inline download progress bar (visible only during download)
        val track = LinearLayout(this).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            visibility = if (isDownloadingUpdate) View.VISIBLE else View.GONE
            background = GlassDrawables.progressTrack(this@MainActivity, tokens)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(7)).apply {
                bottomMargin = dp(10)
            }
        }
        val fill = View(this).apply {
            background = GlassDrawables.progressFill(this@MainActivity, tokens.buttonUpdateStart, tokens.accent, tokens.progressRadiusDp)
        }
        track.addView(fill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, updateDownloadFraction.coerceIn(0f, 1f)))
        track.addView(View(this), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, (1f - updateDownloadFraction).coerceIn(0f, 1f)))
        updateProgressTrack = track
        updateProgressFill = fill
        uc.addView(track)

        val ub = primaryButton(
            label = updateStatusLabel,
            startColor = tokens.buttonUpdateStart,
            endColor = tokens.buttonUpdateEnd,
            heightDp = 46
        ) { checkUpdate() }
        updateButton = ub
        uc.addView(ub)
        return uc
    }

    // ---------- Updater (100% preserved logic + themed dialog & progress bar) ----------

    private fun setUpdateText(t: String) = ui.post {
        updateStatusLabel = t
        updateButton?.text = t
    }

    private fun setUpdateDownloadProgress(downloading: Boolean, fraction: Float = 0f, status: String = "") = ui.post {
        isDownloadingUpdate = downloading
        updateDownloadFraction = fraction.coerceIn(0f, 1f)
        updateProgressTrack?.visibility = if (downloading) View.VISIBLE else View.GONE
        val fill = updateProgressFill
        val track = updateProgressTrack as? LinearLayout
        if (fill != null && track != null && track.childCount == 2) {
            (fill.layoutParams as? LinearLayout.LayoutParams)?.weight = updateDownloadFraction
            (track.getChildAt(1).layoutParams as? LinearLayout.LayoutParams)?.weight = 1f - updateDownloadFraction
            track.requestLayout()
        }
        if (status.isNotEmpty()) {
            updateStatusText?.text = status
        }
    }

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
        setUpdateDownloadProgress(false, 0f, "در حال ارتباط با گیتهاب...")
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
                    setUpdateDownloadProgress(false, 0f, "نسخه فعلی به‌روز است")
                    ui.post { Toast.makeText(this, "نسخه‌ات به‌روزه", Toast.LENGTH_SHORT).show() }
                    return@thread
                }
                if (apkUrl == null) throw Exception("فایل APK توی ریلیز پیدا نشد")
                val url = apkUrl
                ui.post {
                    setUpdateText("بررسی و نصب بروزرسانی")
                    setUpdateDownloadProgress(false, 0f, "نسخه جدید $tag موجود است")
                    ThemedDialog.show(
                        context = this,
                        tokens = themeManager.tokens,
                        title = "نسخه جدید: $tag",
                        message = "نسخه جدید Solo System آماده دانلود است. می‌خواهی همین حالا دانلود و نصب شود؟",
                        positiveText = "بروزرسانی",
                        negativeText = "بعداً",
                        iconKind = IconKind.UPDATE,
                        onPositive = { downloadApk(url) }
                    )
                }
            } catch (e: Exception) {
                setUpdateText("بررسی و نصب بروزرسانی")
                setUpdateDownloadProgress(false, 0f, "خطا در بررسی نسخه")
                ui.post { Toast.makeText(this, "خطا: ${e.message}", Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun downloadApk(url: String) {
        setUpdateDownloadProgress(true, 0f, "شروع دانلود...")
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
                                    setUpdateDownloadProgress(true, pct / 100f, "در حال دانلود: $pct%")
                                }
                            }
                        }
                    }
                }
                setUpdateText("بررسی و نصب بروزرسانی")
                setUpdateDownloadProgress(false, 1f, "دانلود کامل شد")
                pendingApk = file
                ui.post { installApk(file) }
            } catch (e: Exception) {
                setUpdateText("بررسی و نصب بروزرسانی")
                setUpdateDownloadProgress(false, 0f, "دانلود ناموفق")
                ui.post { Toast.makeText(this, "دانلود ناموفق: ${e.message}", Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun installApk(file: File) {
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            ThemedDialog.show(
                context = this,
                tokens = themeManager.tokens,
                title = "مجوز نصب برنامه",
                message = "برای نصب نسخه جدید، اجازه نصب از این برنامه را فعال کن و سپس دوباره دکمه بروزرسانی را بزن.",
                positiveText = "باز کردن تنظیمات",
                negativeText = "انصراف",
                iconKind = IconKind.INFO,
                onPositive = {
                    startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
                }
            )
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
        intent.setDataAndType(uri, "application/vnd.android.package-archive")
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }
}
