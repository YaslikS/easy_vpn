package com.yasliks.easy_hiddify_vpn.ui.screens.main.model

import com.yasliks.business.servers.SavedServer

internal sealed interface MainEvent {
    data object ToggleVpn : MainEvent
    data object ToggleLatencyTest : MainEvent
    data object Import : MainEvent
    data object CloseEditor : MainEvent
    data object SaveEditor : MainEvent
    data class Connect(val server: SavedServer) : MainEvent
    data class ConnectFastest(val subscriptionUrl: String) : MainEvent
    data object PingManualServers : MainEvent
    data class Edit(val server: SavedServer? = null) : MainEvent
    data class Copy(val server: SavedServer) : MainEvent
    data class Delete(val server: SavedServer) : MainEvent
    data class ToggleGroup(val key: String) : MainEvent
    data class RefreshSubscription(val url: String) : MainEvent
    data class OpenSubscription(val url: String) : MainEvent
    data class DeleteSubscription(val url: String) : MainEvent
    data class EditorName(val value: String) : MainEvent
    data class EditorConfig(val value: String) : MainEvent
}
