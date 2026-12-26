package com.yasliks.easy_hiddify_vpn.prefs

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import com.yasliks.easy_hiddify_vpn.R

internal enum class AppTheme(
    val nightMode: Int,
    val label: Int,
) {
    SYSTEM(
        nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
        label = R.string.settings_follow_system,
    ),
    LIGHT(
        nightMode = AppCompatDelegate.MODE_NIGHT_NO,
        label = R.string.settings_theme_light,
    ),
    DARK(
        nightMode = AppCompatDelegate.MODE_NIGHT_YES,
        label = R.string.settings_theme_dark,
    );

    fun apply(context: Context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit { putString(THEME, name) }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    companion object {
        private const val PREFERENCES = "app_appearance"
        private const val THEME = "theme"

        fun read(context: Context): AppTheme {
            val name = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(THEME, null)
            return entries.firstOrNull { it.name == name } ?: SYSTEM
        }
    }
}
