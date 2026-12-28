package com.yas.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.yas.database.data.ServerDTO
import com.yas.database.data.SubscriptionDTO
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerDao {

    @Query("SELECT * FROM server")
    suspend fun getAll(): List<ServerDTO>

    @Query("SELECT * FROM server WHERE id = :id")
    suspend fun getServer(id: Int): ServerDTO?

    @Query("SELECT * FROM server ORDER BY id LIMIT 1")
    suspend fun getFirstServer(): ServerDTO?

    @Query("SELECT * FROM server")
    fun getAllFlow(): Flow<List<ServerDTO>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(data: ServerDTO)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(items: List<ServerDTO>)

    @Query(
        """
        UPDATE server
        SET name = :name, pingMs = CASE WHEN config = :config THEN pingMs ELSE -1 END, config = :config
        WHERE id = :id
        """
    )
    suspend fun updateServerDetails(
        id: Int,
        name: String,
        config: String,
    )

    @Delete
    suspend fun remove(data: ServerDTO)

    @Query("DELETE FROM server")
    suspend fun removeAll()

    @Query("UPDATE server SET pingMs = :pingMs WHERE id = :id AND config = :config")
    suspend fun updatePing(
        id: Int,
        config: String,
        pingMs: Long,
    )

    @Query("UPDATE server SET pingMs = -1 WHERE pingMs != -1")
    suspend fun clearPing()

    @Query("SELECT * FROM subscription ORDER BY url")
    fun subscriptions(): Flow<List<SubscriptionDTO>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscription(subscription: SubscriptionDTO)

    @Query("SELECT * FROM server WHERE subscriptionUrl IS :subscriptionUrl")
    suspend fun getBySource(subscriptionUrl: String?): List<ServerDTO>

    @Transaction
    suspend fun saveImport(
        items: List<ServerDTO>,
        subscription: SubscriptionDTO?,
    ) {
        require(items.isNotEmpty())
        val subscriptionUrl = subscription?.url
        if (subscription != null) {
            val saved = getSubscription(url = subscription.url)
            insertSubscription(
                subscription = subscription.copy(
                    title = subscription.title ?: getSubscriptionTitle(url = subscription.url),
                    customTitle = getSubscriptionCustomTitle(url = subscription.url),
                    sortOrder = getSubscriptionSort(url = subscription.url) ?: "ORIGINAL",
                    refreshOnOpen = getSubscriptionRefreshOnOpen(url = subscription.url) ?: false,
                    sendDeviceInfo = saved?.sendDeviceInfo ?: true,
                    requestTimeoutSeconds = saved?.requestTimeoutSeconds ?: 10,
                    requestUserAgent = saved?.requestUserAgent,
                    sendHwidCookie = saved?.sendHwidCookie ?: false,
                    autoRefreshHours = saved?.autoRefreshHours ?: 0,
                    pendingPreview = saved?.pendingPreview?.takeUnless { it == subscription.pendingPreview },
                    hideServerSettings = saved?.hideServerSettings ?: false,
                    notifyOnRefresh = saved?.notifyOnRefresh ?: false,
                    pingOnOpen = saved?.pingOnOpen ?: false,
                    autoConnect = saved?.autoConnect ?: "DISABLED",
                    allowCollapse = saved?.allowCollapse ?: true,
                    wifiSwitch = saved?.wifiSwitch ?: "DISABLED",
                    wifiDelayMinutes = saved?.wifiDelayMinutes ?: 1,
                    routingProfile = saved?.routingProfile.orEmpty(),
                ),
            )
        }
        val existing = getBySource(subscriptionUrl = subscriptionUrl)
        val byConfig = existing.associateBy { it.config.importKey() }
        val retained = mutableSetOf<Int>()
        for (item in items) {
            val previous = byConfig[item.config.importKey()]
            if (previous != null) retained.add(previous.id)
            if (previous == null || subscriptionUrl != null) {
                insert(
                    data = item.copy(
                        id = previous?.id ?: 0,
                        pingMs = previous?.pingMs ?: -1L,
                        subscriptionUrl = subscriptionUrl,
                    ),
                )
            }
        }
        if (subscriptionUrl != null) {
            existing.filterNot { it.id in retained }.forEach { remove(data = it) }
        }
    }

    @Query("SELECT * FROM subscription WHERE url = :url")
    suspend fun getSubscription(url: String): SubscriptionDTO?

    @Query("UPDATE subscription SET routingProfile = :profile WHERE url = :url")
    suspend fun updateRoutingProfile(
        url: String,
        profile: String,
    )

    @Query("UPDATE subscription SET wifiDelayMinutes = :minutes WHERE url = :url")
    suspend fun updateWifiDelay(
        url: String,
        minutes: Int,
    )

    @Query("UPDATE subscription SET wifiSwitch = :mode WHERE url = :url")
    suspend fun updateWifiSwitch(
        url: String,
        mode: String,
    )

    @Query("""
        UPDATE subscription SET pingOnOpen = COALESCE(:ping, pingOnOpen),
        autoConnect = COALESCE(:connect, autoConnect), allowCollapse = COALESCE(:collapse, allowCollapse)
        WHERE url = :url
    """)
    suspend fun updateOpeningBehavior(
        url: String,
        ping: Boolean?,
        connect: String?,
        collapse: Boolean?,
    )

    @Query("UPDATE subscription SET hideServerSettings = :enabled WHERE url = :url")
    suspend fun updateHideServerSettings(
        url: String,
        enabled: Boolean,
    )

    @Query("UPDATE subscription SET notifyOnRefresh = :enabled WHERE url = :url")
    suspend fun updateNotifyOnRefresh(
        url: String,
        enabled: Boolean,
    )

    @Query("UPDATE subscription SET autoRefreshHours = :hours WHERE url = :url")
    suspend fun updateAutoRefreshHours(
        url: String,
        hours: Int,
    )

    @Query("UPDATE subscription SET pendingPreview = :preview WHERE url = :url")
    suspend fun updatePendingPreview(
        url: String,
        preview: String?,
    )

    @Query("UPDATE subscription SET sendDeviceInfo = :sendDeviceInfo, sendHwidCookie = :sendHwidCookie, requestTimeoutSeconds = :timeout, requestUserAgent = :userAgent WHERE url = :url")
    suspend fun updateSubscriptionRequestOptions(
        url: String,
        sendDeviceInfo: Boolean,
        sendHwidCookie: Boolean,
        timeout: Int,
        userAgent: String?,
    )

    @Query("SELECT title FROM subscription WHERE url = :url")
    suspend fun getSubscriptionTitle(url: String): String?

    @Query("SELECT customTitle FROM subscription WHERE url = :url")
    suspend fun getSubscriptionCustomTitle(url: String): String?

    @Query("SELECT sortOrder FROM subscription WHERE url = :url")
    suspend fun getSubscriptionSort(url: String): String?

    @Query("SELECT refreshOnOpen FROM subscription WHERE url = :url")
    suspend fun getSubscriptionRefreshOnOpen(url: String): Boolean?

    @Query("UPDATE subscription SET refreshOnOpen = :enabled WHERE url = :url")
    suspend fun updateSubscriptionRefreshOnOpen(
        url: String,
        enabled: Boolean,
    )

    @Query("UPDATE subscription SET sortOrder = :sortOrder WHERE url = :url")
    suspend fun updateSubscriptionSort(
        url: String,
        sortOrder: String,
    )

    @Query("UPDATE subscription SET customTitle = :title WHERE url = :url")
    suspend fun updateSubscriptionTitle(
        url: String,
        title: String?,
    )

    @Query("DELETE FROM server WHERE subscriptionUrl = :url")
    suspend fun deleteSubscriptionServers(url: String)

    @Query("DELETE FROM subscription WHERE url = :url")
    suspend fun deleteSubscriptionRecord(url: String)

    @Transaction
    suspend fun deleteSubscription(url: String) {
        deleteSubscriptionServers(url = url)
        deleteSubscriptionRecord(url = url)
    }


}

private fun String.importKey(): String =
    if (trimStart().startsWith('{')) this else substringBefore('#')
