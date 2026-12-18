package com.solosystem.app.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

enum class AppThemeId(
    val storageKey: String,
    val displayName: String,
    val shortDescription: String,
    val badgeLabel: String
) {
    PURE_GLASS(
        storageKey = "pure_glass",
        displayName = "Pure Glass",
        shortDescription = "شیشه‌ای مینیمال، روشن و شفاف با عمق ملایم",
        badgeLabel = "MINIMAL"
    ),
    GALAXY_GLASS(
        storageKey = "galaxy_glass",
        displayName = "Galaxy Glass",
        shortDescription = "لایه‌های شیشه‌ای آینده‌نگر با نور آبی و بنفش",
        badgeLabel = "FUTURISTIC"
    ),
    MIDNIGHT_GALAXY(
        storageKey = "midnight_galaxy",
        displayName = "Midnight Galaxy",
        shortDescription = "تیرهٔ کیهانی با درخشش آبی و ستاره‌های ظریف",
        badgeLabel = "COSMIC DARK"
    );

    companion object {
        fun fromKey(key: String?): AppThemeId =
            values().firstOrNull { it.storageKey == key } ?: GALAXY_GLASS
    }
}

data class ThemeTokens(
    val id: AppThemeId,
    // System chrome
    val useLightSystemBars: Boolean,
    val statusBarColor: Int,
    val navBarSystemColor: Int,
    // Atmospheric background
    val bgGradientTop: Int,
    val bgGradientMid: Int,
    val bgGradientBottom: Int,
    val ambientOrbPrimary: Int,
    val ambientOrbSecondary: Int,
    val ambientOrbTertiary: Int,
    val showStars: Boolean,
    val starTint: Int,
    val starAlphaScale: Float,
    // Glass surfaces
    val surfaceGlass: Int,
    val surfaceGlassElevated: Int,
    val surfaceGlassSubtle: Int,
    val surfaceNav: Int,
    val surfaceNavActive: Int,
    val surfaceDialog: Int,
    val surfaceChip: Int,
    // Borders & specular reflections
    val borderGlass: Int,
    val borderGlassStrong: Int,
    val borderNav: Int,
    val borderNavActive: Int,
    val reflectionTop: Int,
    val reflectionBottom: Int,
    val shadowTint: Int,
    val divider: Int,
    // Typography
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val textOnAccent: Int,
    // Accents & semantic colors
    val accent: Int,
    val accentSecondary: Int,
    val accentSoft: Int,
    val buttonPrimaryStart: Int,
    val buttonPrimaryEnd: Int,
    val buttonSuccessStart: Int,
    val buttonSuccessEnd: Int,
    val buttonUpdateStart: Int,
    val buttonUpdateEnd: Int,
    val buttonNeutralBg: Int,
    val buttonNeutralBorder: Int,
    val success: Int,
    val successSoft: Int,
    val warning: Int,
    val warningSoft: Int,
    val warningBorder: Int,
    val streakColor: Int,
    val xpColor: Int,
    val pointsColor: Int,
    // Progress & geometry
    val trackBg: Int,
    val cardRadiusDp: Float,
    val buttonRadiusDp: Float,
    val navRadiusDp: Float,
    val badgeRadiusDp: Float,
    val progressRadiusDp: Float,
    val strokeWidthDp: Float,
    // Ripple color
    val rippleColor: Int,
    // Transition veil color
    val transitionScrim: Int
)

object ThemeCatalog {

