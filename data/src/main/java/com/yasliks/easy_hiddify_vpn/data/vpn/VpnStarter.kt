package com.yasliks.easy_hiddify_vpn.data.vpn

import androidx.datastore.core.DataStore
import com.yas.database.repo.ServerRepo
import com.yasliks.business.apps.AppSelectionGate
import com.yasliks.business.apps.AppRoutingMode
import com.yasliks.business.settings.DnsSettings
import com.yasliks.business.settings.DnsStrategy
import com.yasliks.business.settings.TunnelIpMode
import com.yasliks.business.settings.VpnCore
import com.yasliks.business.vpn.StartVpnResult
import com.yasliks.database.data.SettingsData
import com.yasliks.easy_hiddify_vpn.data.apps.InstalledAppsSync
import com.yasliks.easy_hiddify_vpn.data.apps.routingMode
import com.yasliks.hiddify_library_lib.EasyHiddify
import com.yasliks.hiddify_library_lib.model.AppRoutingMode as SdkAppRoutingMode
import com.yasliks.hiddify_library_lib.model.BalancerStrategy
import com.yasliks.hiddify_library_lib.model.VpnConnectionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single entry point for starting the VPN.
 *
 * Every caller (main screen, quick settings tile, widget, quick connect) must use
 * this class so that server selection, selected apps and disconnect text are
 * resolved in one place.
 */
@Singleton
internal class VpnStarter @Inject constructor(
    private val hiddify: EasyHiddify,
    private val serverRepo: ServerRepo,
    private val installedApps: InstalledAppsSync,
    private val selectionGate: AppSelectionGate,
    private val settings: DataStore<SettingsData>,
    private val core: VpnCorePreference,
    private val singBox: SingBoxConnection,
) {
    private val startLock = Mutex()

    fun setCore(value: VpnCore) {
        if (!startLock.tryLock()) return
        try {
            val phase = hiddify.state.connectionState.value
            if (singBox.active || hiddify.state.connected.value ||
                phase == VpnConnectionState.CONNECTED || phase.isTransitioning
            ) return
            core.set(core = value)
        } finally {
            startLock.unlock()
        }
    }

    suspend fun startAutomatically(disconnectText: String): StartVpnResult? {
        if (!settings.data.first().autoStartVpn || hiddify.state.connected.value || singBox.active) return null
        return startLastServer(disconnectText = disconnectText)
    }

    /**
     * Starts the VPN with the given server config.
     */
    suspend fun startServer(
        config: String,
        serverName: String,
        serverId: Int,
        disconnectText: String,
        allowSubscriptionAuto: Boolean = true,
    ): StartVpnResult {
        if (!startLock.tryLock()) return StartVpnResult.Busy
        try {
            return selectionGate.withStableSelection {
                if (hiddify.state.connectionState.value.isTransitioning) return@withStableSelection StartVpnResult.Busy
                val stored = settings.data.first()
                val useSingBox = core.core.value.isSingBox
                if (singBox.active || useSingBox && hiddify.state.connected.value) {
                    return@withStableSelection StartVpnResult.Busy
                }
                val proxyOnly = !useSingBox && hiddify.settings.proxyOnly.value
                if (proxyOnly && config.trimStart().startsWith(char = '{')) {
                    return@withStableSelection StartVpnResult.ProxyModeRequiresServerLink
                }
                val mode = if (proxyOnly) AppRoutingMode.ALL else stored.routingMode()
                val selectedPackages = when (mode) {
                    AppRoutingMode.ALL -> emptyList()
                    AppRoutingMode.ONLY_SELECTED -> installedApps.selectedPackages()
                    AppRoutingMode.BYPASS_SELECTED -> stored.bypassedAppPackagesList
                }
                if (mode == AppRoutingMode.ONLY_SELECTED && selectedPackages.isEmpty()) {
                    return@withStableSelection StartVpnResult.NoSelectedApps
                }
                try {
                    withContext(context = Dispatchers.IO) {
                        if (hiddify.state.connectionState.value.isTransitioning) {
                            return@withContext StartVpnResult.Busy
                        }
                        if (useSingBox) {
                            return@withContext singBox.start(
                                config = config,
                                serverName = serverName,
                                serverId = serverId,
                                mode = mode,
                                packages = selectedPackages,
                                mtu = hiddify.settings.mtu.value,
                                ipMode = TunnelIpMode.valueOf(hiddify.settings.tunnelIpMode.value.name),
                                fakeIp = hiddify.settings.enableFakeIp.value,
                                routing = hiddify.settings.toSingBoxRoutingOptions(),
                                dns = hiddify.settings.dnsOptions.value.let { options ->
                                    DnsSettings(
                                        remote = options.remote,
                                        direct = options.direct,
                                        remoteStrategy = DnsStrategy.valueOf(options.remoteStrategy.name),
                                        directStrategy = DnsStrategy.valueOf(options.directStrategy.name),
                                    )
                                },
                            )
                        }
                        val subscriptionUrl = if (allowSubscriptionAuto && !stored.disableSubscriptionAutoConnect &&
                            !config.trimStart().startsWith(char = '{')
                        ) {
                            serverRepo.getServer(id = serverId)?.subscriptionUrl
                        } else {
                            null
                        }
                        hiddify.startVpnWithSubscriptionRouting(
                            configStr = config,
                            serverName = serverName,
                            serverId = serverId,
                            appsList = selectedPackages,
                            appRoutingMode = when (mode) {
                                AppRoutingMode.ALL -> SdkAppRoutingMode.ALL
                                AppRoutingMode.ONLY_SELECTED -> SdkAppRoutingMode.ONLY_SELECTED
                                AppRoutingMode.BYPASS_SELECTED -> SdkAppRoutingMode.BYPASS_SELECTED
                            },
                            disconnectText = disconnectText,
                            alternativeConfigs = if (subscriptionUrl.isNullOrBlank()) {
                                emptyList()
                            } else {
                                serverRepo.getBySource(subscriptionUrl = subscriptionUrl)
                                    .filterNot { it.id == serverId }
                                    .map { it.config }
                            },
                            balancerStrategy = if (stored.subscriptionRoundRobin) {
                                BalancerStrategy.entries.firstOrNull { it.name == stored.balancerStrategy.name }
                                    ?: BalancerStrategy.ROUND_ROBIN
                            } else {
                                null
                            },
                        )
                        StartVpnResult.Requested
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: RuntimeException) {
                    StartVpnResult.Failed
                }
            }
        } finally {
            startLock.unlock()
        }
    }

    fun stopVpn() {
        try {
            if (singBox.active) singBox.stop() else hiddify.stopVpn()
        } catch (_: RuntimeException) {
            // The SDK publishes a failed state before propagating a dispatch failure.
        }
    }

    /**
     * Starts the VPN with the last used server, falling back to the first saved one.
     */
    suspend fun startLastServer(disconnectText: String): StartVpnResult {
        val lastSuccessful = if (core.core.value.isSingBox) null else hiddify.state.getLastSuccessfulServerId()
            ?.let { serverRepo.getServer(id = it) }
        val server = lastSuccessful
            ?: serverRepo.getServer(id = settings.data.first().lastServerId)
            ?: serverRepo.getFirstServer()
            ?: return StartVpnResult.NoServers

        return startServer(
            config = server.config,
            serverName = server.name,
            serverId = server.id,
            disconnectText = disconnectText,
        )
    }
}
