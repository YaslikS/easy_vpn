package com.yasliks.easy_hiddify_vpn.data.subscriptions

import com.yas.database.data.ServerDTO
import com.yas.database.data.SubscriptionDTO
import com.yas.database.repo.ServerRepo
import com.yasliks.business.subscriptions.SubscriptionRepository
import com.yasliks.business.subscriptions.domain.ImportPreview
import com.yasliks.business.subscriptions.domain.ImportedServer
import com.yasliks.business.subscriptions.domain.Subscription
import com.yasliks.business.subscriptions.domain.SubscriptionTraffic
import com.yasliks.business.subscriptions.domain.SubscriptionSort
import com.yasliks.business.subscriptions.domain.SubscriptionAutoConnect
import com.yasliks.business.subscriptions.domain.SubscriptionWifiSwitch
import com.yasliks.business.subscriptions.domain.SubscriptionRequestOptions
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
                    customTitle = it.customTitle,
                    sort = SubscriptionSort.entries.firstOrNull { sort -> sort.name == it.sortOrder }
                        ?: SubscriptionSort.LATENCY,
                    refreshOnOpen = it.refreshOnOpen,
                    autoRefreshHours = it.autoRefreshHours,
                    hasPendingPreview = it.pendingPreview != null,
                    hideServerSettings = it.hideServerSettings,
                    notifyOnRefresh = it.notifyOnRefresh,
                    pingOnOpen = it.pingOnOpen,
                    autoConnect = SubscriptionAutoConnect.entries.firstOrNull { mode -> mode.name == it.autoConnect }
                        ?: SubscriptionAutoConnect.DISABLED,
                    allowCollapse = it.allowCollapse,
                    wifiDelayMinutes = it.wifiDelayMinutes.coerceIn(1, 20),
                    routingProfile = it.routingProfile,
                    wifiSwitch = SubscriptionWifiSwitch.entries.firstOrNull { mode -> mode.name == it.wifiSwitch }
                        ?: SubscriptionWifiSwitch.DISABLED,
                    requestOptions = SubscriptionRequestOptions(
                        sendDeviceInfo = it.sendDeviceInfo,
                        sendHwidCookie = it.sendHwidCookie,
                        timeoutSeconds = it.requestTimeoutSeconds,
                        userAgent = it.requestUserAgent,
                    ),
                    traffic = if (it.uploadBytes != null || it.downloadBytes != null || it.totalBytes != null) {
                        SubscriptionTraffic(
                            uploadBytes = it.uploadBytes ?: 0,
                            downloadBytes = it.downloadBytes ?: 0,
                            totalBytes = it.totalBytes,
                        )
                    } else {
                        null
                    },
                )
            }.toImmutableList()
        }

    override suspend fun save(
        preview: ImportPreview,
        selectedConfigs: Set<String>?,
    ) {
        servers.saveImport(
            items = preview.servers
                .filter { selectedConfigs == null || it.config in selectedConfigs }
                .map { it.toServerDTO() },
            subscription = preview.subscription?.let {
                SubscriptionDTO(
                    url = it.url,
                    expiresAt = it.expiresAt,
                    title = it.title,
                    uploadBytes = it.traffic?.uploadBytes,
                    downloadBytes = it.traffic?.downloadBytes,
                    totalBytes = it.traffic?.totalBytes,
                    pendingPreview = PendingPreviewCodec.encode(preview = preview),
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

    override suspend fun rename(
        url: String,
        title: String?,
    ) {
        require(title == null || title.length <= 200)
        servers.updateSubscriptionTitle(
            url = url,
            title = title?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    override suspend fun setSort(
        url: String,
        sort: SubscriptionSort,
    ) = servers.updateSubscriptionSort(
        url = url,
        sortOrder = sort.name,
    )

    override suspend fun setRefreshOnOpen(
        url: String,
        enabled: Boolean,
    ) = servers.updateSubscriptionRefreshOnOpen(url = url, enabled = enabled)

    override suspend fun setRequestOptions(
        url: String,
        options: SubscriptionRequestOptions,
    ) = servers.updateSubscriptionRequestOptions(
        url = url,
        sendDeviceInfo = options.sendDeviceInfo,
        sendHwidCookie = options.sendHwidCookie,
        timeout = options.timeoutSeconds,
        userAgent = options.userAgent,
    )

    override suspend fun setAutoRefreshHours(
        url: String,
        hours: Int,
    ) {
        require(hours in 0..730)
        servers.updateAutoRefreshHours(url = url, hours = hours)
    }

    override suspend fun storePendingPreview(
        url: String,
        preview: ImportPreview,
    ) {
        require(preview.subscription?.url == url)
        servers.updatePendingPreview(url = url, preview = PendingPreviewCodec.encode(preview = preview))
    }

    override suspend fun getPendingPreview(url: String): ImportPreview? =
        servers.getSubscription(url = url)?.pendingPreview?.let { PendingPreviewCodec.decode(encoded = it) }

    override suspend fun clearPendingPreview(url: String) =
        servers.updatePendingPreview(url = url, preview = null)

    override suspend fun setRoutingProfile(
        url: String,
        profile: String,
    ) {
        com.yasliks.business.routing.SubscriptionRoutingProfile.parse(input = profile)
        servers.updateRoutingProfile(url = url, profile = profile.trim())
    }

    override suspend fun setWifiDelay(
        url: String,
        minutes: Int,
    ) {
        require(minutes in 1..20)
        servers.updateWifiDelay(url = url, minutes = minutes)
    }

    override suspend fun setWifiSwitch(
        url: String,
        mode: SubscriptionWifiSwitch,
    ) = servers.updateWifiSwitch(url = url, mode = mode.name)

    override suspend fun updateOpeningBehavior(
        url: String,
        ping: Boolean?,
        connect: SubscriptionAutoConnect?,
        collapse: Boolean?,
    ) = servers.updateOpeningBehavior(
        url = url,
        ping = ping,
        connect = connect?.name,
        collapse = collapse,
    )

    override suspend fun setHideServerSettings(
        url: String,
        enabled: Boolean,
    ) = servers.updateHideServerSettings(url = url, enabled = enabled)

    override suspend fun setNotifyOnRefresh(
        url: String,
        enabled: Boolean,
    ) = servers.updateNotifyOnRefresh(url = url, enabled = enabled)
}

private fun ImportedServer.toServerDTO(): ServerDTO = ServerDTO(
    name = name,
    config = config,
)
