package com.yasliks.business.subscriptions.domain

import com.yasliks.business.subscriptions.data.SubscriptionDownload

import java.net.URI
import java.net.URLDecoder

object ImportDeepLinkParser {
    fun parse(link: String?): ImportRequest? = parseRequests(link = link)?.singleOrNull()

    fun parseRequests(link: String?): List<ImportRequest>? {
        if (link == null || link.length > ImportParser.MAX_BYTES) return null
        val uri = runCatching { URI(link) }.getOrNull() ?: return null
        if (uri.scheme != "easyvpn" || uri.rawAuthority != "import" || uri.rawFragment != null) return null
        val kind = when (uri.path) {
            "/server" -> ImportKind.SERVER
            "/servers" -> ImportKind.SERVERS
            "/subscription", "/subscriptions" -> ImportKind.SUBSCRIPTION
            else -> return null
        }
        val parameter = if (uri.path == "/subscription") "url" else "data"
        val value = uri.rawQuery?.splitToSequence(delimiters = charArrayOf('&'))
            ?.firstOrNull { it.substringBefore(delimiter = '=') == parameter }
            ?.substringAfter(delimiter = '=', missingDelimiterValue = "")
            ?: return null
        val input = runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrNull() ?: return null
        if (input.isBlank() || input.toByteArray().size > ImportParser.MAX_BYTES) return null
        if (kind == ImportKind.SUBSCRIPTION) {
            val urls = input.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(21).toList()
            if (urls.isEmpty() || urls.size > 20 || (uri.path == "/subscription" && urls.size != 1)) return null
            return urls.map { url ->
                if (runCatching { SubscriptionDownload.parseUrl(input = url) }.isFailure) return null
                ImportRequest(input = url, kind = kind)
            }
        }
        return listOf(ImportRequest(
            input = input,
            kind = kind,
        ))
    }
}
