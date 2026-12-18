package com.solosystem.app.theme

import android.graphics.Color

data class AppThemeTokens(
    val id: AppThemeId,
    val isLightStatusBar: Boolean,
    val isLightNavBar: Boolean,
    val hasStars: Boolean,
    val hasAmbientOrbs: Boolean,
    val hasSpecularSheen: Boolean,

    // Canvas & System Bars
    val windowBg: Int,
    val bgGradientTop: Int,
    val bgGradientMid: Int,
    val bgGradientBottom: Int,
    val statusBarColor: Int,
    val navBarColor: Int,

    // Ambient atmosphere
    val orbPrimary: Int,
    val orbSecondary: Int,
    val orbTertiary: Int,
    val starPrimary: Int,
    val starAccent: Int,

    // Glass Surfaces
    val cardFillTop: Int,
    val cardFillBottom: Int,
    val cardElevatedFillTop: Int,
    val cardElevatedFillBottom: Int,
    val cardBorder: Int,
    val cardBorderHighlight: Int,
    val cardShadowColor: Int,
    val dialogFillTop: Int,
    val dialogFillBottom: Int,
    val dialogBorder: Int,

    // Navigation & Top Bar
    val topBarFill: Int,
    val topBarBorder: Int,
    val navDockFillTop: Int,
    val navDockFillBottom: Int,
    val navDockBorder: Int,
    val navActiveFillStart: Int,
    val navActiveFillEnd: Int,
    val navActiveBorder: Int,
    val navActiveIconText: Int,
    val navInactiveIconText: Int,

    // Typography
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val textOnAccent: Int,
    val textEyebrow: Int,

    // Semantic Accents
    val accentPrimary: Int,
    val accentSecondary: Int,
    val accentSoftBg: Int,
    val accentSoftBorder: Int,
    val success: Int,
    val successSoftBg: Int,
    val successSoftBorder: Int,
    val warning: Int,
    val warningSoftBg: Int,
    val warningSoftBorder: Int,
    val streakColor: Int,

    // Interactive Controls
    val buttonPrimaryStart: Int,
    val buttonPrimaryEnd: Int,
    val buttonPrimaryBorder: Int,
    val buttonSuccessStart: Int,
    val buttonSuccessEnd: Int,
    val buttonSuccessBorder: Int,
    val buttonSecondaryFill: Int,
    val buttonSecondaryBorder: Int,
    val buttonSecondaryText: Int,
    val rippleColor: Int,

    // Progress & Dividers
    val progressTrack: Int,
    val progressFillStart: Int,
    val progressFillEnd: Int,
    val progressSuccessStart: Int,
    val progressSuccessEnd: Int,
    val badgeFill: Int,
    val badgeBorder: Int,
    val dividerColor: Int,

    // Geometry
    val cardCornerDp: Float,
    val heroCornerDp: Float,
    val buttonCornerDp: Float,
    val dockCornerDp: Float,
    val cardElevationDp: Float
)

object ThemeCatalog {

    private fun c(hex: String): Int = Color.parseColor(hex)

