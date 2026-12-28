package com.yasliks.business.servers

object LatencyStatus {
    const val UNTESTED = -1L
    const val NO_RESPONSE = -2L
    const val FAILED = -3L
    const val WORKING_LIMIT_MS = 16_000L

    fun isUnresponsive(pingMs: Long): Boolean =
        pingMs == NO_RESPONSE || pingMs >= WORKING_LIMIT_MS
}
