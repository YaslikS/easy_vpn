package com.yasliks.easy_hiddify_vpn.data.vpn

import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

import androidx.datastore.core.DataStore
import com.yas.database.repo.ServerRepo
import com.yasliks.business.apps.AppSelectionGate
import com.yasliks.business.apps.AppRoutingMode
import com.yasliks.business.servers.MeasureServerLatency
import com.yasliks.business.servers.SavedServer
import com.yasliks.business.settings.DnsSettings
import com.yasliks.business.settings.DnsStrategy
import com.yasliks.business.settings.TunnelIpMode
import com.yasliks.business.settings.VpnCore
import com.yasliks.business.subscriptions.domain.SubscriptionTitle
import com.yasliks.business.vpn.StartVpnResult
import com.yasliks.database.data.SettingsData
import com.yasliks.easy_hiddify_vpn.data.apps.InstalledAppsSync
import com.yasliks.easy_hiddify_vpn.data.apps.routingMode
import com.yasliks.hiddify_library_lib.EasyHiddify
import com.yasliks.hiddify_library_lib.model.AppRoutingMode as SdkAppRoutingMode
import com.yasliks.hiddify_library_lib.model.BalancerStrategy
import com.yasliks.hiddify_library_lib.model.VpnConnectionState
import com.yasliks.easy_hiddify_vpn.data.settings.toOutboundOptions
import com.yasliks.easy_hiddify_vpn.data.settings.toProbeOptions
import com.yasliks.easy_hiddify_vpn.data.settings.toSingBoxTuning
import com.yasliks.singbox.model.SingBoxBalancerStrategy
import com.yasliks.singbox.model.SingBoxProxyOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import java.util.concurrent.atomic.AtomicReference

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
    private val measureLatency: MeasureServerLatency,
) {
    private val startLock = Mutex()
    private val probeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectionProbe = AtomicReference<Job?>(null)

    fun setCore(value: VpnCore) {
        if (!startLock.tryLock()) return
        try {
            val phase = hiddify.state.connectionState.value
            if (singBox.active || hiddify.state.connected.value ||
                phase == VpnConnectionState.CONNECTED || phase.isTransitioning
            ) return
            connectionProbe.getAndSet(null)?.cancel()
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
        replaceActiveId: Int? = null,
    ): StartVpnResult {
        if (!startLock.tryLock()) return StartVpnResult.Busy
        try {
            val useSingBox = core.core.value.isSingBox
            if (replaceActiveId != null) {
                val singStatus = singBox.currentStatus()
                val activeId = if (singStatus.connected) singStatus.activeServerId
                    else if (hiddify.state.connected.value) hiddify.state.activeServerId.value else null
                if (activeId != replaceActiveId || singStatus.phase.isTransitioning ||
                    hiddify.state.connectionState.value.isTransitioning
                ) return StartVpnResult.Busy
                if (!hiddify.settings.proxyOnly.value && selectionGate.withStableSelection {
                        settings.data.first().routingMode() == AppRoutingMode.ONLY_SELECTED &&
                            installedApps.selectedPackages().isEmpty()
                    }
                ) return StartVpnResult.NoSelectedApps
                if (singStatus.connected) singBox.stop() else hiddify.stopVpn()
                val stopped = withTimeoutOrNull(timeMillis = 5_000) {
                    while (singBox.active || hiddify.state.connected.value ||
                        hiddify.state.connectionState.value.isTransitioning
                    ) {
                        delay(timeMillis = 100)
                    }
                    true
                }
                if (stopped != true) {
                    Log.w("EasyVpnStart", "Timed out waiting for the active VPN to stop before replacement")
                    return StartVpnResult.Failed
                }
            }
            if (hiddify.state.connectionState.value.isTransitioning ||
                singBox.active || useSingBox && hiddify.state.connected.value
            ) return StartVpnResult.Busy
            connectionProbe.getAndSet(null)?.cancel()
            val requested = SavedServer(
                id = serverId,
                name = serverName,
                config = config,
            )
            val stored = settings.data.first()
            val savedServer = serverRepo.getServer(id = serverId)
            val subscriptionUrl = if (allowSubscriptionAuto && !stored.disableSubscriptionAutoConnect &&
                !config.trimStart().startsWith(char = '{')
            ) {
                savedServer?.subscriptionUrl?.takeIf { it.isNotBlank() }
            } else {
                null
            }
            if (useSingBox && !stored.subscriptionRoundRobin && subscriptionUrl != null) {
                return singBox.whilePreparing {
                    if (!hiddify.settings.proxyOnly.value && selectionGate.withStableSelection {
                            settings.data.first().routingMode() == AppRoutingMode.ONLY_SELECTED &&
                                installedApps.selectedPackages().isEmpty()
                        }
                    ) return@whilePreparing StartVpnResult.NoSelectedApps
                    val fastest = measureLatency.fastestInSubscription(subscriptionUrl = subscriptionUrl) {}
                        ?: return@whilePreparing StartVpnResult.NoResponsiveServers
                    startResolvedServer(
                        server = fastest,
                        useSingBox = true,
                        disconnectText = disconnectText,
                        subscriptionUrl = subscriptionUrl,
                    )
                }
            }
            val result = startResolvedServer(
                server = requested,
                useSingBox = useSingBox,
                disconnectText = disconnectText,
                subscriptionUrl = subscriptionUrl,
            )
            if (result == StartVpnResult.Requested && stored.pingServersOnConnect && savedServer != null) {
                pingConnectionGroup(subscriptionUrl = savedServer.subscriptionUrl.orEmpty())
            }
            return result
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: RuntimeException) {
            Log.e("EasyVpnStart", "VPN start failed unexpectedly (${failure.javaClass.simpleName})")
            return StartVpnResult.Failed
        } finally {
            startLock.unlock()
        }
    }

    private fun pingConnectionGroup(subscriptionUrl: String) {
        val job = probeScope.launch(start = CoroutineStart.LAZY) {
            try {
                measureLatency.measureServerGroup(subscriptionUrl = subscriptionUrl)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("EasyVpnStart", "Connection-time latency check failed (${failure.javaClass.simpleName})")
            }
        }
        connectionProbe.getAndSet(job)?.cancel()
        job.start()
    }

    private suspend fun startResolvedServer(
        server: SavedServer,
        useSingBox: Boolean,
        disconnectText: String,
        subscriptionUrl: String?,
    ): StartVpnResult = selectionGate.withStableSelection {
        val stored = settings.data.first()
        val proxyOnly = hiddify.settings.proxyOnly.value
        if (!useSingBox && proxyOnly && server.config.trimStart().startsWith(char = '{')) {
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
        withContext(context = Dispatchers.IO) {
            if (hiddify.state.connectionState.value.isTransitioning) return@withContext StartVpnResult.Busy
            val profile = serverRepo.getServer(id = server.id)?.subscriptionUrl
                ?.let { url -> serverRepo.getSubscription(url = url)?.routingProfile }.orEmpty()
            val routingRules = com.yasliks.business.routing.SubscriptionRoutingProfile.parse(input = profile)
            if (useSingBox) {
                val balancing = stored.subscriptionRoundRobin && subscriptionUrl != null
                val tuning = stored.toSingBoxTuning()
                return@withContext singBox.start(
                    config = server.config,
                    fallbackProfiles = if (subscriptionUrl != null) {
                        serverRepo.getBySource(subscriptionUrl = subscriptionUrl)
                            .filterNot { it.id == server.id }
                            .map {
                                SavedServer(
                                    id = it.id,
                                    name = it.name,
                                    config = it.config,
                                )
                            }
                    } else {
                        emptyList()
                    },
                    balancerStrategy = if (balancing) {
                        SingBoxBalancerStrategy.entries.firstOrNull { it.name == stored.balancerStrategy.name }
                            ?: SingBoxBalancerStrategy.ROUND_ROBIN
                    } else {
                        null
                    },
                    serverName = if (balancing) {
                        serverRepo.getSubscriptionTitle(url = subscriptionUrl)
                            ?.takeIf { it.isNotBlank() }
                            ?: SubscriptionTitle.fromUrl(url = subscriptionUrl)
                            ?: server.name
                    } else {
                        server.name
                    },
                    serverId = server.id,
                    mode = mode,
                    packages = selectedPackages,
                    mtu = hiddify.settings.mtu.value,
                    ipMode = TunnelIpMode.valueOf(hiddify.settings.tunnelIpMode.value.name),
                    fakeIp = hiddify.settings.enableFakeIp.value,
                    strictRoute = hiddify.settings.strictRoute.value,
                    excludedRoutes = hiddify.settings.excludedRoutes.value.lines().filter { it.isNotBlank() },
                    proxyOptions = singBoxProxyOptions(proxyOnly = proxyOnly),
                    outboundOptions = tuning.toOutboundOptions(
                        multiplex = hiddify.settings.enableMux.value,
                        fragment = hiddify.settings.tlsFragmentation.value.enabled,
                    ),
                    probeOptions = tuning.toProbeOptions(),
                    logLevel = hiddify.settings.logLevel.value,
                    routing = hiddify.settings.toSingBoxRoutingOptions().let { defaults ->
                        defaults.copy(rules = routingRules.map { rule ->
                            com.yasliks.singbox.model.SingBoxRoutingRule(
                                match = com.yasliks.singbox.model.SingBoxRoutingMatch.valueOf(rule.match.name),
                                values = listOf(rule.value),
                                action = com.yasliks.singbox.model.SingBoxRoutingAction.valueOf(rule.action.name),
                            )
                        } + defaults.rules)
                    },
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
            hiddify.startVpnWithSubscriptionRouting(
                configStr = server.config,
                serverName = server.name,
                serverId = server.id,
                appsList = selectedPackages,
                appRoutingMode = when (mode) {
                    AppRoutingMode.ALL -> SdkAppRoutingMode.ALL
                    AppRoutingMode.ONLY_SELECTED -> SdkAppRoutingMode.ONLY_SELECTED
                    AppRoutingMode.BYPASS_SELECTED -> SdkAppRoutingMode.BYPASS_SELECTED
                },
                disconnectText = disconnectText,
                subscriptionRules = routingRules.map { rule ->
                    com.yasliks.hiddify_library_lib.model.RoutingRule(
                        id = rule.id,
                        match = com.yasliks.hiddify_library_lib.model.RoutingMatch.valueOf(rule.match.name),
                        value = rule.value,
                        action = com.yasliks.hiddify_library_lib.model.RoutingAction.valueOf(rule.action.name),
                    )
                },
                alternativeConfigs = if (subscriptionUrl == null) {
                    emptyList()
                } else {
                    serverRepo.getBySource(subscriptionUrl = subscriptionUrl)
                        .filterNot { it.id == server.id }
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
    }

    private suspend fun singBoxProxyOptions(proxyOnly: Boolean): SingBoxProxyOptions {
        val options = hiddify.settings.proxyOptions.value
        val localPort = options.localPort.takeIf { proxyOnly || options.localEnabled }
        val lanPort = options.lanPort.takeIf { hiddify.settings.enableLocalProxy.value }
        val requireLocalPassword = localPort != null && options.requireLocalPassword
        val credentials = if (requireLocalPassword || lanPort != null) {
            hiddify.settings.getLanProxyCredentials()
        } else {
            null
        }
        return SingBoxProxyOptions(
            proxyOnly = proxyOnly,
            localPort = localPort,
            lanPort = lanPort,
            requireLocalPassword = requireLocalPassword,
            username = credentials?.username.orEmpty(),
            password = credentials?.password.orEmpty(),
            localHttpPort = options.localHttpPort.takeIf { localPort != null },
            lanHttpPort = options.lanHttpPort.takeIf { lanPort != null },
        )
    }

    fun stopVpn() {
        connectionProbe.getAndSet(null)?.cancel()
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
