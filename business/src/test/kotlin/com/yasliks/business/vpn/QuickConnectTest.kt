package com.yasliks.business.vpn

import com.yasliks.business.servers.SavedServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickConnectTest {
    @Test
    fun parsesVpnCommandsWithoutUnexpectedParameters() {
        assertEquals(VpnCommand.CONNECT, VpnCommand.fromDeepLink(link = "easyvpn://connect"))
        assertEquals(VpnCommand.DISCONNECT, VpnCommand.fromDeepLink(link = "easyvpn://disconnect"))
        assertEquals(VpnCommand.TOGGLE, VpnCommand.fromDeepLink(link = "easyvpn://toggle"))
        assertNull(VpnCommand.fromDeepLink(link = "easyvpn://connect?unexpected=1"))
        assertNull(VpnCommand.fromDeepLink(link = "easyhiddify://connect"))
    }

    @Test
    fun explicitCommandsAreIdempotent() = runBlocking {
        val connected = FakeVpn(phase = ConnectionPhase.CONNECTED, connected = true)
        val disconnected = FakeVpn()
        assertEquals(QuickConnectResult.Ignored, QuickConnect(vpn = connected)(
            disconnectText = "Disconnect",
            command = VpnCommand.CONNECT,
        ) { error("Unexpected permission check") })
        assertEquals(QuickConnectResult.Ignored, QuickConnect(vpn = disconnected)(
            disconnectText = "Disconnect",
            command = VpnCommand.DISCONNECT,
        ) { error("Unexpected permission check") })
        assertEquals(0, connected.stops)
        assertEquals(0, disconnected.starts)
    }

    @Test
    fun explicitCommandsStartAndStopVpn() = runBlocking {
        val disconnected = FakeVpn(startLast = { StartVpnResult.Requested })
        val connected = FakeVpn(phase = ConnectionPhase.CONNECTED, connected = true)
        assertEquals(
            QuickConnectResult.StartAttempt(result = StartVpnResult.Requested),
            QuickConnect(vpn = disconnected)(disconnectText = "Disconnect", command = VpnCommand.CONNECT) { true },
        )
        assertEquals(
            QuickConnectResult.StopRequested,
            QuickConnect(vpn = connected)(disconnectText = "Disconnect", command = VpnCommand.DISCONNECT) {
                error("Unexpected permission check")
            },
        )
        assertEquals(1, disconnected.starts)
        assertEquals(1, connected.stops)
    }
    @Test
    fun ignoresTransitionsWithoutCheckingPermissions() = runBlocking {
        val vpn = FakeVpn(phase = ConnectionPhase.CONNECTING)
        val quickConnect = QuickConnect(vpn = vpn)

        assertEquals(QuickConnectResult.Ignored, quickConnect(disconnectText = "Disconnect") {
            error("Unexpected permission check")
        })
        assertEquals(0, vpn.starts)
        assertEquals(0, vpn.stops)
    }

    @Test
    fun stopsConnectedVpnWithoutCheckingStartPermissions() = runBlocking {
        val vpn = FakeVpn(
            phase = ConnectionPhase.CONNECTED,
            connected = true,
        )
        val quickConnect = QuickConnect(vpn = vpn)

        assertEquals(QuickConnectResult.StopRequested, quickConnect(disconnectText = "Disconnect") {
            error("Unexpected permission check")
        })
        assertEquals(0, vpn.starts)
        assertEquals(1, vpn.stops)
    }

    @Test
    fun requestsPermissionWithoutStartingVpn() = runBlocking {
        val vpn = FakeVpn()
        val quickConnect = QuickConnect(vpn = vpn)

        assertEquals(QuickConnectResult.PermissionRequired, quickConnect(disconnectText = "Disconnect") { false })
        assertEquals(0, vpn.starts)
        assertEquals(0, vpn.stops)
    }

    @Test
    fun forwardsStartResultAndIgnoresAnotherRequestWhileStarting() = runBlocking {
        val pendingStart = CompletableDeferred<StartVpnResult>()
        val vpn = FakeVpn(startLast = { pendingStart.await() })
        val quickConnect = QuickConnect(vpn = vpn)
        val first = async(start = CoroutineStart.UNDISPATCHED) {
            quickConnect(disconnectText = "Disconnect") { true }
        }

        assertEquals(QuickConnectResult.Ignored, quickConnect(disconnectText = "Disconnect") { true })
        pendingStart.complete(StartVpnResult.NoServers)
        assertEquals(QuickConnectResult.StartAttempt(result = StartVpnResult.NoServers), first.await())
        assertEquals(1, vpn.starts)
        assertEquals(0, vpn.stops)
    }

    private class FakeVpn(
        phase: ConnectionPhase = ConnectionPhase.DISCONNECTED,
        connected: Boolean = false,
        private val startLast: suspend () -> StartVpnResult = { error("Unexpected VPN start") },
    ) : VpnConnection {
        private val snapshot = VpnStatus(
            connected = connected,
            phase = phase,
            activeServerId = null,
            activeServerName = "",
        )
        var starts = 0
            private set
        var stops = 0
            private set

        override val status: Flow<VpnStatus> get() = error("Unexpected observation")
        override val traffic: Flow<VpnTraffic> get() = error("Unexpected observation")
        override fun currentStatus(): VpnStatus = snapshot
        override fun currentTraffic(): VpnTraffic = error("Unexpected traffic request")
        override suspend fun start(
            server: SavedServer,
            disconnectText: String,
        ): StartVpnResult = error("Unexpected explicit VPN start")

        override suspend fun startLastServer(disconnectText: String): StartVpnResult {
            starts++
            assertEquals("Disconnect", disconnectText)
            return startLast()
        }

        override suspend fun startAutomatically(disconnectText: String): StartVpnResult? =
            error("Unexpected automatic VPN start")

        override fun stop() {
            stops++
        }
    }
}
