package com.yasliks.business.subscriptions

import com.yasliks.business.servers.LatencyStatus
import com.yasliks.business.servers.SavedServer
import com.yasliks.business.subscriptions.domain.SubscriptionSort
import org.junit.Assert.assertEquals
import org.junit.Test

class SubscriptionSortTest {
    private val servers = listOf(
        SavedServer(id = 1, name = "Zulu", config = "z", pingMs = LatencyStatus.NO_RESPONSE),
        SavedServer(id = 2, name = "alpha", config = "a", pingMs = 100),
        SavedServer(id = 3, name = "Beta", config = "b", pingMs = 20),
        SavedServer(id = 4, name = "delta", config = "d", pingMs = LatencyStatus.UNTESTED),
    )

    @Test
    fun sortsRespondingServersBeforeUnavailableOnes() {
        assertEquals(listOf(3, 2, 1, 4), SubscriptionSort.LATENCY.sort(servers = servers).map { it.id })
    }

    @Test
    fun sortsNamesIgnoringCase() {
        assertEquals(listOf(2, 3, 4, 1), SubscriptionSort.NAME.sort(servers = servers).map { it.id })
    }
}
