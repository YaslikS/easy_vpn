package com.yasliks.business.vpn

import com.yasliks.business.servers.SavedServer
import com.yasliks.business.servers.ServerPreferences
import com.yasliks.business.servers.ServerRepository
import com.yasliks.business.servers.declaresInsecureTls

class StartSubscriptionServer(
    private val vpn: VpnConnection,
    private val servers: ServerRepository,
    private val preferences: ServerPreferences,
) {
    suspend operator fun invoke(
        server: SavedServer,
        disconnectText: String,
    ): StartVpnResult {
        val result = vpn.startManual(
            server = server,
            disconnectText = disconnectText,
        )
        val source = server.subscriptionUrlNotNull
        if (result != StartVpnResult.Failed || source.isBlank()) return result

        val backups = servers.getAll().asSequence()
            .filter { it.id != server.id && it.subscriptionUrlNotNull == source && it.pingMs > 0 }
            .filterNot { declaresInsecureTls(config = it.config) }
            .sortedBy { it.pingMs }
            .take(2)
        for (backup in backups) {
            val status = vpn.currentStatus()
            if (status.connected || status.phase.isTransitioning) return result
            when (val attempt = vpn.startManual(
                server = backup,
                disconnectText = disconnectText,
            )) {
                StartVpnResult.Failed -> continue
                StartVpnResult.Requested -> {
                    preferences.updateSelectedServer { backup.id }
                    return attempt
                }
                else -> return attempt
            }
        }
        return result
    }
}
