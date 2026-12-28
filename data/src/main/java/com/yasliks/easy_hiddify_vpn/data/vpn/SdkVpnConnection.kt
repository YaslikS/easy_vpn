package com.yasliks.easy_hiddify_vpn.data.vpn

import com.yasliks.business.servers.SavedServer
import com.yasliks.business.vpn.ConnectionPhase
import com.yasliks.business.vpn.StartVpnResult
import com.yasliks.business.vpn.VpnConnection
import com.yasliks.business.vpn.VpnStatus
import com.yasliks.business.vpn.VpnTraffic
import com.yasliks.hiddify_library_lib.EasyHiddify
import com.yasliks.hiddify_library_lib.model.TrafficStats
import com.yasliks.hiddify_library_lib.model.VpnConnectionState
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

internal class SdkVpnConnection @Inject constructor(
    hiddify: EasyHiddify,
    private val starter: VpnStarter,
    private val core: VpnCorePreference,
    private val singBox: SingBoxConnection,
) : VpnConnection {
    private val sdkState = hiddify.state
    private val settings = hiddify.settings
    override fun requiresVpnPermission(): Boolean = !settings.proxyOnly.value
    private val hiddifyStatus = combine(
        sdkState.connected,
        sdkState.connectionState,
        sdkState.activeServerId,
        sdkState.activeServerName,
    ) { connected, phase, id, name ->
        VpnStatus(
            connected = connected,
            phase = phase.toConnectionPhase(),
            activeServerId = id,
            activeServerName = name,
        )
    }
    override val status = combine(hiddifyStatus, singBox.status, core.core) { hiddify, singBox, selected ->
        if (useSingBox(
            hiddify = hiddify,
            singBox = singBox,
            singBoxSelected = selected.isSingBox,
        )) singBox else hiddify
    }
    override val traffic = combine(
        sdkState.trafficStats,
        hiddifyStatus,
        singBox.status,
        singBox.traffic,
        core.core,
    ) { stats, hiddify, singBox, singTraffic, selected ->
        if (useSingBox(
            hiddify = hiddify,
            singBox = singBox,
            singBoxSelected = selected.isSingBox,
        )) singTraffic else stats.toVpnTraffic()
    }

    override fun currentStatus(): VpnStatus {
        val hiddifyStatus = VpnStatus(
            connected = sdkState.connected.value,
            phase = sdkState.connectionState.value.toConnectionPhase(),
            activeServerId = sdkState.activeServerId.value,
            activeServerName = sdkState.activeServerName.value,
        )
        val singBoxStatus = singBox.currentStatus()
        return if (useSingBox(
            hiddify = hiddifyStatus,
            singBox = singBoxStatus,
            singBoxSelected = core.core.value.isSingBox,
        )) singBoxStatus else hiddifyStatus
    }

    private fun useSingBox(
        hiddify: VpnStatus,
        singBox: VpnStatus,
        singBoxSelected: Boolean,
    ): Boolean = when {
        singBox.connected || singBox.phase.isTransitioning -> true
        hiddify.connected || hiddify.phase.isTransitioning -> false
        else -> singBoxSelected
    }

    override fun currentTraffic(): VpnTraffic =
        if (singBox.active || core.core.value.isSingBox &&
            !sdkState.connected.value && !sdkState.connectionState.value.isTransitioning
        ) singBox.currentTraffic() else sdkState.trafficStats.value.toVpnTraffic()

    override suspend fun start(
        server: SavedServer,
        disconnectText: String,
    ): StartVpnResult = starter.startServer(
        config = server.config,
        serverName = server.name,
        serverId = server.id,
        disconnectText = disconnectText,
    )

    override suspend fun startManual(
        server: SavedServer,
        disconnectText: String,
    ): StartVpnResult = starter.startServer(
        config = server.config,
        serverName = server.name,
        serverId = server.id,
        disconnectText = disconnectText,
        allowSubscriptionAuto = false,
    )

    override suspend fun startLastServer(disconnectText: String): StartVpnResult =
        starter.startLastServer(disconnectText = disconnectText)

    override suspend fun switchActiveServer(
        previousId: Int,
        server: SavedServer,
        disconnectText: String,
    ): StartVpnResult = starter.startServer(
        config = server.config,
        serverName = server.name,
        serverId = server.id,
        disconnectText = disconnectText,
        allowSubscriptionAuto = false,
        replaceActiveId = previousId,
    )

    override suspend fun startAutomatically(disconnectText: String): StartVpnResult? =
        starter.startAutomatically(disconnectText = disconnectText)

    override fun stop() = starter.stopVpn()

    private fun TrafficStats.toVpnTraffic() = VpnTraffic(
        downloadSpeed = getDownlinkSpeed(),
        downloadTotal = getDownlinkTotal(),
        uploadSpeed = getUplinkSpeed(),
        uploadTotal = getUplinkTotal(),
    )

    private fun VpnConnectionState.toConnectionPhase(): ConnectionPhase = when (this) {
        VpnConnectionState.DISCONNECTED -> ConnectionPhase.DISCONNECTED
        VpnConnectionState.CONNECTING -> ConnectionPhase.CONNECTING
        VpnConnectionState.CONNECTED -> ConnectionPhase.CONNECTED
        VpnConnectionState.DISCONNECTING -> ConnectionPhase.DISCONNECTING
        VpnConnectionState.FAILED -> ConnectionPhase.FAILED
    }
}
