package com.solosystem.app

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.text.InputType
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.solosystem.app.coach.ChatMsg
import com.solosystem.app.coach.CoachConfig
import com.solosystem.app.coach.GeminiClient
import com.solosystem.app.data.GameRepository
import com.solosystem.app.theme.AppThemeId
import com.solosystem.app.theme.AppThemeTokens
import com.solosystem.app.theme.ThemeCatalog
import com.solosystem.app.theme.ThemeManager
import com.solosystem.app.ui.ButtonStyle
import com.solosystem.app.ui.GlassBackdropView
import com.solosystem.app.ui.GlassBannerController
import com.solosystem.app.ui.GlassIconDrawable
import com.solosystem.app.ui.GlassIconType
import com.solosystem.app.ui.GlassProgressBar
import com.solosystem.app.ui.GlassUi
import com.solosystem.app.ui.ThemePreviewCardFactory
import com.solosystem.app.updater.AppUpdater

class MainActivity : Activity() {

    private companion object {
        const val TAB_OVERVIEW = "overview"
        const val TAB_QUESTS = "quests"
        const val TAB_STATS = "stats"
        const val TAB_COACH = "coach"
        const val TAB_SETTINGS = "settings"
        const val STATE_SELECTED_TAB = "selected_tab"
    }

    private lateinit var repo: GameRepository
    private lateinit var updater: AppUpdater

    private var currentThemeId: AppThemeId = AppThemeId.MIDNIGHT_GALAXY
    private var tokens: AppThemeTokens = ThemeCatalog.midnightGalaxy
    private var ambientEffectsEnabled: Boolean = true
    private var selectedTab: String = TAB_OVERVIEW

    private lateinit var rootFrame: FrameLayout
    private lateinit var backdropView: GlassBackdropView
    private lateinit var scrollView: ScrollView
    private lateinit var contentContainer: LinearLayout
    private lateinit var topBarContainer: FrameLayout
    private lateinit var bottomDockContainer: FrameLayout
    private lateinit var transitionOverlay: View
    private lateinit var bannerHost: FrameLayout
    private lateinit var bannerController: GlassBannerController

    private var updateButtonView: LinearLayout? = null
    private var updateProgressBar: GlassProgressBar? = null
    private var updateStatusLabel: TextView? = null
    private var currentUpdateStatus: String = "بررسی و نصب بروزرسانی"
    private var currentDownloadPct: Int? = null
    private var activeDialog: Dialog? = null

    private lateinit var coachCfg: CoachConfig
    private var coachMessages: MutableList<ChatMsg> = mutableListOf()
    private var coachBusy = false
    private var showCoachConfig = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        selectedTab = savedInstanceState?.getString(STATE_SELECTED_TAB) ?: TAB_OVERVIEW
        repo = GameRepository(this)
        coachCfg = CoachConfig(this)
        coachMessages = coachCfg.loadMessages()
        currentThemeId = ThemeManager.getThemeId(this)
        tokens = ThemeCatalog.get(currentThemeId)
        ambientEffectsEnabled = ThemeManager.isAmbientEffectsEnabled(this)

        updater = AppUpdater(
            activity = this,
            onStatusText = { status ->
                currentUpdateStatus = status
                GlassUi.setGlassButtonText(updateButtonView, status)
            },
            onDownloadProgress = { pct ->
                currentDownloadPct = pct
                syncUpdateProgressUi()
            },
            onMessage = { title, message, isError ->
                bannerController.show(
                    tokens = tokens,
                    title = title,
                    message = message,
                    icon = if (isError) GlassIconType.WARNING else GlassIconType.CHECK_CIRCLE,
                    isWarning = isError
                )
            },
            onUpdateAvailable = { tag, onConfirm ->
                showThemedDialog(
                    title = "نسخه جدید: $tag",
                    message = "نسخه جدید Solo System آماده است. می‌خوای دانلود و نصب بشه؟",
                    positiveText = "بروزرسانی",
                    negativeText = "بعداً",
                    icon = GlassIconType.UPDATE,
                    onPositive = onConfirm
                )
            }
        )

