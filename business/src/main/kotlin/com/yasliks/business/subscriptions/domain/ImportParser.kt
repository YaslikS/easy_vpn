package com.yasliks.business.subscriptions.domain

import kotlinx.collections.immutable.toImmutableList
import java.net.URI
import java.net.URLDecoder
import java.util.Base64

internal object ImportParser {
    const val MAX_BYTES = 2 * 1024 * 1024
    private const val SHADOWSOCKS = "ss"
    private val schemes = setOf(
        "vless",
        SHADOWSOCKS,
        "trojan",
        "hysteria2",
        "hy2",
    )

    fun parse(input: String): ImportPreview {
        require(input.length <= MAX_BYTES)
        val text = input.trim().removePrefix("\uFEFF").trim()
        val decoded = if (text.contains(other = "://")) text else decode(text = text) ?: text
        val servers = linkedMapOf<String, ImportedServer>()
        var skipped = 0
        decoded.lineSequence().map { it.trim().removePrefix("\uFEFF") }
            .filter { it.isNotBlank() && !it.startsWith('#') }
            .forEach { line ->
                val server = parseServer(line = line)
                if (server == null || servers.putIfAbsent(server.config.substringBefore('#'), server) != null) {
                    skipped++
                }
            }
        return ImportPreview(
            servers = servers.values.toImmutableList(),
            skipped = skipped,
        )
    }

    private fun parseServer(line: String): ImportedServer? {
        val uri = runCatching { URI(line.substringBefore(delimiter = '#')) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase()?.takeIf { it in schemes } ?: return null
        val host = uri.host ?: return null
        if (uri.userInfo.isNullOrBlank() ||
            (uri.port != -1 && uri.port !in 1..65535) ||
            (scheme == SHADOWSOCKS && uri.port == -1)
        ) return null
        val fragment = line.substringAfter(delimiter = '#', missingDelimiterValue = "")
        val label = runCatching {
            URLDecoder.decode(fragment.replace("+", "%2B"), Charsets.UTF_8.name())
        }.getOrDefault(fragment)
        val name = label.takeIf { it.isNotBlank() } ?: host
        val config = scheme + uri.toString().substring(startIndex = uri.scheme.length) +
            if ('#' in line) URI(null, null, "", label).toASCIIString() else ""
        if (!ServerConfigSize.fitsDatabase(
                name = name,
                config = config,
            )
        ) return null
        return ImportedServer(
            name = name,
            config = config,
        )
    }

    private fun decode(text: String): String? {
        val compact = text.filterNot { it.isWhitespace() }
        return sequenceOf(Base64.getDecoder(), Base64.getUrlDecoder())
            .mapNotNull { decoder ->
                runCatching { decoder.decode(compact).decodeToString(throwOnInvalidSequence = true) }
                    .getOrNull()
            }
            .firstOrNull { it.contains("://") }
    }
}
