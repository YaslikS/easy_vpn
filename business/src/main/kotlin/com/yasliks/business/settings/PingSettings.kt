package com.yasliks.business.settings

data class PingSettings(
    val url: String = SingBoxTuning.DEFAULT_PROBE_URL,
    val timeoutSeconds: Int = 5,
) {
    val isValid: Boolean
        get() = timeoutSeconds in 5..15 && SingBoxTuning.validProbeUrl(value = url)
}
