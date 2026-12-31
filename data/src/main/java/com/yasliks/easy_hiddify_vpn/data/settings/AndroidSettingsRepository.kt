package com.yasliks.easy_hiddify_vpn.data.settings

import com.yasliks.business.settings.PingSettings

import com.yasliks.business.settings.SingBoxTuning

import androidx.datastore.core.DataStore
import com.yasliks.business.settings.DnsSettings
import com.yasliks.business.settings.DefaultProxyMode
import com.yasliks.business.settings.BalancerStrategy
import com.yasliks.business.settings.TunnelIpMode
import com.yasliks.business.settings.TunStack
import com.yasliks.business.settings.ProxyOptions
import com.yasliks.business.settings.ServiceMode
import com.yasliks.business.settings.FragmentPackets
import com.yasliks.business.settings.TlsFragmentation
import com.yasliks.business.settings.TlsPadding
import com.yasliks.business.settings.DnsStrategy
import com.yasliks.business.settings.LanCredentials
import com.yasliks.business.settings.SettingsRepository
import com.yasliks.business.settings.VpnSettings
import com.yasliks.business.settings.VpnCore
import com.yasliks.easy_hiddify_vpn.data.vpn.VpnCorePreference
import com.yasliks.easy_hiddify_vpn.data.vpn.VpnStarter
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.database.data.SettingsData
import com.yasliks.hiddify_library_lib.EasyHiddify
import com.yasliks.hiddify_library_lib.model.DnsOptions
import com.yasliks.hiddify_library_lib.model.TunnelIpMode as SdkTunnelIpMode
import com.yasliks.hiddify_library_lib.model.TunStack as SdkTunStack
import com.yasliks.hiddify_library_lib.model.ProxyOptions as SdkProxyOptions
import com.yasliks.hiddify_library_lib.model.TlsFragmentation as SdkTlsFragmentation
import com.yasliks.hiddify_library_lib.model.TlsPadding as SdkTlsPadding
import com.yasliks.hiddify_library_lib.model.DnsStrategy as SdkDnsStrategy
import com.yasliks.hiddify_library_lib.utils.DnsEndpoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.merge
import javax.inject.Inject

