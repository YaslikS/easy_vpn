package com.yasliks.easy_hiddify_vpn.ui.screens.settings.model

import com.yasliks.easy_hiddify_vpn.R

internal enum class AppLanguage(
    val tag: String,
    val label: Int,
) {
    SYSTEM(tag = "", label = R.string.settings_follow_system),
    ENGLISH(tag = "en", label = R.string.settings_language_en),
    RUSSIAN(tag = "ru", label = R.string.settings_language_ru),
    FRENCH(tag = "fr", label = R.string.settings_language_fr),
    ITALIAN(tag = "it", label = R.string.settings_language_it),
    SPANISH(tag = "es", label = R.string.settings_language_es),
    CHINESE(tag = "zh", label = R.string.settings_language_zh),
}
