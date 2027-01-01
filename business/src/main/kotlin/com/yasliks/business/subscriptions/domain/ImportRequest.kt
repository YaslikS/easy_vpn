package com.yasliks.business.subscriptions.domain

data class ImportRequest(
    val input: String,
    val kind: ImportKind,
    val name: String = "",
) {
    val isSubscription: Boolean
        get() = kind == ImportKind.SUBSCRIPTION ||
            (kind == ImportKind.AUTO && input.trim().startsWith(prefix = "https://", ignoreCase = true))

    fun individualRequests(): List<ImportRequest> {
        if (kind != ImportKind.AUTO) return listOf(this)
        require(input.length <= ImportParser.MAX_BYTES)
        val text = input.trim().removePrefix("\uFEFF").trim()
        if (text.startsWith('{')) return listOf(this)
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith('#') }
        val (subscriptions, servers) = lines.partition { it.startsWith("https://", ignoreCase = true) }
        val urls = subscriptions.distinct()
        require(urls.size <= 20)
        if (urls.isEmpty()) return listOf(this)
        return buildList {
            if (servers.isNotEmpty()) {
                add(ImportRequest(input = servers.joinToString("\n"), kind = ImportKind.SERVERS))
            }
            urls.forEach { url ->
                add(ImportRequest(
                    input = url,
                    kind = ImportKind.SUBSCRIPTION,
                    name = name.takeIf { urls.size == 1 && servers.isEmpty() }.orEmpty(),
                ))
            }
        }
    }
}
