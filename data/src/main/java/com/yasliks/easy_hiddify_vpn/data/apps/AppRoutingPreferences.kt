package com.yasliks.easy_hiddify_vpn.data.apps

import com.yasliks.business.apps.AppRoutingMode
import com.yasliks.database.data.SettingsData

internal fun SettingsData.routingMode(): AppRoutingMode {
    if (simpleSettingsMode) return AppRoutingMode.ONLY_SELECTED
    return when (appRoutingMode) {
        SettingsData.AppRoutingMode.ALL -> AppRoutingMode.ALL
        SettingsData.AppRoutingMode.BYPASS_SELECTED -> AppRoutingMode.BYPASS_SELECTED
        SettingsData.AppRoutingMode.ONLY_SELECTED, SettingsData.AppRoutingMode.UNRECOGNIZED -> AppRoutingMode.ONLY_SELECTED
    }
}

internal fun AppRoutingMode.toStoredMode(): SettingsData.AppRoutingMode = when (this) {
    AppRoutingMode.ALL -> SettingsData.AppRoutingMode.ALL
    AppRoutingMode.ONLY_SELECTED -> SettingsData.AppRoutingMode.ONLY_SELECTED
    AppRoutingMode.BYPASS_SELECTED -> SettingsData.AppRoutingMode.BYPASS_SELECTED
}
