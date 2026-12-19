package com.yasliks.easy_hiddify_vpn.ui.screens.settings.model

import com.yasliks.business.settings.VpnSettings

internal data class SettingsUiState(
    val settings: VpnSettings,
    val credentials: LanCredentialsState,
    val activeVlessReality: Boolean = false,
    val vpnCoreLocked: Boolean = false,
)
