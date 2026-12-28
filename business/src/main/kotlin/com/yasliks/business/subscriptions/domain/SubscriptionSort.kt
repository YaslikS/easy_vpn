package com.yasliks.business.subscriptions.domain

import com.yasliks.business.servers.SavedServer

enum class SubscriptionSort {
    LATENCY,
    NAME;

    fun sort(servers: List<SavedServer>): List<SavedServer> = when (this) {
        NAME -> servers.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        LATENCY -> servers.sortedWith(compareBy<SavedServer> { it.pingMs <= 0 }
            .thenBy { if (it.pingMs > 0) it.pingMs else Long.MAX_VALUE })
    }
}
