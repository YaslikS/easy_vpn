package com.yasliks.business.subscriptions

import com.yasliks.business.subscriptions.data.SubscriptionDownload
import com.yasliks.business.subscriptions.data.SubscriptionContent
import com.yasliks.business.subscriptions.domain.ImportKind
import com.yasliks.business.subscriptions.domain.ImportParser
import com.yasliks.business.subscriptions.domain.ImportPreview
import com.yasliks.business.subscriptions.domain.ImportRequest
import com.yasliks.business.subscriptions.domain.ServerConfigSize
import com.yasliks.business.subscriptions.domain.SubscriptionRequestOptions
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.URI

class SubscriptionImport internal constructor(
    private val repository: SubscriptionRepository,
    private val download: suspend (URI, SubscriptionRequestOptions) -> SubscriptionContent,
) {
    constructor(
        repository: SubscriptionRepository,
        deviceProvider: SubscriptionDeviceProvider = SubscriptionDeviceProvider { null },
    ) : this(
        repository = repository,
        download = { source, options ->
            val device = if (options.sendDeviceInfo || options.sendHwidCookie) {
                withContext(context = Dispatchers.IO) { deviceProvider.forSubscription(source = source) }
            } else {
                null
            }
            SubscriptionDownload.fetch(
                source = source,
                device = device,
                options = options,
                deadlineMillis = options.timeoutSeconds * 2_000L,
            )
        },
    )

    val subscriptions = repository.observeSubscriptions()

    suspend fun preview(request: ImportRequest): ImportPreview {
        val content = if (request.isSubscription) {
            val source = SubscriptionDownload.parseUrl(input = request.input)
            val options = repository.observeSubscriptions().first()
                .firstOrNull { it.url == source.toString() }?.requestOptions ?: SubscriptionRequestOptions()
            download(source, options)
        } else {
            null
        }
        val preview = withContext(context = Dispatchers.Default) {
            ImportParser.parse(input = content?.text ?: request.input)
        }
        require(preview.servers.isNotEmpty())
        require(request.kind != ImportKind.SERVER || (preview.servers.size == 1 && preview.skipped == 0))
        val name = request.name.trim().takeIf { it.isNotEmpty() }
        require(name == null || name.length <= 200)
        val subscription = content?.subscription
        if (name == null) return preview.copy(subscription = subscription)
        if (subscription != null) return preview.copy(subscription = subscription.copy(title = name))
        val server = preview.servers.singleOrNull() ?: return preview
        require(ServerConfigSize.fitsDatabase(
            name = name,
            config = server.config,
        ))
        return preview.copy(servers = persistentListOf(server.copy(name = name)))
    }

    suspend fun save(
        preview: ImportPreview,
        selectedConfigs: Set<String>? = null,
    ) {
        repository.save(preview = preview, selectedConfigs = selectedConfigs)
    }

    suspend fun delete(url: String) {
        repository.delete(url = url)
    }
}
