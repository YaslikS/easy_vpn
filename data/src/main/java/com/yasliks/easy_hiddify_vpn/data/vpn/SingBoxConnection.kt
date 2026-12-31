package com.yasliks.easy_hiddify_vpn.data.vpn

import com.yasliks.business.servers.SavedServer
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.Context
import android.text.format.Formatter
import com.yasliks.business.apps.AppRoutingMode
import com.yasliks.business.settings.DnsSettings
import com.yasliks.business.settings.TunnelIpMode
import com.yasliks.business.vpn.ConnectionPhase
import com.yasliks.business.vpn.StartVpnResult
import com.yasliks.business.vpn.VpnStatus
import com.yasliks.business.vpn.VpnTraffic
import com.yasliks.singbox.SingBox
import com.yasliks.singbox.SingBoxStartResult
import com.yasliks.singbox.SingBoxState
import com.yasliks.singbox.model.SingBoxDnsOptions
import com.yasliks.singbox.model.SingBoxDnsStrategy
import com.yasliks.singbox.model.SingBoxBalancerStrategy
import com.yasliks.singbox.model.SingBoxOutboundOptions
import com.yasliks.singbox.model.SingBoxProxyOptions
import com.yasliks.singbox.model.SingBoxProbeOptions
import com.yasliks.singbox.model.SingBoxRoutingOptions
import com.yasliks.singbox.model.SingBoxTraffic
import com.yasliks.singbox.model.SingBoxTunOptions
import com.yasliks.singbox.model.SingBoxTunnelIpMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class SingBoxConnection @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val sdk = SingBox.getInstance(context = context)

    @Volatile
    private var serverProfiles: List<Pair<Int, String>> = emptyList()

    private val preparation = MutableStateFlow<Job?>(null)
    val active: Boolean get() = sdk.state.value.isActive || preparation.value != null
    val status = combine(sdk.state, preparation, sdk.activeProfileIndex) { state, pending, selected ->
        state.toVpnStatus(preparing = pending != null, selected = selected)
    }
    val traffic = sdk.traffic.map { it.toVpnTraffic() }
    val logs = sdk.logs

    fun currentStatus(): VpnStatus = sdk.state.value.toVpnStatus(
        preparing = preparation.value != null,
        selected = sdk.activeProfileIndex.value,
    )
    fun currentTraffic(): VpnTraffic = sdk.traffic.value.toVpnTraffic()

    suspend fun <T> whilePreparing(block: suspend () -> T): T = coroutineScope {
        val job = async(start = CoroutineStart.LAZY) { block() }
        preparation.value = job
        try {
            job.await()
        } finally {
            preparation.compareAndSet(expect = job, update = null)
        }
    }

    @Synchronized
    fun start(
        config: String,
        fallbackProfiles: List<SavedServer>,
        balancerStrategy: SingBoxBalancerStrategy?,
        serverName: String,
        serverId: Int,
        mode: AppRoutingMode,
        packages: List<String>,
        mtu: Int,
        ipMode: TunnelIpMode,
        fakeIp: Boolean,
        strictRoute: Boolean,
        excludedRoutes: List<String>,
        proxyOptions: SingBoxProxyOptions,
        outboundOptions: SingBoxOutboundOptions,
        probeOptions: SingBoxProbeOptions,
        logLevel: String,
        routing: SingBoxRoutingOptions,
        dns: DnsSettings,
    ): StartVpnResult {
        if (sdk.state.value.isActive || preparation.value?.isCancelled == true) return StartVpnResult.Busy
        if (proxyOptions.lanPort != null && !config.trimStart().startsWith(char = '{') &&
            Build.VERSION.SDK_INT >= 37 &&
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) return StartVpnResult.LocalNetworkPermissionRequired
        // Match Hiddify: the host stays outside the tunnel for its own requests.
        val selected = packages.filterNot { it == context.packageName }
        if (mode == AppRoutingMode.ONLY_SELECTED && selected.isEmpty()) return StartVpnResult.NoSelectedApps
        serverProfiles = listOf(serverId to serverName) + fallbackProfiles.map { it.id to it.name }
        return when (sdk.startVpn(
            profile = config,
            fallbackProfiles = fallbackProfiles.map { it.config },
            fallbackNotificationTitles = fallbackProfiles.map { it.name },
            balancerStrategy = balancerStrategy,
            allowedPackages = if (mode == AppRoutingMode.ONLY_SELECTED) selected else emptyList(),
            disallowedPackages = when (mode) {
                AppRoutingMode.ALL -> listOf(context.packageName)
                AppRoutingMode.BYPASS_SELECTED -> selected + context.packageName
                AppRoutingMode.ONLY_SELECTED -> emptyList()
            },
            notificationTitle = serverName,
            tunOptions = SingBoxTunOptions(
                mtu = mtu.takeIf { it in SingBoxTunOptions.MIN_MTU..SingBoxTunOptions.MAX_MTU }
                    ?: SingBoxTunOptions.DEFAULT_MTU,
                ipMode = SingBoxTunnelIpMode.valueOf(ipMode.name),
                strictRoute = strictRoute,
                excludedRoutes = excludedRoutes,
            ),
            dnsOptions = SingBoxDnsOptions(
                remote = dns.remote,
                direct = dns.direct,
                remoteStrategy = SingBoxDnsStrategy.valueOf(dns.remoteStrategy.name),
                directStrategy = SingBoxDnsStrategy.valueOf(dns.directStrategy.name),
                fakeIp = fakeIp,
            ),
            routingOptions = routing,
            proxyOptions = proxyOptions,
            outboundOptions = outboundOptions,
            probeOptions = probeOptions,
            logLevel = logLevel,
        )) {
            SingBoxStartResult.REQUESTED -> StartVpnResult.Requested
            SingBoxStartResult.BUSY -> StartVpnResult.Busy
            SingBoxStartResult.UNSUPPORTED_DEVICE,
            SingBoxStartResult.PERMISSION_REQUIRED,
            SingBoxStartResult.INVALID_PROFILE,
            SingBoxStartResult.INVALID_APP_ROUTING,
            SingBoxStartResult.FAILED -> StartVpnResult.Failed
        }
    }

    @Synchronized
    fun stop() {
        preparation.value?.cancel()
        sdk.stopVpn()
    }

    private fun SingBoxTraffic?.toVpnTraffic() = VpnTraffic(
        downloadSpeed = "${formatBytes(value = this?.downloadBytesPerSecond ?: 0L)}/s",
        downloadTotal = formatBytes(value = this?.downloadedBytes ?: 0L),
        uploadSpeed = "${formatBytes(value = this?.uploadBytesPerSecond ?: 0L)}/s",
        uploadTotal = formatBytes(value = this?.uploadedBytes ?: 0L),
    )

    private fun formatBytes(value: Long): String = Formatter.formatShortFileSize(context, value)

    private fun SingBoxState.toVpnStatus(
        preparing: Boolean,
        selected: Int?,
    ): VpnStatus {
        val activeServer = serverProfiles.let { profiles ->
            profiles.getOrNull(selected ?: 0) ?: profiles.firstOrNull()
        }.takeIf { isActive }
        return VpnStatus(
            connected = this == SingBoxState.CONNECTED,
            phase = when (this) {
                SingBoxState.DISCONNECTED -> if (preparing) ConnectionPhase.CONNECTING else ConnectionPhase.DISCONNECTED
                SingBoxState.CONNECTING -> ConnectionPhase.CONNECTING
                SingBoxState.CONNECTED -> ConnectionPhase.CONNECTED
                SingBoxState.DISCONNECTING -> ConnectionPhase.DISCONNECTING
                SingBoxState.FAILED -> if (preparing) ConnectionPhase.CONNECTING else ConnectionPhase.FAILED
            },
            activeServerId = activeServer?.first,
            activeServerName = activeServer?.second.orEmpty(),
        )
    }
}
