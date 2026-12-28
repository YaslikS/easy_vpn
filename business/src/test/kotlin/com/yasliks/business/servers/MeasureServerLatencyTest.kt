package com.yasliks.business.servers

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasureServerLatencyTest {
    @Test
    fun usesFreshResponsesFromTheRequestedSubscriptionOnly() = runBlocking {
        val fixture = Fixture(responses = mapOf("slow" to 90L, "fast" to 30L, "offline" to LatencyStatus.NO_RESPONSE))

        assertEquals(2, fixture.measure.fastestInSubscription(subscriptionUrl = "first") {}?.id)
        assertEquals(listOf("slow", "fast", "offline"), fixture.probed)
    }

    @Test
    fun ignoresCachedLatencyWhenNothingResponds() = runBlocking {
        val fixture = Fixture(responses = emptyMap())

        assertNull(fixture.measure.fastestInSubscription(subscriptionUrl = "first") {})
    }

    @Test
    fun connectionProbeOnlyMeasuresTheSelectedServerGroup() = runBlocking {
        val fixture = Fixture(responses = emptyMap())

        fixture.measure.measureServerGroup(subscriptionUrl = "second")
        assertEquals(listOf("other"), fixture.probed)

        fixture.probed.clear()
        fixture.measure.measureServerGroup(subscriptionUrl = "")
        assertEquals(listOf("manual"), fixture.probed)
    }

    private class Fixture(private val responses: Map<String, Long>) : ServerRepository, LatencyProbe {
        override val servers = flowOf(persistentListOf<SavedServer>())
        override val maxBatchSize = 2
        val probed = mutableListOf<String>()
        val measure = MeasureServerLatency(servers = this, probe = this)

        override suspend fun getAll() = listOf(
            SavedServer(id = 1, name = "Slow", config = "slow", subscriptionUrl = "first"),
            SavedServer(id = 2, name = "Fast", config = "fast", subscriptionUrl = "first"),
            SavedServer(id = 3, name = "Offline", config = "offline", pingMs = 1, subscriptionUrl = "first"),
            SavedServer(id = 4, name = "Other", config = "other", pingMs = 1, subscriptionUrl = "second"),
            SavedServer(id = 5, name = "Manual", config = "manual"),
        )

        override suspend fun getServer(id: Int) = getAll().firstOrNull { it.id == id }
        override suspend fun save(server: SavedServer) = Unit
        override suspend fun delete(server: SavedServer) = Unit
        override suspend fun clearPing() = error("Scoped measurement must not clear global latency")

        override suspend fun updatePing(
            server: SavedServer,
            pingMs: Long,
        ) = Unit

        override suspend fun measureBatch(
            configs: List<String>,
            onResult: suspend (index: Int, pingMs: Long) -> Unit,
        ) {
            probed.addAll(configs)
            configs.forEachIndexed { index, config ->
                onResult(index, responses[config] ?: LatencyStatus.NO_RESPONSE)
            }
        }
    }
}
