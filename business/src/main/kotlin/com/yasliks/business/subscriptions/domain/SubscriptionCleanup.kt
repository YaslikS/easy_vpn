package com.yasliks.business.subscriptions.domain

import com.yasliks.business.servers.LatencyStatus
import com.yasliks.business.servers.SavedServer

object SubscriptionCleanup {
    const val MAX_LATENCY_MS = 65_535L

    fun matches(server: SavedServer): Boolean =
        server.pingMs == LatencyStatus.NO_RESPONSE || server.pingMs >= MAX_LATENCY_MS
}
