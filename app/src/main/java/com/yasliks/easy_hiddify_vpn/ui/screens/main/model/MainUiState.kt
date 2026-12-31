package com.yasliks.easy_hiddify_vpn.ui.screens.main.model

import com.yasliks.business.servers.SavedServer
import com.yasliks.business.subscriptions.domain.Subscription
import com.yasliks.business.vpn.VpnTraffic
import com.yasliks.business.vpn.ConnectionPhase
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

internal data class MainUiState(
    val connected: Boolean,
    val connectionState: ConnectionPhase,
    val serviceActiveServerId: Int?,
    val serviceActiveServerName: String,
    val servers: ImmutableList<SavedServer> = persistentListOf(),
    val selectedServerId: Int = 0,
    val collapsedGroups: ImmutableSet<String> = persistentSetOf(),
    val pingingServerIds: ImmutableSet<Int> = persistentSetOf(),
    val isPinging: Boolean = false,
    val editor: ServerEditorState? = null,
    val subscriptions: ImmutableList<Subscription> = persistentListOf(),
    val manualSettings: com.yasliks.business.servers.ManualServerSettings =
        com.yasliks.business.servers.ManualServerSettings(),
    val traffic: VpnTraffic,
    val simpleMode: Boolean? = null,
) {
    val activeServerId: Int?
        get() = if (connected) serviceActiveServerId ?: selectedServerId.takeIf { it != 0 } else null
}