internal class AndroidSettingsRepository @Inject constructor(
    private val store: DataStore<SettingsData>,
    private val corePreference: VpnCorePreference,
    private val vpnStarter: VpnStarter,
    hiddify: EasyHiddify,
) : SettingsRepository {
    private val vpn = hiddify.settings

    override val initialSettings: VpnSettings
        get() = snapshot(stored = SettingsData.getDefaultInstance())

    override val settings = combine(
        store.data,
        corePreference.core,
        merge(
            vpn.dnsOptions,
            vpn.mtu,
            vpn.tunnelIpMode,
            vpn.bypassLan,
            vpn.logLevel,
            vpn.strictRoute,
            vpn.tunStack,
            vpn.proxyOptions,
            vpn.excludedRoutes,
            vpn.proxyOnly,
            vpn.tlsFragmentation,
            vpn.mixedCaseSni,
            vpn.tlsPadding,
            vpn.enableMux,
            vpn.enableLocalProxy,
            vpn.enableAdBlock,
            vpn.customDirectDomains,
            vpn.enableFakeIp,
            vpn.resolveDestination,
        ),
    ) { stored, core, _ ->
        snapshot(stored = stored).copy(vpnCore = core)
    }

    override fun setVpnCore(core: VpnCore) = vpnStarter.setCore(value = core)

    override suspend fun setPingSettings(value: PingSettings) {
        require(value.isValid)
        store.updateData { current ->
            current.toBuilder().setPingUrl(value.url).setPingTimeoutSeconds(value.timeoutSeconds).build()
        }
    }

    override suspend fun setSwitch(
        setting: VpnSwitch,
        enabled: Boolean,
    ) {
        when (setting) {
            VpnSwitch.SIMPLE_SETTINGS_MODE -> store.updateData { current ->
                current.toBuilder().setSimpleSettingsMode(enabled).build()
            }
            VpnSwitch.AUTO_START -> store.updateData { current ->
                current.toBuilder().setAutoStartVpn(enabled).build()
            }
            VpnSwitch.PING_SERVERS_ON_CONNECT -> store.updateData { current ->
                current.toBuilder().setPingServersOnConnect(enabled).build()
            }
            VpnSwitch.BYPASS_LAN -> vpn.setBypassLan(bypass = enabled)
            VpnSwitch.STRICT_ROUTE -> vpn.setStrictRoute(enable = enabled)
            VpnSwitch.MUX -> vpn.setEnableMux(enable = enabled)
            VpnSwitch.LOCAL_PROXY -> vpn.setEnableLocalProxy(enable = enabled)
            VpnSwitch.AD_BLOCK -> vpn.setEnableAdBlock(enable = enabled)
            VpnSwitch.FAKE_IP -> vpn.setEnableFakeIp(enable = enabled)
            VpnSwitch.RESOLVE_DESTINATION -> vpn.setResolveDestination(enable = enabled)
            VpnSwitch.MIXED_CASE_SNI -> vpn.setMixedCaseSni(enabled = enabled)
        }
    }

    override suspend fun setDefaultProxyMode(mode: DefaultProxyMode) {
        store.updateData { current ->
            current.toBuilder()
                .setDisableSubscriptionAutoConnect(mode == DefaultProxyMode.SELECTED_SERVER)
                .setSubscriptionRoundRobin(mode == DefaultProxyMode.BALANCING)
                .build()
        }
    }

    override fun setTunnelIpMode(mode: TunnelIpMode) {
        vpn.setTunnelIpMode(mode = SdkTunnelIpMode.valueOf(mode.name))
    }

    override fun setTunStack(stack: TunStack) {
        vpn.setTunStack(stack = SdkTunStack.valueOf(stack.name))
    }

    override fun setProxyOptions(options: ProxyOptions) {
        vpn.setProxyOptions(options = SdkProxyOptions(
            localEnabled = options.localEnabled,
            requireLocalPassword = options.requireLocalPassword,
            localPort = options.localPort,
            lanPort = options.lanPort,
            localHttpPort = options.localHttpPort,
            lanHttpPort = options.lanHttpPort,
        ))
    }

    override fun setExcludedRoutes(value: String) {
        vpn.setExcludedRoutes(value = value)
    }

    override fun setServiceMode(mode: ServiceMode) {
        vpn.setProxyOnly(enabled = mode == ServiceMode.PROXY_ONLY)
    }

    override fun setTlsFragmentation(settings: TlsFragmentation) {
        vpn.setTlsFragmentation(settings = SdkTlsFragmentation(
            enabled = settings.enabled,
            lastWrite = settings.packets.lastWrite,
            size = settings.size,
            delayMs = settings.delayMs,
        ))
    }

    override fun setTlsPadding(settings: TlsPadding) {
        vpn.setTlsPadding(settings = SdkTlsPadding(
            enabled = settings.enabled,
            size = settings.size,
        ))
    }

    override suspend fun setBalancerStrategy(strategy: BalancerStrategy) {
        store.updateData { current ->
            current.toBuilder().setBalancerStrategy(SettingsData.BalancerStrategy.valueOf(strategy.name)).build()
        }
    }

    override fun normalizeDns(input: String): String? = DnsEndpoint.normalize(input = input)
    override fun setDns(settings: DnsSettings) {
        vpn.setDnsOptions(options = DnsOptions(
            remote = settings.remote,
            direct = settings.direct,
            remoteStrategy = SdkDnsStrategy.valueOf(settings.remoteStrategy.name),
            directStrategy = SdkDnsStrategy.valueOf(settings.directStrategy.name),
        ))
    }

    override fun setMtu(value: Int) = vpn.setMtu(mtuValue = value)
    override fun setCustomDirectDomains(value: String) = vpn.setCustomDirectDomains(domains = value)
    override fun setLogLevel(value: String) = vpn.setLogLevel(level = value)

    override suspend fun setSingBoxTuning(value: SingBoxTuning) {
        require(value.isValid)
        store.updateData { it.toBuilder().setSingBoxTuning(value.toStorage()).build() }
    }

    override suspend fun getLanCredentials(): LanCredentials {
        val entry = vpn.getLanProxyCredentials()
        return LanCredentials(
            username = entry.username,
            password = entry.password,
        )
    }

    private fun snapshot(stored: SettingsData) = VpnSettings(
        vpnCore = corePreference.core.value,
        singBoxTuning = stored.toSingBoxTuning(),
        singBoxAvailable = corePreference.singBoxAvailable,
        autoStartVpn = stored.autoStartVpn,
        pingServersOnConnect = stored.pingServersOnConnect,
        pingSettings = stored.toPingSettings(),
        simpleSettingsMode = stored.simpleSettingsMode,
        dns = vpn.dnsOptions.value.let { options ->
            DnsSettings(
                remote = options.remote,
                direct = options.direct,
                remoteStrategy = DnsStrategy.valueOf(options.remoteStrategy.name),
                directStrategy = DnsStrategy.valueOf(options.directStrategy.name),
            )
        },
        mtu = vpn.mtu.value,
        tunnelIpMode = TunnelIpMode.valueOf(vpn.tunnelIpMode.value.name),
        bypassLan = vpn.bypassLan.value,
        logLevel = vpn.logLevel.value,
        strictRoute = vpn.strictRoute.value,
        tunStack = TunStack.valueOf(vpn.tunStack.value.name),
        serviceMode = if (vpn.proxyOnly.value) ServiceMode.PROXY_ONLY else ServiceMode.VPN,
        mixedCaseSni = vpn.mixedCaseSni.value,
        tlsPadding = vpn.tlsPadding.value.let {
            TlsPadding(
                enabled = it.enabled,
                size = it.size,
            )
        },
        tlsFragmentation = vpn.tlsFragmentation.value.let {
            TlsFragmentation(
                enabled = it.enabled,
                packets = FragmentPackets.entries.first { packets -> packets.lastWrite == it.lastWrite },
                size = it.size,
                delayMs = it.delayMs,
            )
        },
        proxyOptions = vpn.proxyOptions.value.let {
            ProxyOptions(
                localEnabled = it.localEnabled,
                requireLocalPassword = it.requireLocalPassword,
                localPort = it.localPort,
                lanPort = it.lanPort,
                localHttpPort = it.localHttpPort,
                lanHttpPort = it.lanHttpPort,
            )
        },
        excludedRoutes = vpn.excludedRoutes.value,
        enableMux = vpn.enableMux.value,
        enableLocalProxy = vpn.enableLocalProxy.value,
        enableAdBlock = vpn.enableAdBlock.value,
        customDirectDomains = vpn.customDirectDomains.value,
        enableFakeIp = vpn.enableFakeIp.value,
        resolveDestination = vpn.resolveDestination.value,
        defaultProxyMode = when {
            stored.disableSubscriptionAutoConnect -> DefaultProxyMode.SELECTED_SERVER
            stored.subscriptionRoundRobin -> DefaultProxyMode.BALANCING
            else -> DefaultProxyMode.FASTEST
        },
        balancerStrategy = BalancerStrategy.entries.firstOrNull { it.name == stored.balancerStrategy.name }
            ?: BalancerStrategy.ROUND_ROBIN,
    )
}
