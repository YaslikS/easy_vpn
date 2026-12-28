package com.yasliks.business.vpn

import kotlinx.coroutines.sync.Mutex

class QuickConnect(private val vpn: VpnConnection) {
    private val commandLock = Mutex()

    fun requiresVpnPermission(): Boolean = vpn.requiresVpnPermission()

    suspend operator fun invoke(
        disconnectText: String,
        command: VpnCommand = VpnCommand.TOGGLE,
        hasPermissions: () -> Boolean,
    ): QuickConnectResult {
        if (!commandLock.tryLock()) return QuickConnectResult.Ignored
        try {
            val status = vpn.currentStatus()
            return when {
                status.phase.isTransitioning -> QuickConnectResult.Ignored
                status.connected && command == VpnCommand.CONNECT -> QuickConnectResult.Ignored
                status.connected -> {
                    vpn.stop()
                    QuickConnectResult.StopRequested
                }
                command == VpnCommand.DISCONNECT -> QuickConnectResult.Ignored
                !hasPermissions() -> QuickConnectResult.PermissionRequired
                else -> QuickConnectResult.StartAttempt(
                    result = vpn.startLastServer(disconnectText = disconnectText),
                )
            }
        } finally {
            commandLock.unlock()
        }
    }
}
