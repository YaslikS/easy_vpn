package com.yasliks.business.subscriptions

import com.yasliks.business.servers.LatencyStatus
import com.yasliks.business.servers.SavedServer
import com.yasliks.business.subscriptions.domain.SubscriptionCleanup
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionCleanupTest {
    @Test
    fun selectsOnlyTimeoutsAndMaximumLatency() {
        fun matches(value: Long) = SubscriptionCleanup.matches(
            server = SavedServer(name = "Test", config = "test", pingMs = value),
        )
        assertTrue(matches(LatencyStatus.NO_RESPONSE))
        assertTrue(matches(65_535))
        assertTrue(matches(70_000))
        assertFalse(matches(65_534))
        assertFalse(matches(LatencyStatus.UNTESTED))
        assertFalse(matches(LatencyStatus.FAILED))
    }
}
