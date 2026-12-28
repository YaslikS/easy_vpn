package com.yas.database.repo

import android.content.Context
import com.yas.database.AppDB
import com.yas.database.dao.ServerDao
import com.yas.database.data.ServerDTO
import com.yas.database.data.SubscriptionDTO
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map


class ServerRepo private constructor(private val dao: ServerDao) : ServerDao {

    companion object {
        @Synchronized
        fun provide(context: Context): ServerRepo {
            return (ServerRepo(AppDB.getDatabase(context).serverDao()))
        }
    }

    override fun getAllFlow(): Flow<ImmutableList<ServerDTO>> {
        return dao.getAllFlow().map {
            it.toImmutableList()
        }
    }

    override suspend fun getAll(): List<ServerDTO> {
        return dao.getAll()
    }

    override suspend fun getServer(id: Int): ServerDTO? = dao.getServer(id = id)

    override suspend fun getFirstServer(): ServerDTO? = dao.getFirstServer()

    override suspend fun insert(data: ServerDTO) {
        dao.insert(data)
    }

    override suspend fun insert(items: List<ServerDTO>) {
        dao.insert(items)
    }

    override suspend fun updateServerDetails(
        id: Int,
        name: String,
        config: String,
    ) = dao.updateServerDetails(
        id = id,
        name = name,
        config = config,
    )

    override suspend fun removeAll() {
        dao.removeAll()
    }

    override suspend fun remove(data: ServerDTO) {
        dao.remove(data)
    }

    override suspend fun updatePing(
        id: Int,
        config: String,
        pingMs: Long,
    ) = dao.updatePing(
        id = id,
        config = config,
        pingMs = pingMs,
    )

    override suspend fun clearPing() = dao.clearPing()

    override suspend fun saveImport(
        items: List<ServerDTO>,
        subscription: SubscriptionDTO?,
    ) = dao.saveImport(
        items = items,
        subscription = subscription,
    )

    override suspend fun getSubscriptionTitle(url: String): String? = dao.getSubscriptionTitle(url = url)

    override suspend fun getSubscription(url: String): SubscriptionDTO? = dao.getSubscription(url = url)

    override suspend fun updateRoutingProfile(
        url: String,
        profile: String,
    ) = dao.updateRoutingProfile(url = url, profile = profile)

    override suspend fun updateWifiDelay(
        url: String,
        minutes: Int,
    ) = dao.updateWifiDelay(url = url, minutes = minutes)

    override suspend fun updateWifiSwitch(
        url: String,
        mode: String,
    ) = dao.updateWifiSwitch(url = url, mode = mode)

    override suspend fun updateOpeningBehavior(
        url: String,
        ping: Boolean?,
        connect: String?,
        collapse: Boolean?,
    ) = dao.updateOpeningBehavior(
        url = url,
        ping = ping,
        connect = connect,
        collapse = collapse,
    )

    override suspend fun updateHideServerSettings(
        url: String,
        enabled: Boolean,
    ) = dao.updateHideServerSettings(url = url, enabled = enabled)

    override suspend fun updateNotifyOnRefresh(
        url: String,
        enabled: Boolean,
    ) = dao.updateNotifyOnRefresh(url = url, enabled = enabled)

    override suspend fun updateAutoRefreshHours(
        url: String,
        hours: Int,
    ) = dao.updateAutoRefreshHours(url = url, hours = hours)

    override suspend fun updatePendingPreview(
        url: String,
        preview: String?,
    ) = dao.updatePendingPreview(url = url, preview = preview)

    override suspend fun updateSubscriptionRequestOptions(
        url: String,
        sendDeviceInfo: Boolean,
        sendHwidCookie: Boolean,
        timeout: Int,
        userAgent: String?,
    ) = dao.updateSubscriptionRequestOptions(
        url = url,
        sendDeviceInfo = sendDeviceInfo,
        sendHwidCookie = sendHwidCookie,
        timeout = timeout,
        userAgent = userAgent,
    )

    override suspend fun getSubscriptionCustomTitle(url: String): String? = dao.getSubscriptionCustomTitle(url = url)

    override suspend fun getSubscriptionSort(url: String): String? = dao.getSubscriptionSort(url = url)

    override suspend fun getSubscriptionRefreshOnOpen(url: String): Boolean? =
        dao.getSubscriptionRefreshOnOpen(url = url)

    override suspend fun updateSubscriptionRefreshOnOpen(
        url: String,
        enabled: Boolean,
    ) = dao.updateSubscriptionRefreshOnOpen(url = url, enabled = enabled)

    override suspend fun updateSubscriptionSort(
        url: String,
        sortOrder: String,
    ) = dao.updateSubscriptionSort(url = url, sortOrder = sortOrder)

    override suspend fun updateSubscriptionTitle(
        url: String,
        title: String?,
    ) = dao.updateSubscriptionTitle(
        url = url,
        title = title,
    )

    override fun subscriptions(): Flow<ImmutableList<SubscriptionDTO>> =
        dao.subscriptions().map { it.toImmutableList() }

    override suspend fun deleteSubscriptionServers(url: String) = dao.deleteSubscriptionServers(url = url)

    override suspend fun deleteSubscriptionRecord(url: String) = dao.deleteSubscriptionRecord(url = url)

    override suspend fun deleteSubscription(url: String) = dao.deleteSubscription(url = url)

    override suspend fun insertSubscription(subscription: SubscriptionDTO) =
        dao.insertSubscription(subscription = subscription)

    override suspend fun getBySource(subscriptionUrl: String?): List<ServerDTO> =
        dao.getBySource(subscriptionUrl = subscriptionUrl)
}
