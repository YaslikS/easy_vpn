package com.yasliks.easy_hiddify_vpn.data.vpn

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
import com.yasliks.singbox.model.SingBoxRoutingOptions
import com.yasliks.singbox.model.SingBoxTraffic
import com.yasliks.singbox.model.SingBoxTunOptions
import com.yasliks.singbox.model.SingBoxTunnelIpMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class SingBoxConnection @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val sdk = SingBox.getInstance(context = context)

    @Volatile
    private var server: Pair<Int, String>? = null

    val active: Boolean get() = sdk.state.value.isActive
    val status = sdk.state.map { it.toVpnStatus() }
    val traffic = sdk.traffic.map { it.toVpnTraffic() }
    val logs = sdk.logs

    fun currentStatus(): VpnStatus = sdk.state.value.toVpnStatus()
    fun currentTraffic(): VpnTraffic = sdk.traffic.value.toVpnTraffic()

    @Synchronized
    fun start(
        config: String,
        serverName: String,
        serverId: Int,
        mode: AppRoutingMode,
        packages: List<String>,
        mtu: Int,
        ipMode: TunnelIpMode,
        fakeIp: Boolean,
        routing: SingBoxRoutingOptions,
        dns: DnsSettings,
    ): StartVpnResult {
        if (active) return StartVpnResult.Busy
        // Match Hiddify: the host stays outside the tunnel for its own requests.
        val selected = packages.filterNot { it == context.packageName }
        if (mode == AppRoutingMode.ONLY_SELECTED && selected.isEmpty()) return StartVpnResult.NoSelectedApps
        server = serverId to serverName
        return when (sdk.startVpn(
            profile = config,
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
            ),
            dnsOptions = SingBoxDnsOptions(
                remote = dns.remote,
                direct = dns.direct,
                remoteStrategy = SingBoxDnsStrategy.valueOf(dns.remoteStrategy.name),
                directStrategy = SingBoxDnsStrategy.valueOf(dns.directStrategy.name),
                fakeIp = fakeIp,
            ),
            routingOptions = routing,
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

    fun stop() = sdk.stopVpn()

    private fun SingBoxTraffic?.toVpnTraffic() = VpnTraffic(
        downloadSpeed = "${formatBytes(value = this?.downloadBytesPerSecond ?: 0L)}/s",
        downloadTotal = formatBytes(value = this?.downloadedBytes ?: 0L),
        uploadSpeed = "${formatBytes(value = this?.uploadBytesPerSecond ?: 0L)}/s",
        uploadTotal = formatBytes(value = this?.uploadedBytes ?: 0L),
    )

    private fun formatBytes(value: Long): String = Formatter.formatShortFileSize(context, value)

    private fun SingBoxState.toVpnStatus(): VpnStatus {
        val activeServer = server.takeIf { isActive }
        return VpnStatus(
            connected = this == SingBoxState.CONNECTED,
            phase = when (this) {
                SingBoxState.DISCONNECTED -> ConnectionPhase.DISCONNECTED
                SingBoxState.CONNECTING -> ConnectionPhase.CONNECTING
                SingBoxState.CONNECTED -> ConnectionPhase.CONNECTED
                SingBoxState.DISCONNECTING -> ConnectionPhase.DISCONNECTING
                SingBoxState.FAILED -> ConnectionPhase.FAILED
            },
            activeServerId = activeServer?.first,
            activeServerName = activeServer?.second.orEmpty(),
        )
    }
}
