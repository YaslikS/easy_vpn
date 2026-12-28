package com.yasliks.business.servers

import java.util.Base64

private val insecureTlsOption = Regex(
    """(?:[?&](?:allowInsecure|insecure)=|"(?:allowInsecure|insecure)"\s*:\s*"?)(?:1|true)(?=["&#,\s}]|$)""",
    option = RegexOption.IGNORE_CASE,
)

fun declaresInsecureTls(config: String): Boolean {
    val profile = config.trim()
    if (insecureTlsOption.containsMatchIn(profile)) return true
    if (!profile.startsWith("vmess://", ignoreCase = true)) return false
    val payload = profile.substringAfter("://").substringBefore('#').substringBefore('?')
    return runCatching {
        val decoded = Base64.getDecoder().decode(payload.replace('-', '+').replace('_', '/'))
        insecureTlsOption.containsMatchIn(decoded.decodeToString())
    }.getOrDefault(false)
}
