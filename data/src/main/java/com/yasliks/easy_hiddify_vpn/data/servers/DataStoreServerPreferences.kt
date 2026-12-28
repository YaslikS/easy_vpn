package com.yasliks.easy_hiddify_vpn.data.servers

import androidx.datastore.core.DataStore
import com.yasliks.business.servers.ServerPreferences
import com.yasliks.business.servers.ServerSelection
import com.yasliks.business.servers.ManualServerSettings
import com.yasliks.business.subscriptions.domain.SubscriptionSort
import com.yasliks.business.subscriptions.domain.SubscriptionWifiSwitch
import com.yasliks.database.data.ManualServerSettingsData
import com.yasliks.database.data.SettingsData
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class DataStoreServerPreferences @Inject constructor(
    private val store: DataStore<SettingsData>,
) : ServerPreferences {
    override val selection = store.data.map {
        ServerSelection(
            lastServerId = it.lastServerId,
            collapsedGroups = it.collapsedServerGroupKeysList.toPersistentSet(),
            manualSettings = it.manualServerSettings.toDomain(),
        )
    }

    override suspend fun updateSelectedServer(transform: suspend (Int) -> Int) {
        store.updateData { current ->
            val selected = transform(current.lastServerId)
            if (selected == current.lastServerId) current else current.toBuilder().setLastServerId(selected).build()
        }
    }

    override suspend fun toggleGroup(key: String) {
        store.updateData { current -> current.withToggledServerGroup(key = key) }
    }

    override suspend fun updateManualSettings(transform: (ManualServerSettings) -> ManualServerSettings) {
        store.updateData { current ->
            val settings = transform(current.manualServerSettings.toDomain())
            current.toBuilder().setManualServerSettings(
                current.manualServerSettings.toBuilder()
                    .setSort(settings.sort.name)
                    .setKeepExpanded(!settings.allowCollapse)
                    .setPingOnOpen(settings.pingOnOpen)
                    .setWifiSwitch(settings.wifiSwitch.name),
            ).build()
        }
    }
}

private fun ManualServerSettingsData.toDomain() = ManualServerSettings(
    sort = SubscriptionSort.entries.firstOrNull { it.name == sort } ?: SubscriptionSort.LATENCY,
    allowCollapse = !keepExpanded,
    pingOnOpen = pingOnOpen,
    wifiSwitch = SubscriptionWifiSwitch.entries.firstOrNull { it.name == wifiSwitch }
        ?: SubscriptionWifiSwitch.DISABLED,
)

internal fun SettingsData.withToggledServerGroup(key: String): SettingsData = toBuilder()
    .clearCollapsedServerGroupKeys()
    .addAllCollapsedServerGroupKeys(
        if (key in collapsedServerGroupKeysList) collapsedServerGroupKeysList - key
        else collapsedServerGroupKeysList + key,
    )
    .build()
