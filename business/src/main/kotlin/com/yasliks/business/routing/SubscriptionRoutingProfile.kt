package com.yasliks.business.routing

object SubscriptionRoutingProfile {
    private val domainSuffix = Regex(
        """(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?""",
    )

    fun parse(input: String): List<RoutingRule> {
        require(input.length <= 8_192)
        return input.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }
            .mapIndexed { index, line ->
                val parts = line.split(Regex("\\s+"), limit = 2)
                require(parts.size == 2)
                val action = RoutingAction.valueOf(parts[0].uppercase(java.util.Locale.ROOT))
                val domain = parts[1].lowercase(java.util.Locale.ROOT)
                require(domain.length <= 253 && domainSuffix.matches(domain))
                RoutingRule(
                    id = "subscription-$index",
                    match = RoutingMatch.DOMAIN_SUFFIX,
                    value = domain,
                    action = action,
                )
            }.toList().also { require(it.size <= 100) }
    }
}