    val pureGlass: AppThemeTokens = AppThemeTokens(
        id = AppThemeId.PURE_GLASS,
        isLightStatusBar = true,
        isLightNavBar = true,
        hasStars = false,
        hasAmbientOrbs = true,
        hasSpecularSheen = true,

        // Bright architectural frosted glass canvas
        windowBg = c("#EDF2F8"),
        bgGradientTop = c("#F4F7FB"),
        bgGradientMid = c("#EAF0F7"),
        bgGradientBottom = c("#E0E8F2"),
        statusBarColor = c("#F4F7FB"),
        navBarColor = c("#E0E8F2"),

        // Very soft, neutral frost reflections (minimal color noise)
        orbPrimary = c("#70FFFFFF"),
        orbSecondary = c("#42CBD8EA"),
        orbTertiary = c("#30DCE8F8"),
        starPrimary = Color.TRANSPARENT,
        starAccent = Color.TRANSPARENT,

        // Frosted white glass panels
        cardFillTop = c("#D6FFFFFF"),
        cardFillBottom = c("#A8F4F8FD"),
        cardElevatedFillTop = c("#EBFFFFFF"),
        cardElevatedFillBottom = c("#C9F6F9FE"),
        cardBorder = c("#3894A3B8"),
        cardBorderHighlight = c("#E6FFFFFF"),
        cardShadowColor = c("#1F0F172A"),
        dialogFillTop = c("#F5FFFFFF"),
        dialogFillBottom = c("#EBF1F5FA"),
        dialogBorder = c("#4D94A3B8"),

        // Top Bar & Floating Dock
        topBarFill = c("#CCFFFFFF"),
        topBarBorder = c("#3694A3B8"),
        navDockFillTop = c("#E0FFFFFF"),
        navDockFillBottom = c("#C2F1F5FA"),
        navDockBorder = c("#4094A3B8"),
        navActiveFillStart = c("#1E293B"),
        navActiveFillEnd = c("#334155"),
        navActiveBorder = c("#33FFFFFF"),
        navActiveIconText = c("#FFFFFF"),
        navInactiveIconText = c("#64748B"),

        // High-contrast crisp slate typography
        textPrimary = c("#0F172A"),
        textSecondary = c("#334155"),
        textMuted = c("#64748B"),
        textOnAccent = c("#FFFFFF"),
        textEyebrow = c("#2563EB"),

        // Restrained architectural accents
        accentPrimary = c("#2563EB"),
        accentSecondary = c("#0284C7"),
        accentSoftBg = c("#1A2563EB"),
        accentSoftBorder = c("#382563EB"),
        success = c("#059669"),
        successSoftBg = c("#18059669"),
        successSoftBorder = c("#3D059669"),
        warning = c("#DC2626"),
        warningSoftBg = c("#16DC2626"),
        warningSoftBorder = c("#3DDC2626"),
        streakColor = c("#D97706"),

        // Controls
        buttonPrimaryStart = c("#1E293B"),
        buttonPrimaryEnd = c("#0F172A"),
        buttonPrimaryBorder = c("#33FFFFFF"),
        buttonSuccessStart = c("#059669"),
        buttonSuccessEnd = c("#047857"),
        buttonSuccessBorder = c("#33FFFFFF"),
        buttonSecondaryFill = c("#B8FFFFFF"),
        buttonSecondaryBorder = c("#4594A3B8"),
        buttonSecondaryText = c("#1E293B"),
        rippleColor = c("#220F172A"),

        // Progress & Dividers
        progressTrack = c("#2694A3B8"),
        progressFillStart = c("#2563EB"),
        progressFillEnd = c("#38BDF8"),
        progressSuccessStart = c("#059669"),
        progressSuccessEnd = c("#10B981"),
        badgeFill = c("#CCFFFFFF"),
        badgeBorder = c("#4094A3B8"),
        dividerColor = c("#2464748B"),

        cardCornerDp = 20f,
        heroCornerDp = 24f,
        buttonCornerDp = 14f,
        dockCornerDp = 24f,
        cardElevationDp = 4f
    )

