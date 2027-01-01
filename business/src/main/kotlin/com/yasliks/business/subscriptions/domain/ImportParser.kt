package com.yasliks.business.subscriptions.domain

import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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
        if (text.startsWith('{')) return parseJson(input = text)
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

    private fun parseJson(input: String): ImportPreview {
        val profile = try {
            Json.parseToJsonElement(input) as? JsonObject
        } catch (_: SerializationException) {
            null
        }
        val outbounds = profile?.get("outbounds") as? JsonArray
        if (outbounds.isNullOrEmpty() || outbounds.any { outbound ->
                outbound !is JsonObject || sequenceOf("type", "protocol").none { key ->
                    (outbound[key] as? JsonPrimitive)?.let { it.isString && it.content.isNotBlank() } == true
                }
            }
        ) {
            return ImportPreview(servers = persistentListOf(), skipped = 1)
        }
        val name = sequenceOf("remarks", "name").mapNotNull { key ->
            (profile[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
        }.firstOrNull { it.isNotBlank() } ?: "JSON"
        if (!ServerConfigSize.fitsDatabase(name = name, config = input)) {
            return ImportPreview(servers = persistentListOf(), skipped = 1)
        }
        return ImportPreview(
            servers = persistentListOf(ImportedServer(name = name, config = input)),
            skipped = 0,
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
