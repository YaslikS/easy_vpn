package com.yasliks.easy_hiddify_vpn.data.subscriptions

import com.yas.database.data.ServerDTO
import com.yas.database.data.SubscriptionDTO
import com.yas.database.repo.ServerRepo
import com.yasliks.business.subscriptions.SubscriptionRepository
import com.yasliks.business.subscriptions.domain.ImportPreview
import com.yasliks.business.subscriptions.domain.ImportedServer
import com.yasliks.business.subscriptions.domain.Subscription
import com.yasliks.easy_hiddify_vpn.data.vpn.SingBoxConnection
import com.yasliks.hiddify_library_lib.EasyHiddify
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class RoomSubscriptionRepository @Inject constructor(
    private val servers: ServerRepo,
    private val hiddify: EasyHiddify,
    private val singBox: SingBoxConnection,
) : SubscriptionRepository {
    override fun observeSubscriptions(): Flow<ImmutableList<Subscription>> =
        servers.subscriptions().map { subscriptions ->
            subscriptions.map {
                Subscription(
                    url = it.url,
                    expiresAt = it.expiresAt,
                    title = it.title,
                )
            }.toImmutableList()
        }

    override suspend fun save(preview: ImportPreview) {
        servers.saveImport(
            items = preview.servers.map { it.toServerDTO() },
            subscription = preview.subscription?.let {
                SubscriptionDTO(
                    url = it.url,
                    expiresAt = it.expiresAt,
                    title = it.title,
                )
            },
        )
    }

    override suspend fun delete(url: String) {
        val members = servers.getBySource(subscriptionUrl = url)
        if (members.any { it.id == hiddify.state.activeServerId.value }) {
            hiddify.stopVpn()
        }
        if (members.any { it.id == singBox.currentStatus().activeServerId }) {
            singBox.stop()
        }
        servers.deleteSubscription(url = url)
    }
}

private fun ImportedServer.toServerDTO(): ServerDTO = ServerDTO(
    name = name,
    config = config,
)
