package com.yasliks.business.settings

import java.net.URI

data class SingBoxTuning(
    val muxProtocol: String = "h2mux",
    val maxConnections: Int = 4,
    val minStreams: Int = 0,
    val maxStreams: Int = 0,
    val minTlsVersion: String = "",
    val maxTlsVersion: String = "",
    val cipherSuites: String = "",
    val probeUrl: String = DEFAULT_PROBE_URL,
    val probeIntervalSeconds: Int = 30,
) {
    val cipherSuiteNames: List<String>
        get() = cipherSuites.split(',').map(String::trim).filter(String::isNotEmpty)

    val isValid: Boolean
        get() = muxProtocol in MUX_PROTOCOLS &&
            maxConnections in 0..MAX_LIMIT && minStreams in 0..MAX_LIMIT && maxStreams in 0..MAX_LIMIT &&
            (maxStreams == 0 || maxConnections == 0 && minStreams == 0) &&
            minTlsVersion in TLS_VERSIONS && maxTlsVersion in TLS_VERSIONS &&
            (maxTlsVersion.isEmpty() || minTlsVersion <= maxTlsVersion) &&
            cipherSuiteNames.all { it in CIPHER_SUITES } &&
            probeIntervalSeconds in 10..3600 && validProbeUrl(probeUrl)

    companion object {
        const val DEFAULT_PROBE_URL = "https://www.gstatic.com/generate_204"
        const val MAX_LIMIT = 1024
        val MUX_PROTOCOLS = listOf("h2mux", "smux", "yamux")
        val TLS_VERSIONS = listOf("", "1.2", "1.3")
        private val CIPHER_SUITES = setOf(
            "TLS_ECDHE_ECDSA_WITH_AES_128_GCM_SHA256",
            "TLS_ECDHE_ECDSA_WITH_AES_256_GCM_SHA384",
            "TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256",
            "TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384",
            "TLS_ECDHE_RSA_WITH_CHACHA20_POLY1305_SHA256",
            "TLS_ECDHE_ECDSA_WITH_CHACHA20_POLY1305_SHA256",
        )

        internal fun validProbeUrl(value: String): Boolean {
            if (value.length > 2048) return false
            val uri = runCatching { URI(value) }.getOrNull() ?: return false
            return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() &&
                uri.rawUserInfo == null && uri.rawFragment == null && !uri.rawAuthority.endsWith(':') &&
                (uri.port == -1 || uri.port in 1..65535)
        }
    }
}