    val galaxyGlass: AppThemeTokens = AppThemeTokens(
        id = AppThemeId.GALAXY_GLASS,
        isLightStatusBar = false,
        isLightNavBar = false,
        hasStars = false,
        hasAmbientOrbs = true,
        hasSpecularSheen = true,

        // Futuristic Galaxy translucent sapphire & violet canvas
        windowBg = c("#09122B"),
        bgGradientTop = c("#0C193D"),
        bgGradientMid = c("#131D4B"),
        bgGradientBottom = c("#09112A"),
        statusBarColor = c("#0C193D"),
        navBarColor = c("#09112A"),

        // Soft floating atmospheric lighting (deep blue, violet, subtle cyan)
        orbPrimary = c("#523B82F6"),
        orbSecondary = c("#4A8B5CF6"),
        orbTertiary = c("#3622D3EE"),
        starPrimary = Color.TRANSPARENT,
        starAccent = Color.TRANSPARENT,

        // Layered translucent glass panels
        cardFillTop = c("#47263D73"),
        cardFillBottom = c("#3015254D"),
        cardElevatedFillTop = c("#5E2D4988"),
        cardElevatedFillBottom = c("#40192B5C"),
        cardBorder = c("#4D7DD3FC"),
        cardBorderHighlight = c("#66C4B5FD"),
        cardShadowColor = c("#4D04081A"),
        dialogFillTop = c("#EB162552"),
        dialogFillBottom = c("#EB0F193B"),
        dialogBorder = c("#667DD3FC"),

        // Top Bar & Floating Dock
        topBarFill = c("#4A1B2E61"),
        topBarBorder = c("#427DD3FC"),
        navDockFillTop = c("#CC162654"),
        navDockFillBottom = c("#D90E1A3D"),
        navDockBorder = c("#527DD3FC"),
        navActiveFillStart = c("#2563EB"),
        navActiveFillEnd = c("#7C3AED"),
        navActiveBorder = c("#66BAE6FD"),
        navActiveIconText = c("#FFFFFF"),
        navInactiveIconText = c("#94A9CC"),

        // Luminous typography
        textPrimary = c("#F8FAFC"),
        textSecondary = c("#CBD5E1"),
        textMuted = c("#90A4C4"),
        textOnAccent = c("#FFFFFF"),
        textEyebrow = c("#38BDF8"),

        // Cyan, cobalt, and violet highlights
        accentPrimary = c("#38BDF8"),
        accentSecondary = c("#A78BFA"),
        accentSoftBg = c("#2638BDF8"),
        accentSoftBorder = c("#5238BDF8"),
        success = c("#34D399"),
        successSoftBg = c("#2434D399"),
        successSoftBorder = c("#5234D399"),
        warning = c("#FB7185"),
        warningSoftBg = c("#24FB7185"),
        warningSoftBorder = c("#52FB7185"),
        streakColor = c("#FBBF24"),

        // Controls
        buttonPrimaryStart = c("#2563EB"),
        buttonPrimaryEnd = c("#6D28D9"),
        buttonPrimaryBorder = c("#59BAE6FD"),
        buttonSuccessStart = c("#0D9488"),
        buttonSuccessEnd = c("#059669"),
        buttonSuccessBorder = c("#596EE7B7"),
        buttonSecondaryFill = c("#3823396B"),
        buttonSecondaryBorder = c("#4D7DD3FC"),
        buttonSecondaryText = c("#E2E8F0"),
        rippleColor = c("#3338BDF8"),

        // Progress & Dividers
        progressTrack = c("#400B142E"),
        progressFillStart = c("#38BDF8"),
        progressFillEnd = c("#818CF8"),
        progressSuccessStart = c("#34D399"),
        progressSuccessEnd = c("#22D3EE"),
        badgeFill = c("#471E356B"),
        badgeBorder = c("#597DD3FC"),
        dividerColor = c("#2994A3B8"),

        cardCornerDp = 22f,
        heroCornerDp = 26f,
        buttonCornerDp = 15f,
        dockCornerDp = 26f,
        cardElevationDp = 6f
    )