    val pureGlass = ThemeTokens(
        id = AppThemeId.PURE_GLASS,
        useLightSystemBars = true,
        statusBarColor = Color.TRANSPARENT,
        navBarSystemColor = Color.TRANSPARENT,
        bgGradientTop = Color.parseColor("#EEF3F8"),
        bgGradientMid = Color.parseColor("#E3EBF4"),
        bgGradientBottom = Color.parseColor("#EDF2F7"),
        ambientOrbPrimary = Color.parseColor("#30B8D0EC"),
        ambientOrbSecondary = Color.parseColor("#26D5E0F0"),
        ambientOrbTertiary = Color.parseColor("#20FFFFFF"),
        showStars = false,
        starTint = Color.TRANSPARENT,
        starAlphaScale = 0f,
        surfaceGlass = Color.parseColor("#C2FFFFFF"),
        surfaceGlassElevated = Color.parseColor("#DEFFFFFF"),
        surfaceGlassSubtle = Color.parseColor("#88F8FAFC"),
        surfaceNav = Color.parseColor("#D4FFFFFF"),
        surfaceNavActive = Color.parseColor("#221E40AF"),
        surfaceDialog = Color.parseColor("#F2F8FAFD"),
        surfaceChip = Color.parseColor("#140F172A"),
        borderGlass = Color.parseColor("#4064748B"),
        borderGlassStrong = Color.parseColor("#7064748B"),
        borderNav = Color.parseColor("#4864748B"),
        borderNavActive = Color.parseColor("#552563EB"),
        reflectionTop = Color.parseColor("#E6FFFFFF"),
        reflectionBottom = Color.parseColor("#18CBD5E1"),
        shadowTint = Color.parseColor("#180F172A"),
        divider = Color.parseColor("#1C0F172A"),
        textPrimary = Color.parseColor("#0F172A"),
        textSecondary = Color.parseColor("#334155"),
        textMuted = Color.parseColor("#64748B"),
        textOnAccent = Color.parseColor("#FFFFFF"),
        accent = Color.parseColor("#2563EB"),
        accentSecondary = Color.parseColor("#0EA5E9"),
        accentSoft = Color.parseColor("#1A2563EB"),
        buttonPrimaryStart = Color.parseColor("#2563EB"),
        buttonPrimaryEnd = Color.parseColor("#1D4ED8"),
        buttonSuccessStart = Color.parseColor("#0D9488"),
        buttonSuccessEnd = Color.parseColor("#0F766E"),
        buttonUpdateStart = Color.parseColor("#334155"),
        buttonUpdateEnd = Color.parseColor("#1E293B"),
        buttonNeutralBg = Color.parseColor("#140F172A"),
        buttonNeutralBorder = Color.parseColor("#2E334155"),
        success = Color.parseColor("#0F766E"),
        successSoft = Color.parseColor("#180D9488"),
        warning = Color.parseColor("#BE123C"),
        warningSoft = Color.parseColor("#16E11D48"),
        warningBorder = Color.parseColor("#44E11D48"),
        streakColor = Color.parseColor("#D97706"),
        xpColor = Color.parseColor("#2563EB"),
        pointsColor = Color.parseColor("#0284C7"),
        trackBg = Color.parseColor("#220F172A"),
        cardRadiusDp = 18f,
        buttonRadiusDp = 12f,
        navRadiusDp = 22f,
        badgeRadiusDp = 10f,
        progressRadiusDp = 6f,
        strokeWidthDp = 1f,
        rippleColor = Color.parseColor("#220F172A"),
        transitionScrim = Color.parseColor("#EEF3F8")
    )

