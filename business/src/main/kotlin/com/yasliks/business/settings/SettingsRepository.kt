package com.yasliks.business.settings

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val initialSettings: VpnSettings
    val settings: Flow<VpnSettings>

    suspend fun setSwitch(
        setting: VpnSwitch,
        enabled: Boolean,
    )

    fun normalizeDns(input: String): String?
    fun setDns(settings: DnsSettings)
    fun setTunnelIpMode(mode: TunnelIpMode)
    fun setTunStack(stack: TunStack)
    fun setProxyOptions(options: ProxyOptions)
    fun setExcludedRoutes(value: String)
    fun setServiceMode(mode: ServiceMode)
    fun setVpnCore(core: VpnCore)
    fun setTlsFragmentation(settings: TlsFragmentation)
    fun setTlsPadding(settings: TlsPadding)
    suspend fun setBalancerStrategy(strategy: BalancerStrategy)
    suspend fun setDefaultProxyMode(mode: DefaultProxyMode)
    fun setMtu(value: Int)
    fun setCustomDirectDomains(value: String)
    fun setLogLevel(value: String)
    suspend fun setSingBoxTuning(value: SingBoxTuning)
    suspend fun setPingSettings(value: PingSettings)
    suspend fun getLanCredentials(): LanCredentials
}
