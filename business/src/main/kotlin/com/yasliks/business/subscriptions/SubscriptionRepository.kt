package com.yasliks.business.subscriptions

import com.yasliks.business.subscriptions.domain.ImportPreview
import com.yasliks.business.subscriptions.domain.Subscription
import com.yasliks.business.subscriptions.domain.SubscriptionSort
import com.yasliks.business.subscriptions.domain.SubscriptionRequestOptions
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

interface SubscriptionRepository {
    fun observeSubscriptions(): Flow<ImmutableList<Subscription>>
    suspend fun save(
        preview: ImportPreview,
        selectedConfigs: Set<String>? = null,
    )
    suspend fun delete(url: String)
    suspend fun rename(
        url: String,
        title: String?,
    )
    suspend fun setSort(
        url: String,
        sort: SubscriptionSort,
    )
    suspend fun setRefreshOnOpen(
        url: String,
        enabled: Boolean,
    )
    suspend fun setRequestOptions(
        url: String,
        options: SubscriptionRequestOptions,
    )
    suspend fun setAutoRefreshHours(
        url: String,
        hours: Int,
    )
    suspend fun storePendingPreview(
        url: String,
        preview: ImportPreview,
    )
    suspend fun getPendingPreview(url: String): ImportPreview?
    suspend fun clearPendingPreview(url: String)
    suspend fun setRoutingProfile(
        url: String,
        profile: String,
    )
    suspend fun setWifiDelay(
        url: String,
        minutes: Int,
    )
    suspend fun setWifiSwitch(
        url: String,
        mode: com.yasliks.business.subscriptions.domain.SubscriptionWifiSwitch,
    )
    suspend fun setHideServerSettings(url: String, enabled: Boolean)
    suspend fun setNotifyOnRefresh(url: String, enabled: Boolean)
    suspend fun updateOpeningBehavior(
        url: String,
        ping: Boolean? = null,
        connect: com.yasliks.business.subscriptions.domain.SubscriptionAutoConnect? = null,
        collapse: Boolean? = null,
    )
}