    val galaxyGlass = ThemeTokens(
        id = AppThemeId.GALAXY_GLASS,
        useLightSystemBars = false,
        statusBarColor = Color.TRANSPARENT,
        navBarSystemColor = Color.TRANSPARENT,
        bgGradientTop = Color.parseColor("#0B1430"),
        bgGradientMid = Color.parseColor("#121F46"),
        bgGradientBottom = Color.parseColor("#0A132B"),
        ambientOrbPrimary = Color.parseColor("#403B82F6"),
        ambientOrbSecondary = Color.parseColor("#367C3AED"),
        ambientOrbTertiary = Color.parseColor("#2A22D3EE"),
        showStars = false,
        starTint = Color.parseColor("#CBE9FF"),
        starAlphaScale = 0f,
        surfaceGlass = Color.parseColor("#6E1B2B4E"),
        surfaceGlassElevated = Color.parseColor("#8822355F"),
        surfaceGlassSubtle = Color.parseColor("#4D142240"),
        surfaceNav = Color.parseColor("#B8142142"),
        surfaceNavActive = Color.parseColor("#4D38BDF8"),
        surfaceDialog = Color.parseColor("#E6142242"),
        surfaceChip = Color.parseColor("#267DD3FC"),
        borderGlass = Color.parseColor("#4D82B1FF"),
        borderGlassStrong = Color.parseColor("#8063C5FF"),
        borderNav = Color.parseColor("#5282B1FF"),
        borderNavActive = Color.parseColor("#885EE7FF"),
        reflectionTop = Color.parseColor("#3DD8F0FF"),
        reflectionBottom = Color.parseColor("#084F46E5"),
        shadowTint = Color.parseColor("#55020617"),
        divider = Color.parseColor("#2493C5FD"),
        textPrimary = Color.parseColor("#F4F8FF"),
        textSecondary = Color.parseColor("#C5D5EC"),
        textMuted = Color.parseColor("#8AA3C7"),
        textOnAccent = Color.parseColor("#FFFFFF"),
        accent = Color.parseColor("#38D9FF"),
        accentSecondary = Color.parseColor("#A78BFA"),
        accentSoft = Color.parseColor("#2438D9FF"),
        buttonPrimaryStart = Color.parseColor("#2563EB"),
        buttonPrimaryEnd = Color.parseColor("#6D5DF6"),
        buttonSuccessStart = Color.parseColor("#0EA58C"),
        buttonSuccessEnd = Color.parseColor("#0E7490"),
        buttonUpdateStart = Color.parseColor("#5B45D6"),
        buttonUpdateEnd = Color.parseColor("#2D5BD6"),
        buttonNeutralBg = Color.parseColor("#2482B1FF"),
        buttonNeutralBorder = Color.parseColor("#4A82B1FF"),
        success = Color.parseColor("#42E6A4"),
        successSoft = Color.parseColor("#2242E6A4"),
        warning = Color.parseColor("#FF7A8F"),
        warningSoft = Color.parseColor("#22FF5A77"),
        warningBorder = Color.parseColor("#55FF657A"),
        streakColor = Color.parseColor("#FFB45E"),
        xpColor = Color.parseColor("#6AA8FF"),
        pointsColor = Color.parseColor("#38D9FF"),
        trackBg = Color.parseColor("#380C1730"),
        cardRadiusDp = 20f,
        buttonRadiusDp = 13f,
        navRadiusDp = 24f,
        badgeRadiusDp = 11f,
        progressRadiusDp = 6f,
        strokeWidthDp = 1f,
        rippleColor = Color.parseColor("#33FFFFFF"),
        transitionScrim = Color.parseColor("#0C1633")
    )