        repo.checkNewDay()
        buildRootScaffold()
        ThemeManager.applySystemBars(window, tokens)
        backdropView.applyTheme(tokens, ambientEffectsEnabled)
        renderAll(animateContent = false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_SELECTED_TAB, selectedTab)
    }

    override fun onResume() {
        super.onResume()
        if (::repo.isInitialized) {
            repo.checkNewDay()
            backdropView.resumeEffects()
            renderAll(animateContent = false)
        }
    }

    override fun onPause() {
        if (::backdropView.isInitialized) {
            backdropView.pauseEffects()
        }
        super.onPause()
    }

    override fun onDestroy() {
        activeDialog?.dismiss()
        activeDialog = null
        if (::bannerController.isInitialized) {
            bannerController.dismissImmediate()
        }
        super.onDestroy()
    }

    // ---------- Root Scaffold & Theme Switching ----------

    private fun buildRootScaffold() {
        rootFrame = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(tokens.windowBg)
        }

        // 1. Atmospheric hardware-accelerated backdrop
        backdropView = GlassBackdropView(this)
        rootFrame.addView(
            backdropView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // 2. Scrollable screen content
        val screenWidthDp = resources.configuration.screenWidthDp
        val horizontalPaddingDp = if (screenWidthDp >= 600) {
            ((screenWidthDp - 540) / 2).coerceAtLeast(24)
        } else {
            16
        }

        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(
                GlassUi.dp(this@MainActivity, horizontalPaddingDp),
                GlassUi.dp(this@MainActivity, 84),
                GlassUi.dp(this@MainActivity, horizontalPaddingDp),
                GlassUi.dp(this@MainActivity, 108)
            )
        }

        scrollView = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            addView(
                contentContainer,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        rootFrame.addView(
            scrollView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // 3. Floating glass top bar
        topBarContainer = FrameLayout(this).apply {
            setPadding(
                GlassUi.dp(this@MainActivity, horizontalPaddingDp),
                GlassUi.dp(this@MainActivity, 12),
                GlassUi.dp(this@MainActivity, horizontalPaddingDp),
                0
            )
        }
        rootFrame.addView(
            topBarContainer,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        )

        // 4. Floating glass bottom navigation dock
        bottomDockContainer = FrameLayout(this).apply {
            setPadding(
                GlassUi.dp(this@MainActivity, horizontalPaddingDp),
                0,
                GlassUi.dp(this@MainActivity, horizontalPaddingDp),
                GlassUi.dp(this@MainActivity, 16)
            )
        }
        rootFrame.addView(
            bottomDockContainer,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        )

        // 5. Smooth theme transition veil
        transitionOverlay = View(this).apply {
            visibility = View.GONE
            isClickable = false
            isFocusable = false
        }
        rootFrame.addView(
            transitionOverlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // 6. Floating themed toast/banner host
        bannerHost = FrameLayout(this)
        rootFrame.addView(
            bannerHost,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        bannerController = GlassBannerController(bannerHost)

        setContentView(rootFrame)
    }

    private fun switchTheme(newTheme: AppThemeId) {
        if (newTheme == currentThemeId) return

        val previousBg = tokens.windowBg
        val savedScrollY = scrollView.scrollY

        currentThemeId = newTheme
        tokens = ThemeCatalog.get(newTheme)
        ThemeManager.setTheme(this, newTheme)

        // Smooth visual crossfade from previous theme backdrop into the new theme
        transitionOverlay.animate().cancel()
        transitionOverlay.setBackgroundColor(ColorUtils.setAlphaComponent(previousBg, 210))
        transitionOverlay.alpha = 1f
        transitionOverlay.visibility = View.VISIBLE

        rootFrame.setBackgroundColor(tokens.windowBg)
        ThemeManager.applySystemBars(window, tokens)
        backdropView.applyTheme(tokens, ambientEffectsEnabled)
        renderAll(animateContent = false)
        scrollView.post { scrollView.scrollTo(0, savedScrollY) }

        transitionOverlay.animate()
            .alpha(0f)
            .setDuration(290L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { transitionOverlay.visibility = View.GONE }
            .start()

        bannerController.show(
            tokens = tokens,
            title = "تم ${newTheme.titleFa} فعال شد",
            message = newTheme.titleEn,
            icon = GlassIconType.THEME_LAYERS,
            durationMs = 2200L
        )
    }

    private fun toggleAmbientEffects() {
        ambientEffectsEnabled = !ambientEffectsEnabled
        ThemeManager.setAmbientEffectsEnabled(this, ambientEffectsEnabled)
        backdropView.applyTheme(tokens, ambientEffectsEnabled)
        renderAll(animateContent = false)
    }

    private fun selectTab(tab: String) {
        if (selectedTab == tab) return
        selectedTab = tab
        scrollView.scrollTo(0, 0)
        renderAll(animateContent = true)
    }

    private fun renderAll(animateContent: Boolean) {
        renderTopBar()
        renderBottomDock()
        renderActiveScreen(animateContent)
    }

    // ---------- Top Bar & Floating Navigation Dock ----------

    private fun renderTopBar() {
        topBarContainer.removeAllViews()

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(GlassUi.dp(context, 14), GlassUi.dp(context, 10), GlassUi.dp(context, 14), GlassUi.dp(context, 10))
            background = GlassUi.glassSurface(
                context = context,
                fillTop = tokens.topBarFill,
                fillBottom = tokens.topBarFill,
                borderColor = tokens.topBarBorder,
                highlightColor = tokens.cardBorderHighlight,
                cornerDp = 18f,
                hasSpecularSheen = tokens.hasSpecularSheen
            )
            elevation = GlassUi.dpF(context, 4f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                outlineAmbientShadowColor = tokens.cardShadowColor
                outlineSpotShadowColor = tokens.cardShadowColor
            }
        }

        // Brand emblem + title
        val brandCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        brandCol.addView(tv("S O L O   S Y S T E M", 10f, tokens.textEyebrow, bold = true))
        brandCol.addView(tv(screenTitleFa(selectedTab), 16f, tokens.textPrimary, bold = true))
        bar.addView(brandCol)

        // Compact rank pill
        val rankPill = GlassUi.pillBadge(
            context = this,
            text = "${repo.rank()}-RANK · LV.${repo.level()}",
            textColor = tokens.accentPrimary,
            fillColor = tokens.accentSoftBg,
            borderColor = tokens.accentSoftBorder
        )
        bar.addView(
            rankPill,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = GlassUi.dp(this@MainActivity, 8)
            }
        )

        // Quick theme switcher shortcut button
        val themeShortcut = GlassUi.iconContainer(
            context = this,
            iconType = GlassIconType.THEME_LAYERS,
            iconColor = tokens.textPrimary,
            bgColor = tokens.badgeFill,
            borderColor = tokens.badgeBorder,
            boxSizeDp = 34,
            iconSizeDp = 17
        ).apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { selectTab(TAB_SETTINGS) }
        }
        GlassUi.attachPressMicroInteraction(themeShortcut)
        bar.addView(themeShortcut)

        topBarContainer.addView(
            bar,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun screenTitleFa(tab: String): String = when (tab) {
        TAB_QUESTS -> "مأموریت‌های روزانه"
        TAB_STATS -> "ویژگی‌های بازیکن"
        TAB_COACH -> "مربی هوشمند"
        TAB_SETTINGS -> "تنظیمات و ظاهر"
        else -> "پنل وضعیت بازیکن"
    }

    private fun renderBottomDock() {
        bottomDockContainer.removeAllViews()

        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            val pad = GlassUi.dp(context, 6)
            setPadding(pad, pad, pad, pad)
            background = GlassUi.glassSurface(
                context = context,
                fillTop = tokens.navDockFillTop,
                fillBottom = tokens.navDockFillBottom,
                borderColor = tokens.navDockBorder,
                highlightColor = tokens.cardBorderHighlight,
                cornerDp = tokens.dockCornerDp,
                hasSpecularSheen = tokens.hasSpecularSheen
            )
            elevation = GlassUi.dpF(context, 10f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                outlineAmbientShadowColor = tokens.cardShadowColor
                outlineSpotShadowColor = tokens.cardShadowColor
            }
        }

        val tabs = listOf(
            Triple(TAB_OVERVIEW, "نمای کلی", GlassIconType.OVERVIEW),
            Triple(TAB_QUESTS, "مأموریت‌ها", GlassIconType.QUESTS),
            Triple(TAB_STATS, "وضعیت", GlassIconType.STATS),
            Triple(TAB_COACH, "مربی", GlassIconType.BOLT),
            Triple(TAB_SETTINGS, "تنظیمات", GlassIconType.SETTINGS)
        )

        for ((key, label, iconType) in tabs) {
            val active = selectedTab == key
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setPadding(
                    GlassUi.dp(context, 4),
                    GlassUi.dp(context, 8),
                    GlassUi.dp(context, 4),
                    GlassUi.dp(context, 8)
                )
                if (active) {
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(tokens.navActiveFillStart, tokens.navActiveFillEnd)
                    ).apply {
                        cornerRadius = GlassUi.dpF(context, 18f)
                        setStroke(maxOf(1, GlassUi.dp(context, 1)), tokens.navActiveBorder)
                    }
                } else {
                    setBackgroundColor(Color.TRANSPARENT)
                }
                setOnClickListener { selectTab(key) }
            }
            GlassUi.attachPressMicroInteraction(item)

            val tint = if (active) tokens.navActiveIconText else tokens.navInactiveIconText
            item.addView(ImageView(this).apply {
                setImageDrawable(GlassIconDrawable(iconType, tint, GlassUi.dp(context, 19)))
                layoutParams = LinearLayout.LayoutParams(
                    GlassUi.dp(context, 19),
                    GlassUi.dp(context, 19)
                )
            })
            item.addView(tv(label, 10.5f, tint, bold = active).apply {
                gravity = Gravity.CENTER
                setPadding(0, GlassUi.dp(context, 4), 0, 0)
            })

            dock.addView(
                item,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = GlassUi.dp(this@MainActivity, 2)
                    marginEnd = GlassUi.dp(this@MainActivity, 2)
                }
            )
        }

        bottomDockContainer.addView(
            dock,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    // ---------- Screen Routing ----------

    private fun renderActiveScreen(animate: Boolean) {
        contentContainer.removeAllViews()
        updateButtonView = null
        updateProgressBar = null
        updateStatusLabel = null

        when (selectedTab) {
            TAB_QUESTS -> buildQuestsScreen()
            TAB_STATS -> buildStatsScreen()
            TAB_COACH -> buildCoachScreen()
            TAB_SETTINGS -> buildSettingsScreen()
            else -> buildOverviewScreen()
        }

        if (animate) {
            contentContainer.alpha = 0f
            contentContainer.translationY = GlassUi.dpF(this, 10f)
            contentContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        } else {
            contentContainer.alpha = 1f
            contentContainer.translationY = 0f
        }
    }

    // ---------- Screen 1: Overview (Home) ----------

    private fun buildOverviewScreen() {
        contentContainer.addView(sectionHeader("PLAYER OVERVIEW", "هر روز قوی‌تر از دیروز"))

        // Hero Glass Level Card
        val hero = GlassUi.glassCard(this, tokens, elevated = true, cornerDp = tokens.heroCornerDp)
        val pad = GlassUi.dp(this, 20)
        hero.setPadding(pad, pad, pad, pad)

        val heroTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val levelCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        levelCol.addView(tv("PLAYER LEVEL", 10.5f, tokens.textEyebrow, bold = true))
        levelCol.addView(tv("${repo.level()}", 46f, tokens.textPrimary, bold = true).apply {
            setPadding(0, GlassUi.dp(context, 2), 0, 0)
        })
        heroTop.addView(levelCol)

        // Elevated glass Rank emblem
        val rankBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(
                GlassUi.dp(context, 18),
                GlassUi.dp(context, 12),
                GlassUi.dp(context, 18),
                GlassUi.dp(context, 12)
            )
            background = GlassUi.glassSurface(
                context = context,
                fillTop = tokens.badgeFill,
                fillBottom = tokens.badgeFill,
                borderColor = tokens.accentSoftBorder,
                highlightColor = tokens.cardBorderHighlight,
                cornerDp = 16f,
                hasSpecularSheen = tokens.hasSpecularSheen
            )
        }
        rankBox.addView(tv("RANK", 9.5f, tokens.textMuted, bold = true).apply { gravity = Gravity.CENTER })
        rankBox.addView(tv("${repo.rank()}-RANK", 18f, tokens.accentPrimary, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(0, GlassUi.dp(context, 2), 0, 0)
        })
        heroTop.addView(rankBox)
        hero.addView(heroTop)

        // XP Progress readout + bar
        val xpRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, GlassUi.dp(context, 12), 0, GlassUi.dp(context, 6))
        }
        xpRow.addView(
            tv("تجربه فعلی", 12f, tokens.textSecondary),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        xpRow.addView(tv("${repo.xp()} / ${repo.xpNeeded()} XP", 12.5f, tokens.textPrimary, bold = true))
        hero.addView(xpRow)

        val xpFraction = repo.xp().toFloat() / repo.xpNeeded().coerceAtLeast(1)
        hero.addView(progressBar(xpFraction, isSuccess = false, heightDp = 9))

        // Free points footer chip
        val pts = repo.points()
        val ptsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, GlassUi.dp(context, 10), 0, 0)
            if (pts > 0) {
                isClickable = true
                isFocusable = true
                setOnClickListener { selectTab(TAB_STATS) }
            }
        }
        ptsRow.addView(
            tv(
                if (pts > 0) "$pts امتیاز آزاد برای ارتقای ویژگی‌ها آماده است"
                else "همه امتیازهای آزاد خرج شده‌اند",
                11.5f,
                if (pts > 0) tokens.accentPrimary else tokens.textMuted,
                bold = pts > 0
            ),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        if (pts > 0) {
            ptsRow.addView(GlassUi.pillBadge(
                context = this,
                text = "ارتقا",
                textColor = tokens.accentPrimary,
                fillColor = tokens.accentSoftBg,
                borderColor = tokens.accentSoftBorder
            ))
        }
        hero.addView(ptsRow)
        contentContainer.addView(hero)

        // 2x2 Metrics Grid
        contentContainer.addView(sectionHeader("SYSTEM METRICS", "آمار کلی عملکرد"))
        addMetricRow(
            metricCard("Current XP", repo.xp().toString(), GlassIconType.XP_STAR, tokens.accentPrimary, tokens.accentSoftBg, tokens.accentSoftBorder),
            metricCard("Daily Streak", "${repo.streak()} روز", GlassIconType.STREAK_FLAME, tokens.streakColor, ColorUtils.setAlphaComponent(tokens.streakColor, 30), ColorUtils.setAlphaComponent(tokens.streakColor, 80))
        )
        addMetricRow(
            metricCard("Completed", repo.totalCompleted().toString(), GlassIconType.CHECK_CIRCLE, tokens.success, tokens.successSoftBg, tokens.successSoftBorder),
            metricCard("Free Points", repo.points().toString(), GlassIconType.DIAMOND, tokens.accentSecondary, tokens.accentSoftBg, tokens.accentSoftBorder)
        )

        // Today's Quests Summary Card
        contentContainer.addView(sectionHeader("TODAY'S QUESTS", "پیشرفت مأموریت‌های امروز"))
        val quests = repo.quests()
        val completedCount = quests.count { repo.questProgress(it.key) >= it.target }
        val questSummaryCard = GlassUi.glassCard(this, tokens)

        val summaryTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, GlassUi.dp(context, 8))
        }
        summaryTop.addView(
            tv("$completedCount از ${quests.size} مأموریت تکمیل شده", 14f, tokens.textPrimary, bold = true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        summaryTop.addView(GlassUi.pillBadge(
            context = this,
            text = if (repo.isDone()) "تکمیل شد" else "+${repo.dailyRewardXp()} XP",
            textColor = if (repo.isDone()) tokens.success else tokens.accentPrimary,
            fillColor = if (repo.isDone()) tokens.successSoftBg else tokens.accentSoftBg,
            borderColor = if (repo.isDone()) tokens.successSoftBorder else tokens.accentSoftBorder
        ))
        questSummaryCard.addView(summaryTop)
        questSummaryCard.addView(
            progressBar(completedCount.toFloat() / quests.size.coerceAtLeast(1), isSuccess = true, heightDp = 8)
        )

        for ((idx, q) in quests.withIndex()) {
            val cur = repo.questProgress(q.key)
            val isQDone = cur >= q.target
            if (idx > 0) questSummaryCard.addView(hairlineDivider())
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, GlassUi.dp(context, 10), 0, GlassUi.dp(context, 10))
            }
            row.addView(
                tv(q.title, 13.5f, tokens.textPrimary, bold = isQDone),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            row.addView(
                tv(
                    "${GameRepository.formatNumber(cur)} / ${GameRepository.formatNumber(q.target)} ${q.unit}",
                    12.5f,
                    if (isQDone) tokens.success else tokens.textSecondary,
                    bold = true
                )
            )
            questSummaryCard.addView(row)
        }
        contentContainer.addView(questSummaryCard)

        if (repo.hasPenalty()) {
            contentContainer.addView(penaltyCard("دیروز مأموریت کامل نشد؛ ۳۰ XP کسر و Streak صفر شد."))
        }

        val goBtn = GlassUi.glassButton(
            context = this,
            tokens = tokens,
            label = "رفتن به مأموریت‌های روزانه",
            style = ButtonStyle.PRIMARY,
            icon = GlassIconType.ARROW_LEFT,
            minHeightDp = 50
        ) {
            selectTab(TAB_QUESTS)
        }
        contentContainer.addView(
            goBtn,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = GlassUi.dp(this@MainActivity, 4)
            }
        )
    }

    // ---------- Screen 2: Daily Quests ----------

    private fun buildQuestsScreen() {
        contentContainer.addView(sectionHeader("DAILY QUESTS", "مأموریت‌های امروزت را کامل کن تا پاداش بگیری"))

        val quests = repo.quests()
        val completedCount = quests.count { repo.questProgress(it.key) >= it.target }

        // Status Header Glass Card
        val statusCard = GlassUi.glassCard(this, tokens, elevated = true)
        val statusTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusTop.addView(
            GlassUi.iconContainer(
                context = this,
                iconType = if (repo.isDone()) GlassIconType.CHECK_CIRCLE else GlassIconType.QUESTS,
                iconColor = if (repo.isDone()) tokens.success else tokens.accentPrimary,
                bgColor = if (repo.isDone()) tokens.successSoftBg else tokens.accentSoftBg,
                borderColor = if (repo.isDone()) tokens.successSoftBorder else tokens.accentSoftBorder,
                boxSizeDp = 42,
                iconSizeDp = 21
            ).apply {
                layoutParams = LinearLayout.LayoutParams(GlassUi.dp(context, 42), GlassUi.dp(context, 42)).apply {
                    marginEnd = GlassUi.dp(context, 12)
                }
            }
        )

        val statusTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        statusTextCol.addView(
            tv(
                if (repo.isDone()) "تمام مأموریت‌های امروز کامل شدند!"
                else "پاداش تکمیل کامل: +${repo.dailyRewardXp()} XP",
                14.5f,
                if (repo.isDone()) tokens.success else tokens.textPrimary,
                bold = true
            )
        )
        statusTextCol.addView(
            tv(
                if (repo.isDone()) "عالی بود! فردا دوباره مأموریت‌ها بازنشانی می‌شوند."
                else "$completedCount از ${quests.size} مأموریت انجام شده است",
                12f,
                tokens.textSecondary
            ).apply {
                setPadding(0, GlassUi.dp(context, 3), 0, 0)
            }
        )
        statusTop.addView(statusTextCol)
        statusCard.addView(statusTop)
        statusCard.addView(
            progressBar(completedCount.toFloat() / quests.size.coerceAtLeast(1), isSuccess = repo.isDone(), heightDp = 8).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    GlassUi.dp(context, 8)
                ).apply {
                    topMargin = GlassUi.dp(context, 14)
                }
            }
        )
        contentContainer.addView(statusCard)

        // Individual Quest Cards
        for (q in quests) {
            val cur = repo.questProgress(q.key)
            val isQDone = cur >= q.target
            val card = GlassUi.glassCard(this, tokens)

            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            header.addView(
                tv(q.title, 15.5f, tokens.textPrimary, bold = true),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            header.addView(
                tv(
                    "${GameRepository.formatNumber(cur)} / ${GameRepository.formatNumber(q.target)} ${q.unit}",
                    13f,
                    if (isQDone) tokens.success else tokens.accentPrimary,
                    bold = true
                )
            )
            card.addView(header)

            card.addView(
                progressBar(cur / q.target.coerceAtLeast(0.1f), isSuccess = isQDone, heightDp = 8).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        GlassUi.dp(context, 8)
                    ).apply {
                        topMargin = GlassUi.dp(context, 10)
                        bottomMargin = GlassUi.dp(context, 12)
                    }
                }
            )

            if (!repo.isDone() && !isQDone) {
                val actions = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                actions.addView(
                    GlassUi.glassButton(
                        context = this,
                        tokens = tokens,
                        label = "+ ${GameRepository.formatNumber(q.step)} ${q.unit}",
                        style = ButtonStyle.PRIMARY,
                        minHeightDp = 42
                    ) {
                        handleQuestProgress(q, q.step)
                    },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = GlassUi.dp(this@MainActivity, 6)
                    }
                )
                actions.addView(
                    GlassUi.glassButton(
                        context = this,
                        tokens = tokens,
                        label = "تکمیل مأموریت",
                        style = ButtonStyle.SUCCESS,
                        minHeightDp = 42
                    ) {
                        handleQuestProgress(q, q.target)
                    },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = GlassUi.dp(this@MainActivity, 6)
                    }
                )
                card.addView(actions)
            } else if (isQDone) {
                val doneRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                doneRow.addView(
                    GlassUi.pillBadge(
                        context = this,
                        text = "✓ تکمیل شد",
                        textColor = tokens.success,
                        fillColor = tokens.successSoftBg,
                        borderColor = tokens.successSoftBorder
                    )
                )
                card.addView(doneRow)
            }

            contentContainer.addView(card)
        }

        if (repo.hasPenalty()) {
            contentContainer.addView(penaltyCard("دیروز مأموریت کامل نشد؛ ۳۰ XP کسر و Streak صفر شد."))
        }
    }

    private fun handleQuestProgress(quest: com.solosystem.app.data.Quest, amount: Float) {
        val result = repo.addProgress(quest, amount)
        renderAll(animateContent = false)
        if (result != null && result.completedNow) {
            if (result.leveledUp) {
                showThemedDialog(
                    title = "ارتقای سطح!",
                    message = "تبریک! تمام مأموریت‌های روزانه کامل شدند و الان سطح ${result.newLevel} (رتبه ${repo.rank()}-RANK) هستی. امتیازهای آزاد جدید به حسابت اضافه شد.",
                    positiveText = "ادامه",
                    icon = GlassIconType.XP_STAR
                )
            } else {
                bannerController.show(
                    tokens = tokens,
                    title = "مأموریت روزانه کامل شد!",
                    message = "+${result.rewardXp} XP به تجربه تو اضافه شد",
                    icon = GlassIconType.CHECK_CIRCLE,
                    durationMs = 3600L
                )
            }
        }
    }

    // ---------- Screen 3: Player Attributes (Stats) ----------

    private fun buildStatsScreen() {
        contentContainer.addView(sectionHeader("PLAYER ATTRIBUTES", "امتیازهای آزاد را برای ارتقای توانایی‌ها خرج کن"))

        val freePts = repo.points()

        // Free Points Hero Card
        val pointsCard = GlassUi.glassCard(this, tokens, elevated = true)
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(
            GlassUi.iconContainer(
                context = this,
                iconType = GlassIconType.DIAMOND,
                iconColor = tokens.accentPrimary,
                bgColor = tokens.accentSoftBg,
                borderColor = tokens.accentSoftBorder,
                boxSizeDp = 44,
                iconSizeDp = 22
            ).apply {
                layoutParams = LinearLayout.LayoutParams(GlassUi.dp(context, 44), GlassUi.dp(context, 44)).apply {
                    marginEnd = GlassUi.dp(context, 14)
                }
            }
        )
        val ptsCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        ptsCol.addView(tv("امتیازهای آزاد", 12f, tokens.textMuted, bold = true))
        ptsCol.addView(tv("$freePts PTS", 28f, tokens.accentPrimary, bold = true))
        topRow.addView(ptsCol)
        pointsCard.addView(topRow)

        if (freePts == 0) {
            pointsCard.addView(
                tv(
                    "با تکمیل مأموریت‌های روزانه و ارتقای سطح، در هر سطح ۳ امتیاز آزاد دریافت می‌کنی.",
                    12f,
                    tokens.textSecondary
                ).apply {
                    setPadding(0, GlassUi.dp(context, 10), 0, 0)
                }
            )
        }
        contentContainer.addView(pointsCard)

        // Attribute Cards
        val maxStat = repo.attributes.maxOf { repo.statValue(it.key) }.coerceAtLeast(20)
        for (attr in repo.attributes) {
            val value = repo.statValue(attr.key)
            val card = GlassUi.glassCard(this, tokens)

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val labelCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            labelCol.addView(tv(attr.titleFa, 15.5f, tokens.textPrimary, bold = true))
            labelCol.addView(tv(attr.code, 11f, tokens.textEyebrow, bold = true))
            row.addView(labelCol)

            row.addView(
                tv(value.toString(), 24f, tokens.accentPrimary, bold = true).apply {
                    setPadding(GlassUi.dp(context, 12), 0, GlassUi.dp(context, 12), 0)
                }
            )

            if (freePts > 0) {
                row.addView(
                    GlassUi.glassButton(
                        context = this,
                        tokens = tokens,
                        label = "+1",
                        style = ButtonStyle.PRIMARY,
                        minHeightDp = 40
                    ) {
                        if (repo.addStat(attr.key)) {
                            renderAll(animateContent = false)
                        }
                    },
                    LinearLayout.LayoutParams(
                        GlassUi.dp(this, 68),
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }
            card.addView(row)

            card.addView(
                progressBar(value.toFloat() / maxStat.toFloat(), isSuccess = false, heightDp = 6).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        GlassUi.dp(context, 6)
                    ).apply {
                        topMargin = GlassUi.dp(context, 12)
                    }
                }
            )
            contentContainer.addView(card)
        }
    }

    // ---------- Screen 4: Settings (Theme Switcher + Visual Performance + Updater) ----------


    // ---------- Screen: AI Coach (Gemini via Cloudflare Worker) ----------

    private fun fmtNum(v: Float): String =
        if (v % 1f == 0f) v.toInt().toString() else String.format(java.util.Locale.US, "%.1f", v)

    private fun coachSystemPrompt(): String {
        val stats = repo.attributes.joinToString("، ") { "${it.titleFa}(${it.code})=${repo.statValue(it.key)}" }
        val quests = repo.quests().joinToString("؛ ") {
            "${it.title}: ${fmtNum(repo.questProgress(it.key))} از ${fmtNum(it.target)} ${it.unit}"
        }
        return "تو «سیستم» و مربی تناسب اندام بازیکن در یک برنامه‌ی الهام‌گرفته از Solo Leveling هستی. " +
            "همیشه فارسی، کوتاه، مشخص و انگیزشی جواب بده و لحنت کمی شبیه سیستم بازی باشه. " +
            "فقط درباره‌ی ورزش، تمرین، تغذیه‌ی عمومی، ریکاوری و انگیزه کمک کن. " +
            "مشاوره‌ی پزشکی نده؛ اگه کسی از درد شدید، سرگیجه یا آسیب گفت، بگو تمرین رو قطع کنه و به پزشک مراجعه کنه. " +
            "اطلاعات بازیکن: سطح ${repo.level()}، رتبه ${repo.rank()}، XP ${repo.xp()}/${repo.xpNeeded()}، " +
            "روزهای پشت سر هم ${repo.streak()}. ویژگی‌ها: $stats. مأموریت امروز: $quests."
    }

    private fun styledEdit(hint: String, initial: String, secret: Boolean = false): EditText {
        return EditText(this).apply {
            setText(initial)
            this.hint = hint
            textSize = 14f
            setTextColor(tokens.textPrimary)
            setHintTextColor(tokens.textMuted)
            setSingleLine(true)
            textDirection = View.TEXT_DIRECTION_LTR
            inputType = if (secret) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            val pad = GlassUi.dp(context, 12)
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(tokens.badgeFill)
                cornerRadius = GlassUi.dpF(context, 12f)
                setStroke(maxOf(1, GlassUi.dp(context, 1)), tokens.badgeBorder)
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = GlassUi.dp(context, 8) }
        }
    }

    private fun buildCoachConfigCard() {
        contentContainer.addView(sectionHeader("CONNECTION", "آدرس Worker کلودفلر و توکن برنامه (کلید Gemini فقط داخل Worker می‌مونه)"))
        val card = GlassUi.glassCard(this, tokens)
        val url = styledEdit("https://your-worker.example.com", coachCfg.workerUrl)
        val token = styledEdit("APP_TOKEN", coachCfg.token, secret = true)
        val model = styledEdit("gemini-2.5-flash", coachCfg.model)
        card.addView(tv("آدرس Worker", 12f, tokens.textSecondary))
        card.addView(url)
        card.addView(tv("توکن برنامه", 12f, tokens.textSecondary))
        card.addView(token)
        card.addView(tv("نام مدل", 12f, tokens.textSecondary))
        card.addView(model)
        card.addView(GlassUi.glassButton(this, tokens, "ذخیره", ButtonStyle.PRIMARY) {
            coachCfg.workerUrl = url.text.toString()
            coachCfg.token = token.text.toString()
            coachCfg.model = model.text.toString()
            showCoachConfig = false
            renderActiveScreen(false)
        })
        contentContainer.addView(card)
    }

    private fun coachBubble(msg: ChatMsg): TextView {
        val user = msg.fromUser
        return TextView(this).apply {
            text = msg.text
            textSize = 14f
            setTextIsSelectable(true)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            setTextColor(if (user) tokens.textOnAccent else tokens.textPrimary)
            val pad = GlassUi.dp(context, 12)
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(if (user) tokens.accentPrimary else tokens.badgeFill)
                cornerRadius = GlassUi.dpF(context, 14f)
                if (!user) setStroke(maxOf(1, GlassUi.dp(context, 1)), tokens.badgeBorder)
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = if (user) Gravity.START else Gravity.END
                bottomMargin = GlassUi.dp(context, 8)
                marginStart = GlassUi.dp(context, if (user) 0 else 28)
                marginEnd = GlassUi.dp(context, if (user) 28 else 0)
            }
        }
    }

    private fun sendCoachMessage(text: String, list: LinearLayout) {
        val clean = text.trim()
        if (clean.isEmpty() || coachBusy) return
        coachBusy = true
        val mine = ChatMsg(true, clean)
        coachMessages.add(mine)
        coachCfg.saveMessages(coachMessages)
        list.addView(coachBubble(mine))
        val typing = coachBubble(ChatMsg(false, "در حال فکر کردن..."))
        list.addView(typing)
        scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }

        GeminiClient.ask(coachCfg, coachSystemPrompt(), coachMessages.toList()) { reply, error ->
            coachBusy = false
            list.removeView(typing)
            if (reply != null) {
                val m = ChatMsg(false, reply)
                coachMessages.add(m)
                coachCfg.saveMessages(coachMessages)
                list.addView(coachBubble(m))
                scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
            } else if (!isFinishing) {
                bannerController.show(
                    tokens = tokens,
                    title = "خطا در مربی",
                    message = error ?: "نامشخص",
                    icon = GlassIconType.WARNING,
                    isWarning = true
                )
            }
        }
    }

    private fun buildCoachScreen() {
        contentContainer.addView(sectionHeader("AI COACH", "مربی هوشمند Gemini؛ برنامه‌ی تمرین، نکته و انگیزه"))

        if (!coachCfg.isReady() || showCoachConfig) {
            buildCoachConfigCard()
            if (!coachCfg.isReady()) return
        }

        val card = GlassUi.glassCard(this, tokens)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (coachMessages.isEmpty()) {
            list.addView(coachBubble(ChatMsg(false, "سلام بازیکن! من مربی سیستم هستم. درباره‌ی تمرین امروز، برنامه یا ریکاوری هر چی می‌خوای بپرس.")))
        } else {
            for (m in coachMessages) list.addView(coachBubble(m))
        }
        card.addView(list)

        val chips = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val quick = listOf("برنامه تمرین امروز" to "با توجه به سطح و مأموریت امروزم یه برنامه‌ی تمرین کوتاه بده",
            "نکته برای رشد" to "چطور سریع‌تر قوی بشم؟ ۳ نکته‌ی کاربردی بگو")
        for ((label, q) in quick) {
            chips.addView(
                GlassUi.glassButton(this, tokens, label, ButtonStyle.SECONDARY, minHeightDp = 38) {
                    sendCoachMessage(q, list)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = GlassUi.dp(this@MainActivity, 3)
                    marginEnd = GlassUi.dp(this@MainActivity, 3)
                }
            )
        }
        card.addView(chips)

        val input = EditText(this).apply {
            hint = "سوالت رو بنویس..."
            textSize = 14f
            setTextColor(tokens.textPrimary)
            setHintTextColor(tokens.textMuted)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            maxLines = 4
            val pad = GlassUi.dp(context, 12)
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(tokens.badgeFill)
                cornerRadius = GlassUi.dpF(context, 12f)
                setStroke(maxOf(1, GlassUi.dp(context, 1)), tokens.badgeBorder)
            }
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(0, GlassUi.dp(context, 10), 0, 0)
        }
        row.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(
            GlassUi.glassButton(this, tokens, "ارسال", ButtonStyle.PRIMARY, minHeightDp = 44) {
                val t = input.text.toString()
                input.setText("")
                sendCoachMessage(t, list)
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = GlassUi.dp(this@MainActivity, 8)
            }
        )
        card.addView(row)
        contentContainer.addView(card)

        val tools = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        tools.addView(
            GlassUi.glassButton(this, tokens, "پاک کردن گفتگو", ButtonStyle.SECONDARY, minHeightDp = 40) {
                coachMessages.clear()
                coachCfg.saveMessages(coachMessages)
                renderActiveScreen(false)
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = GlassUi.dp(this@MainActivity, 4)
            }
        )
        tools.addView(
            GlassUi.glassButton(this, tokens, "تنظیمات اتصال", ButtonStyle.SECONDARY, minHeightDp = 40) {
                showCoachConfig = !showCoachConfig
                renderActiveScreen(false)
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = GlassUi.dp(this@MainActivity, 4)
            }
        )
        contentContainer.addView(tools)
    }

    private fun buildSettingsScreen() {
        // 1. Dedicated Theme Selection Section
        contentContainer.addView(sectionHeader("APPEARANCE & THEMES", "تم ظاهری برنامه را انتخاب کن (اعمال فوری بدون ریستارت)"))

        for (themeId in AppThemeId.entries) {
            val previewCard = ThemePreviewCardFactory.create(
                context = this,
                activeTokens = tokens,
                themeId = themeId,
                isSelected = themeId == currentThemeId,
                onSelect = { chosen -> switchTheme(chosen) }
            )
            contentContainer.addView(previewCard)
        }

        // 2. Visual Effects & Performance Control
        contentContainer.addView(sectionHeader("PERFORMANCE", "بهینه‌سازی جلوه‌های بصری"))
        val perfCard = GlassUi.glassCard(this, tokens)
        val perfRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            setOnClickListener { toggleAmbientEffects() }
        }
        val perfTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        perfTextCol.addView(tv("افکت‌های نورپردازی و ستاره‌ها", 14f, tokens.textPrimary, bold = true))
        perfTextCol.addView(
            tv(
                "غیرفعال کردن در گوشی‌های ضعیف‌تر مصرف باتری را کاهش می‌دهد",
                11.5f,
                tokens.textSecondary
            ).apply {
                setPadding(0, GlassUi.dp(context, 3), 0, 0)
            }
        )
        perfRow.addView(perfTextCol)

        perfRow.addView(
            GlassUi.pillBadge(
                context = this,
                text = if (ambientEffectsEnabled) "فعال" else "خاموش",
                textColor = if (ambientEffectsEnabled) tokens.textOnAccent else tokens.textMuted,
                fillColor = if (ambientEffectsEnabled) tokens.accentPrimary else tokens.badgeFill,
                borderColor = if (ambientEffectsEnabled) tokens.accentSoftBorder else tokens.badgeBorder
            ).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = GlassUi.dp(context, 10)
                }
            }
        )
        perfCard.addView(perfRow)
        contentContainer.addView(perfCard)

        // 3. System Update Section (Preserved GitHub Updater)
        contentContainer.addView(sectionHeader("SYSTEM UPDATE", "مدیریت نسخه و بروزرسانی خودکار"))
        val updateCard = GlassUi.glassCard(this, tokens)

        val verRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, GlassUi.dp(context, 12))
        }
        verRow.addView(
            GlassUi.iconContainer(
                context = this,
                iconType = GlassIconType.UPDATE,
                iconColor = tokens.accentPrimary,
                bgColor = tokens.accentSoftBg,
                borderColor = tokens.accentSoftBorder,
                boxSizeDp = 38,
                iconSizeDp = 19
            ).apply {
                layoutParams = LinearLayout.LayoutParams(GlassUi.dp(context, 38), GlassUi.dp(context, 38)).apply {
                    marginEnd = GlassUi.dp(context, 12)
                }
            }
        )
        val verCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        verCol.addView(tv("نسخه فعلی ${BuildConfig.VERSION_NAME}", 14.5f, tokens.textPrimary, bold = true))
        val statusLabel = tv("اتصال به GitHub Releases برای بررسی نسخه جدید", 11.5f, tokens.textSecondary)
        updateStatusLabel = statusLabel
        verCol.addView(statusLabel)
        verRow.addView(verCol)
        updateCard.addView(verRow)

        val dlBar = progressBar(0f, isSuccess = false, heightDp = 7).apply {
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                GlassUi.dp(context, 7)
            ).apply {
                bottomMargin = GlassUi.dp(context, 12)
            }
        }
        updateProgressBar = dlBar
        updateCard.addView(dlBar)

        val checkBtn = GlassUi.glassButton(
            context = this,
            tokens = tokens,
            label = currentUpdateStatus,
            style = ButtonStyle.PRIMARY,
            icon = GlassIconType.UPDATE,
            minHeightDp = 48
        ) {
            updater.checkUpdate()
        }
        updateButtonView = checkBtn
        updateCard.addView(
            checkBtn,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        contentContainer.addView(updateCard)
        syncUpdateProgressUi()

        // 4. Footer Identity
        contentContainer.addView(
            tv("SOLO SYSTEM  •  KEEP MOVING FORWARD", 10f, tokens.textMuted, bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(0, GlassUi.dp(context, 14), 0, GlassUi.dp(context, 8))
            }
        )
    }

    private fun syncUpdateProgressUi() {
        val pct = currentDownloadPct
        val bar = updateProgressBar ?: return
        val label = updateStatusLabel ?: return
        if (pct != null) {
            bar.visibility = View.VISIBLE
            bar.setProgressFraction(pct / 100f)
            label.text = "در حال دریافت بسته بروزرسانی ($pct%)"
        } else {
            bar.visibility = View.GONE
            label.text = "اتصال به GitHub Releases برای بررسی نسخه جدید"
        }
    }

    // ---------- Shared UI Helpers ----------

    private fun tv(text: String, sizeSp: Float, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = sizeSp
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    private fun sectionHeader(eyebrow: String, subtitle: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                GlassUi.dp(context, 4),
                GlassUi.dp(context, 10),
                GlassUi.dp(context, 4),
                GlassUi.dp(context, 10)
            )
            addView(tv(eyebrow, 11f, tokens.textEyebrow, bold = true))
            if (subtitle.isNotEmpty()) {
                addView(tv(subtitle, 12.5f, tokens.textSecondary).apply {
                    setPadding(0, GlassUi.dp(context, 2), 0, 0)
                })
            }
        }
    }

    private fun metricCard(
        label: String,
        value: String,
        icon: GlassIconType,
        iconColor: Int,
        softBg: Int,
        softBorder: Int
    ): LinearLayout {
        val card = GlassUi.glassCard(this, tokens)
        val pad = GlassUi.dp(this, 14)
        card.setPadding(pad, pad, pad, pad)

        card.addView(GlassUi.iconContainer(this, icon, iconColor, softBg, softBorder, 36, 18))
        card.addView(tv(label, 10.5f, tokens.textMuted, bold = true).apply {
            setPadding(0, GlassUi.dp(context, 10), 0, GlassUi.dp(context, 2))
        })
        card.addView(tv(value, 21f, tokens.textPrimary, bold = true))
        return card
    }

    private fun addMetricRow(first: LinearLayout, second: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        row.addView(
            first,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = GlassUi.dp(this@MainActivity, 6)
                bottomMargin = GlassUi.dp(this@MainActivity, 12)
            }
        )
        row.addView(
            second,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = GlassUi.dp(this@MainActivity, 6)
                bottomMargin = GlassUi.dp(this@MainActivity, 12)
            }
        )
        contentContainer.addView(row)
    }

    private fun progressBar(fraction: Float, isSuccess: Boolean, heightDp: Int): GlassProgressBar {
        return GlassProgressBar(
            context = this,
            trackColor = tokens.progressTrack,
            fillStartColor = if (isSuccess) tokens.progressSuccessStart else tokens.progressFillStart,
            fillEndColor = if (isSuccess) tokens.progressSuccessEnd else tokens.progressFillEnd,
            initialProgress = fraction
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                GlassUi.dp(context, heightDp)
            )
        }
    }

    private fun hairlineDivider(): View {
        return View(this).apply {
            setBackgroundColor(tokens.dividerColor)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                maxOf(1, GlassUi.dp(context, 1))
            )
        }
    }

    private fun penaltyCard(message: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val pad = GlassUi.dp(context, 14)
            setPadding(pad, pad, pad, pad)
            background = GlassUi.glassSurface(
                context = context,
                fillTop = tokens.warningSoftBg,
                fillBottom = tokens.warningSoftBg,
                borderColor = tokens.warningSoftBorder,
                highlightColor = tokens.cardBorderHighlight,
                cornerDp = tokens.cardCornerDp,
                hasSpecularSheen = false
            )
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = GlassUi.dp(context, 12)
            }
        }
        card.addView(
            GlassUi.iconContainer(
                context = this,
                iconType = GlassIconType.WARNING,
                iconColor = tokens.warning,
                bgColor = tokens.warningSoftBg,
                borderColor = tokens.warningSoftBorder,
                boxSizeDp = 36,
                iconSizeDp = 18
            ).apply {
                layoutParams = LinearLayout.LayoutParams(GlassUi.dp(context, 36), GlassUi.dp(context, 36)).apply {
                    marginEnd = GlassUi.dp(context, 12)
                }
            }
        )
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        col.addView(tv("هشدار سیستم", 13.5f, tokens.warning, bold = true))
        col.addView(tv(message, 12f, tokens.textSecondary).apply {
            setPadding(0, GlassUi.dp(context, 2), 0, 0)
        })
        card.addView(col)
        return card
    }

    private fun showThemedDialog(
        title: String,
        message: String,
        positiveText: String,
        negativeText: String? = null,
        icon: GlassIconType? = null,
        isWarning: Boolean = false,
        onPositive: (() -> Unit)? = null
    ) {
        activeDialog?.dismiss()
        activeDialog = GlassUi.showGlassDialog(
            context = this,
            tokens = tokens,
            title = title,
            message = message,
            positiveText = positiveText,
            negativeText = negativeText,
            icon = icon,
            isWarning = isWarning,
            onPositive = onPositive
        )
    }
}
