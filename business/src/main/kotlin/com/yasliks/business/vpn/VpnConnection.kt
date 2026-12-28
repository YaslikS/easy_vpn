package com.yasliks.business.vpn

import com.yasliks.business.servers.SavedServer
import kotlinx.coroutines.flow.Flow

interface VpnConnection {
    val status: Flow<VpnStatus>
    val traffic: Flow<VpnTraffic>
    fun currentStatus(): VpnStatus
    fun currentTraffic(): VpnTraffic
    fun requiresVpnPermission(): Boolean = true

    suspend fun start(
        server: SavedServer,
        disconnectText: String,
    ): StartVpnResult

    suspend fun startLastServer(disconnectText: String): StartVpnResult

    suspend fun switchActiveServer(
        previousId: Int,
        server: SavedServer,
        disconnectText: String,
    ): StartVpnResult = StartVpnResult.Busy

    suspend fun startManual(
        server: SavedServer,
        disconnectText: String,
    ): StartVpnResult = start(
        server = server,
        disconnectText = disconnectText,
    )
    suspend fun startAutomatically(disconnectText: String): StartVpnResult?

    fun stop()
}
