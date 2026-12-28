package com.yasliks.business.servers

import com.yasliks.business.vpn.ConnectionPhase
import com.yasliks.business.vpn.VpnConnection
import com.yasliks.business.vpn.VpnStatus
import com.yasliks.business.vpn.VpnTraffic
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class DeleteServerTest {
    @Test
    fun stopsActiveServerBeforeDeletionAndSelectsTheNextServer() = runBlocking {
        val fixture = Fixture(
            activeId = 1,
            selectedId = 1,
        )

        fixture.deleteFirstServer(selectedServerId = 1)

        assertEquals(listOf("stop", "delete"), fixture.commands)
        assertEquals(2, fixture.selection.value.lastServerId)
    }

    @Test
    fun keepsAnotherActiveServerAndPreservesConcurrentSelection() = runBlocking {
        val fixture = Fixture(
            activeId = 2,
            selectedId = 2,
        )

        fixture.deleteFirstServer(selectedServerId = 1)

        assertEquals(listOf("delete"), fixture.commands)
        assertEquals(2, fixture.selection.value.lastServerId)
    }

    private class Fixture(
        activeId: Int,
        selectedId: Int,
    ) : ServerRepository, ServerPreferences, VpnConnection {
        val commands = mutableListOf<String>()
        private val first = SavedServer(
            id = 1,
            name = "First",
            config = "first",
        )
        private val second = SavedServer(
            id = 2,
            name = "Second",
            config = "second",
        )
        override val servers = MutableStateFlow(persistentListOf(first, second).toImmutableList())
        override val selection = MutableStateFlow(
            ServerSelection(
                lastServerId = selectedId,
                collapsedGroups = persistentSetOf(),
            ),
        )
        override val status = MutableStateFlow(VpnStatus(
            connected = true,
            phase = ConnectionPhase.CONNECTED,
            activeServerId = activeId,
            activeServerName = "Active",
        ))
        override val traffic = MutableStateFlow(VpnTraffic(
            downloadSpeed = "0 B/s",
            downloadTotal = "0 B",
            uploadSpeed = "0 B/s",
            uploadTotal = "0 B",
        ))

        suspend fun deleteFirstServer(selectedServerId: Int) {
            DeleteServer(
                servers = this,
                preferences = this,
                vpn = this,
            )(
                server = first,
                selectedServerId = selectedServerId,
            )
        }

        override suspend fun getServer(id: Int) = servers.value.firstOrNull { it.id == id }
        override suspend fun getAll() = servers.value
        override suspend fun save(server: SavedServer) = error("Unexpected save")
        override suspend fun clearPing() = error("Unexpected latency reset")
        override suspend fun updatePing(
            server: SavedServer,
            pingMs: Long,
        ) = error("Unexpected latency update")
        override suspend fun delete(server: SavedServer) {
            commands.add("delete")
            servers.value = servers.value.filterNot { it.id == server.id }.toImmutableList()
        }

        override suspend fun updateSelectedServer(transform: suspend (Int) -> Int) {
            selection.value = selection.value.copy(lastServerId = transform(selection.value.lastServerId))
        }

        override suspend fun toggleGroup(key: String) = error("Unexpected group change")

        override suspend fun updateManualSettings(transform: (ManualServerSettings) -> ManualServerSettings) =
            error("Unexpected settings change")
        override fun currentStatus() = status.value
        override fun currentTraffic() = traffic.value
        override suspend fun start(
            server: SavedServer,
            disconnectText: String,
        ) = error("Unexpected VPN start")
        override suspend fun startAutomatically(disconnectText: String) = error("Unexpected automatic VPN start")
        override suspend fun startLastServer(disconnectText: String) = error("Unexpected VPN start")
        override fun stop() {
            commands.add("stop")
        }
    }
}
