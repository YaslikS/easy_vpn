package com.yasliks.business.servers

import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet

class MeasureServerLatency(
    private val servers: ServerRepository,
    private val probe: LatencyProbe,
) {
    suspend operator fun invoke(onPending: (PersistentSet<Int>) -> Unit) {
        runMeasurement(
            subscriptionUrl = null,
            onPending = onPending,
        )
    }

    suspend fun fastestInSubscription(
        subscriptionUrl: String,
        onPending: (PersistentSet<Int>) -> Unit,
    ): SavedServer? {
        require(subscriptionUrl.isNotBlank())
        val measured = runMeasurement(
            subscriptionUrl = subscriptionUrl,
            onPending = onPending,
        )
        val current = servers.getAll().associateBy { it.id }
        return measured.sortedWith(compareBy(SavedServer::pingMs, SavedServer::id))
            .firstNotNullOfOrNull { candidate ->
                current[candidate.id]?.takeIf {
                    it.config == candidate.config && it.subscriptionUrl == subscriptionUrl
                }
            }
    }

    suspend fun measureManualServers(onPending: (PersistentSet<Int>) -> Unit) {
        runMeasurement(
            subscriptionUrl = "",
            onPending = onPending,
        )
    }

    suspend fun measureServerGroup(subscriptionUrl: String) {
        runMeasurement(subscriptionUrl = subscriptionUrl) {}
    }

    private suspend fun runMeasurement(
        subscriptionUrl: String?,
        onPending: (PersistentSet<Int>) -> Unit,
    ): List<SavedServer> {
        val measured = mutableListOf<SavedServer>()
        try {
            if (subscriptionUrl == null) servers.clearPing()
            val (json, links) = servers.getAll()
                .filter { subscriptionUrl == null || it.subscriptionUrlNotNull == subscriptionUrl }
                .partition { it.config.trimStart().startsWith(char = '{') }
            for (batch in links.chunked(size = probe.maxBatchSize) + json.map { listOf(element = it) }) {
                measure(
                    batch = batch,
                    onPending = onPending,
                ) { server, pingMs ->
                    if (!subscriptionUrl.isNullOrEmpty() && pingMs > 0) measured.add(server.copy(pingMs = pingMs))
                }
            }
        } finally {
            onPending(persistentSetOf())
        }
        return measured
    }

    private suspend fun measure(
        batch: List<SavedServer>,
        onPending: (PersistentSet<Int>) -> Unit,
        onMeasured: (SavedServer, Long) -> Unit,
    ) {
        var pending = batch.map { it.id }.toPersistentSet()
        onPending(pending)
        probe.measureBatch(configs = batch.map { it.config }) { index, pingMs ->
            val server = batch[index]
            servers.updatePing(
                server = server,
                pingMs = pingMs,
            )
            onMeasured(server, pingMs)
            pending = pending.removing(element = server.id)
            onPending(pending)
        }
    }
}
