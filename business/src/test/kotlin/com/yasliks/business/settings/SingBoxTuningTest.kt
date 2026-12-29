package com.yasliks.business.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SingBoxTuningTest {
    @Test
    fun validatesSharedPingSettings() {
        assertTrue(PingSettings(timeoutSeconds = 5).isValid)
        assertTrue(PingSettings(url = "https://example.test/generate_204", timeoutSeconds = 15).isValid)
        assertFalse(PingSettings(timeoutSeconds = 4).isValid)
        assertFalse(PingSettings(timeoutSeconds = 16).isValid)
        assertFalse(PingSettings(url = "http://example.test/generate_204").isValid)
    }

    @Test
    fun acceptsDefaultsAndRejectsConflictingLimits() {
        assertTrue(SingBoxTuning().isValid)
        assertFalse(SingBoxTuning(maxStreams = 16).isValid)
        assertTrue(SingBoxTuning(maxConnections = 0, maxStreams = 16).isValid)
    }

    @Test
    fun validatesTlsRangeAndProbeEndpoint() {
        assertFalse(SingBoxTuning(minTlsVersion = "1.3", maxTlsVersion = "1.2").isValid)
        assertFalse(SingBoxTuning(probeUrl = "http://example.test/probe").isValid)
        assertFalse(SingBoxTuning(probeUrl = "https://example.test://wrong").isValid)
        assertFalse(SingBoxTuning(probeUrl = "https://user@example.test/probe").isValid)
        assertTrue(SingBoxTuning(probeUrl = "https://example.test:8443/probe").isValid)
    }
}
