package com.yasliks.easy_hiddify_vpn.ui.screens.settings.model

import com.yasliks.business.settings.SingBoxTuning

import com.yasliks.business.settings.DnsSettings
import com.yasliks.business.settings.DefaultProxyMode
import com.yasliks.business.settings.BalancerStrategy
import com.yasliks.business.settings.TunnelIpMode
import com.yasliks.business.settings.TunStack
import com.yasliks.business.settings.ProxyOptions
import com.yasliks.business.settings.ServiceMode
import com.yasliks.business.settings.TlsFragmentation
import com.yasliks.business.settings.TlsPadding
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.business.settings.VpnCore

internal sealed interface SettingsEvent {
    data class Toggle(
        val setting: VpnSwitch,
        val enabled: Boolean,
    ) : SettingsEvent

    data class ChangeDns(val value: DnsSettings) : SettingsEvent
    data class ChangeVpnCore(val core: VpnCore) : SettingsEvent
    data class ChangeTunnelIpMode(val mode: TunnelIpMode) : SettingsEvent
    data class ChangeTunStack(val stack: TunStack) : SettingsEvent
    data class ChangeProxyOptions(val options: ProxyOptions) : SettingsEvent
    data class ChangeExcludedRoutes(val value: String) : SettingsEvent
    data class ChangeServiceMode(val mode: ServiceMode) : SettingsEvent
    data class ChangeTlsFragmentation(val settings: TlsFragmentation) : SettingsEvent
    data class ChangeTlsPadding(val settings: TlsPadding) : SettingsEvent
    data class ChangeBalancerStrategy(val strategy: BalancerStrategy) : SettingsEvent
    data class ChangeSingBoxTuning(val value: SingBoxTuning) : SettingsEvent
    data class ChangePingSettings(val value: com.yasliks.business.settings.PingSettings) : SettingsEvent
    data class ChangeDefaultProxyMode(val mode: DefaultProxyMode) : SettingsEvent
    data class ChangeMtu(val value: Int) : SettingsEvent
    data class ChangeDomains(val value: String) : SettingsEvent
    data class ChangeLogLevel(val value: String) : SettingsEvent
    data object ToggleLanCredentials : SettingsEvent
}
