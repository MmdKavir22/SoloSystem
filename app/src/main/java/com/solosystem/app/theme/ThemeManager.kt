package com.solosystem.app.theme

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.view.Window
import androidx.core.view.WindowCompat

/**
 * Manages active theme selection, persistent storage (isolated from game data),
 * ambient effects preference, and system bar contrast updates.
 */
object ThemeManager {

    private const val PREFS_NAME = "solo_ui_prefs"
    private const val KEY_THEME_ID = "selected_theme"
    private const val KEY_AMBIENT_EFFECTS = "ambient_effects_enabled"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getThemeId(context: Context): AppThemeId {
        val saved = prefs(context).getString(KEY_THEME_ID, null)
        return AppThemeId.fromKey(saved)
    }

    fun getTokens(context: Context): AppThemeTokens =
        ThemeCatalog.get(getThemeId(context))

    fun setTheme(context: Context, themeId: AppThemeId) {
        prefs(context).edit().putString(KEY_THEME_ID, themeId.storageKey).apply()
    }

    fun isAmbientEffectsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AMBIENT_EFFECTS, true)

    fun setAmbientEffectsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AMBIENT_EFFECTS, enabled).apply()
    }

    fun applySystemBars(window: Window, tokens: AppThemeTokens) {
        @Suppress("DEPRECATION")
        window.statusBarColor = tokens.statusBarColor
        @Suppress("DEPRECATION")
        window.navigationBarColor = tokens.navBarColor
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = tokens.isLightStatusBar
        controller.isAppearanceLightNavigationBars = tokens.isLightNavBar
    }
}