    val midnightGalaxy: AppThemeTokens = AppThemeTokens(
        id = AppThemeId.MIDNIGHT_GALAXY,
        isLightStatusBar = false,
        isLightNavBar = false,
        hasStars = true,
        hasAmbientOrbs = true,
        hasSpecularSheen = true,

        // Almost-black deep space navy canvas
        windowBg = c("#03060E"),
        bgGradientTop = c("#040814"),
        bgGradientMid = c("#060D1F"),
        bgGradientBottom = c("#02040A"),
        statusBarColor = c("#040814"),
        navBarColor = c("#02040A"),

        // Very subtle galaxy atmosphere + restrained purple nebula
        orbPrimary = c("#280EA5E9"),
        orbSecondary = c("#1A5B21B6"),
        orbTertiary = c("#1E1D4ED8"),
        starPrimary = c("#DCEEFF"),
        starAccent = c("#7DD3FC"),

        // Deep black-navy glass panels with fine glowing blue borders
        cardFillTop = c("#BF091326"),
        cardFillBottom = c("#A6050A17"),
        cardElevatedFillTop = c("#D60C1932"),
        cardElevatedFillBottom = c("#BF060C1C"),
        cardBorder = c("#4738BDF8"),
        cardBorderHighlight = c("#6B7DD3FC"),
        cardShadowColor = c("#80000000"),
        dialogFillTop = c("#F2081022"),
        dialogFillBottom = c("#F2040814"),
        dialogBorder = c("#6638BDF8"),

        // Top Bar & Floating Dock
        topBarFill = c("#B8070F20"),
        topBarBorder = c("#4038BDF8"),
        navDockFillTop = c("#DB081226"),
        navDockFillBottom = c("#E6040915"),
        navDockBorder = c("#5238BDF8"),
        navActiveFillStart = c("#0284C7"),
        navActiveFillEnd = c("#1D4ED8"),
        navActiveBorder = c("#737DD3FC"),
        navActiveIconText = c("#F0F9FF"),
        navInactiveIconText = c("#647E9E"),

        // Subtle white & ice-blue typography
        textPrimary = c("#EBF3FF"),
        textSecondary = c("#A4BDD9"),
        textMuted = c("#647E9E"),
        textOnAccent = c("#FFFFFF"),
        textEyebrow = c("#7DD3FC"),

        // Electric blue & ice-blue accents
        accentPrimary = c("#0EA5E9"),
        accentSecondary = c("#7DD3FC"),
        accentSoftBg = c("#200EA5E9"),
        accentSoftBorder = c("#5238BDF8"),
        success = c("#10B981"),
        successSoftBg = c("#1E10B981"),
        successSoftBorder = c("#4D34D399"),
        warning = c("#F43F5E"),
        warningSoftBg = c("#20F43F5E"),
        warningSoftBorder = c("#52FB7185"),
        streakColor = c("#F59E0B"),

        // Controls
        buttonPrimaryStart = c("#0369A1"),
        buttonPrimaryEnd = c("#1E40AF"),
        buttonPrimaryBorder = c("#667DD3FC"),
        buttonSuccessStart = c("#047857"),
        buttonSuccessEnd = c("#065F46"),
        buttonSuccessBorder = c("#5234D399"),
        buttonSecondaryFill = c("#B80A152B"),
        buttonSecondaryBorder = c("#4738BDF8"),
        buttonSecondaryText = c("#D4E6FA"),
        rippleColor = c("#337DD3FC"),

        // Progress & Dividers
        progressTrack = c("#80030814"),
        progressFillStart = c("#0EA5E9"),
        progressFillEnd = c("#7DD3FC"),
        progressSuccessStart = c("#10B981"),
        progressSuccessEnd = c("#34D399"),
        badgeFill = c("#B80B1830"),
        badgeBorder = c("#5938BDF8"),
        dividerColor = c("#2638BDF8"),

        cardCornerDp = 20f,
        heroCornerDp = 24f,
        buttonCornerDp = 14f,
        dockCornerDp = 24f,
        cardElevationDp = 8f
    )

    fun get(id: AppThemeId): AppThemeTokens = when (id) {
        AppThemeId.PURE_GLASS -> pureGlass
        AppThemeId.GALAXY_GLASS -> galaxyGlass
        AppThemeId.MIDNIGHT_GALAXY -> midnightGalaxy
    }
}
