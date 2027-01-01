package com.yasliks.business.subscriptions

import com.yasliks.business.subscriptions.data.SubscriptionContent
import com.yasliks.business.subscriptions.domain.ImportKind
import com.yasliks.business.subscriptions.domain.ImportPreview
import com.yasliks.business.subscriptions.domain.ImportRequest
import com.yasliks.business.subscriptions.domain.Subscription
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionImportTest {
    private val request = ImportRequest(
        input = "https://example.test/servers.txt",
        kind = ImportKind.SUBSCRIPTION,
    )

    @Test
    fun unifiedInputGroupsManualServersAndQueuesDistinctSubscriptions() {
        val requests = ImportRequest(
            input = """
                https://example.test/first
                vless://id@vpn.example:443#First
                https://example.test/second
                https://example.test/first
                vless://id@other.example:443#Second
            """.trimIndent(),
            kind = ImportKind.AUTO,
            name = "Ignored for multiple entries",
        ).individualRequests()

        assertEquals(listOf(ImportKind.SERVERS, ImportKind.SUBSCRIPTION, ImportKind.SUBSCRIPTION), requests.map { it.kind })
        assertEquals(2, requests.first().input.lines().size)
        assertEquals(listOf("https://example.test/first", "https://example.test/second"), requests.drop(1).map { it.input })
        assertTrue(requests.all { it.name.isEmpty() })
    }

    @Test
    fun optionalNameOverridesTheTitleOfASingleServerOrSubscription() = runBlocking {
        val repository = RecordingRepository()
        val importer = SubscriptionImport(
            repository = repository,
            download = { source, _ ->
                SubscriptionContent(
                    text = "vless://id@vpn.example:443#Original",
                    subscription = Subscription(url = source.toString(), title = "Original subscription"),
                )
            },
        )
        val server = importer.preview(request = ImportRequest(
            input = "vless://id@vpn.example:443#Original",
            kind = ImportKind.AUTO,
            name = " Custom server ",
        ))
        val subscription = importer.preview(request = request.copy(name = "Custom subscription"))

        assertEquals("Custom server", server.servers.single().name)
        assertEquals("Custom subscription", subscription.subscription?.title)
        assertEquals("Original", subscription.servers.single().name)
        assertTrue(repository.saves.isEmpty())
    }

    @Test
    fun cancelledRefreshLeavesTheSavedSubscriptionUntouched() = runBlocking {
        val repository = RecordingRepository()
        val downloadStarted = CompletableDeferred<Unit>()
        val importer = SubscriptionImport(
            repository = repository,
            download = { _, _ ->
                downloadStarted.complete(Unit)
                awaitCancellation()
            },
        )
        val refresh = launch {
            importer.save(preview = importer.preview(request = request))
        }

        downloadStarted.await()
        refresh.cancelAndJoin()

        assertTrue(repository.saves.isEmpty())
    }

    @Test
    fun refreshUpdatesStorageOnlyAfterConfirmation() = runBlocking {
        val repository = RecordingRepository()
        val importer = SubscriptionImport(
            repository = repository,
            download = { source, _ ->
                SubscriptionContent(
                    text = "vless://id@vpn.example:443#First",
                    subscription = Subscription(url = source.toString()),
                )
            },
        )

        val preview = importer.preview(request = request)
        assertTrue(repository.saves.isEmpty())
        importer.save(preview = preview)

        assertEquals(request.input, repository.saves.single().subscription?.url)
        assertEquals("First", repository.saves.single().servers.single().name)
    }

    private class RecordingRepository : SubscriptionRepository {
        override suspend fun setRoutingProfile(url: String, profile: String) = Unit
        override suspend fun setWifiDelay(url: String, minutes: Int) = Unit
        override suspend fun setWifiSwitch(
            url: String,
            mode: com.yasliks.business.subscriptions.domain.SubscriptionWifiSwitch,
        ) = Unit
        override suspend fun updateOpeningBehavior(
            url: String,
            ping: Boolean?,
            connect: com.yasliks.business.subscriptions.domain.SubscriptionAutoConnect?,
            collapse: Boolean?,
        ) = Unit
        override suspend fun setHideServerSettings(url: String, enabled: Boolean) = Unit
        override suspend fun setNotifyOnRefresh(url: String, enabled: Boolean) = Unit
        override suspend fun setAutoRefreshHours(url: String, hours: Int) = Unit
        override suspend fun storePendingPreview(url: String, preview: ImportPreview) = Unit
        override suspend fun getPendingPreview(url: String): ImportPreview? = null
        override suspend fun clearPendingPreview(url: String) = Unit
        override suspend fun setRequestOptions(
            url: String,
            options: com.yasliks.business.subscriptions.domain.SubscriptionRequestOptions,
        ) = Unit
        override suspend fun setRefreshOnOpen(
            url: String,
            enabled: Boolean,
        ) = Unit
        override suspend fun setSort(
            url: String,
            sort: com.yasliks.business.subscriptions.domain.SubscriptionSort,
        ) = Unit
        override suspend fun rename(
            url: String,
            title: String?,
        ) = Unit
        val saves = mutableListOf<ImportPreview>()
        override fun observeSubscriptions() = flowOf(persistentListOf<Subscription>())
        override suspend fun save(
            preview: ImportPreview,
            selectedConfigs: Set<String>?,
        ) {
            saves.add(preview)
        }
        override suspend fun delete(url: String) = error("Unexpected subscription deletion")
    }
}