    val midnightGalaxy = ThemeTokens(
        id = AppThemeId.MIDNIGHT_GALAXY,
        useLightSystemBars = false,
        statusBarColor = Color.TRANSPARENT,
        navBarSystemColor = Color.TRANSPARENT,
        bgGradientTop = Color.parseColor("#02050D"),
        bgGradientMid = Color.parseColor("#060D1E"),
        bgGradientBottom = Color.parseColor("#030711"),
        ambientOrbPrimary = Color.parseColor("#2B1D4ED8"),
        ambientOrbSecondary = Color.parseColor("#1C4C1D95"),
        ambientOrbTertiary = Color.parseColor("#1E0EA5E9"),
        showStars = true,
        starTint = Color.parseColor("#D8ECFF"),
        starAlphaScale = 0.85f,
        surfaceGlass = Color.parseColor("#A80A1426"),
        surfaceGlassElevated = Color.parseColor("#C20F1C33"),
        surfaceGlassSubtle = Color.parseColor("#8007101F"),
        surfaceNav = Color.parseColor("#D9081122"),
        surfaceNavActive = Color.parseColor("#3338BDF8"),
        surfaceDialog = Color.parseColor("#F00A1426"),
        surfaceChip = Color.parseColor("#1F38BDF8"),
        borderGlass = Color.parseColor("#4038A8FF"),
        borderGlassStrong = Color.parseColor("#7A38BDF8"),
        borderNav = Color.parseColor("#4238A8FF"),
        borderNavActive = Color.parseColor("#8A7DD3FC"),
        reflectionTop = Color.parseColor("#267DD3FC"),
        reflectionBottom = Color.parseColor("#08020617"),
        shadowTint = Color.parseColor("#99000000"),
        divider = Color.parseColor("#2038BDF8"),
        textPrimary = Color.parseColor("#F1F6FC"),
        textSecondary = Color.parseColor("#B9C9DE"),
        textMuted = Color.parseColor("#6E85A3"),
        textOnAccent = Color.parseColor("#FFFFFF"),
        accent = Color.parseColor("#38BDF8"),
        accentSecondary = Color.parseColor("#8B7CF6"),
        accentSoft = Color.parseColor("#1F38BDF8"),
        buttonPrimaryStart = Color.parseColor("#0B5ED7"),
        buttonPrimaryEnd = Color.parseColor("#1E88E5"),
        buttonSuccessStart = Color.parseColor("#0F766E"),
        buttonSuccessEnd = Color.parseColor("#0E9F6E"),
        buttonUpdateStart = Color.parseColor("#1E3A8A"),
        buttonUpdateEnd = Color.parseColor("#4C1D95"),
        buttonNeutralBg = Color.parseColor("#1E38BDF8"),
        buttonNeutralBorder = Color.parseColor("#3D38BDF8"),
        success = Color.parseColor("#34D399"),
        successSoft = Color.parseColor("#1E34D399"),
        warning = Color.parseColor("#FB7185"),
        warningSoft = Color.parseColor("#1EFB7185"),
        warningBorder = Color.parseColor("#4DFB7185"),
        streakColor = Color.parseColor("#FBBF24"),
        xpColor = Color.parseColor("#7DD3FC"),
        pointsColor = Color.parseColor("#38BDF8"),
        trackBg = Color.parseColor("#66040914"),
        cardRadiusDp = 18f,
        buttonRadiusDp = 12f,
        navRadiusDp = 22f,
        badgeRadiusDp = 10f,
        progressRadiusDp = 6f,
        strokeWidthDp = 1f,
        rippleColor = Color.parseColor("#2D7DD3FC"),
        transitionScrim = Color.parseColor("#030711")
    )

    fun tokensFor(id: AppThemeId): ThemeTokens = when (id) {
        AppThemeId.PURE_GLASS -> pureGlass
        AppThemeId.GALAXY_GLASS -> galaxyGlass
        AppThemeId.MIDNIGHT_GALAXY -> midnightGalaxy
    }
}

/**
 * Isolated theme persistence manager.
 * Uses its own SharedPreferences ("solo_theme") so switching themes
 * never touches or risks resetting gameplay data in "solo".
 */
class ThemeManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var currentTheme: AppThemeId = AppThemeId.fromKey(prefs.getString(KEY_THEME, AppThemeId.GALAXY_GLASS.storageKey))
        private set

    var reducedEffects: Boolean = prefs.getBoolean(KEY_REDUCED_EFFECTS, false)
        private set

    val tokens: ThemeTokens
        get() = ThemeCatalog.tokensFor(currentTheme)

    fun setTheme(themeId: AppThemeId): Boolean {
        if (currentTheme == themeId) return false
        currentTheme = themeId
        prefs.edit().putString(KEY_THEME, themeId.storageKey).apply()
        return true
    }

    fun setReducedEffects(enabled: Boolean) {
        reducedEffects = enabled
        prefs.edit().putBoolean(KEY_REDUCED_EFFECTS, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "solo_theme"
        private const val KEY_THEME = "app_theme"
        private const val KEY_REDUCED_EFFECTS = "reduced_effects"
    }
}
