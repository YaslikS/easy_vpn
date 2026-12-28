package com.yasliks.easy_hiddify_vpn.ui.screens.main.model

import com.yasliks.business.servers.SavedServer

internal sealed interface MainAction {
    data class RequestConnection(
        val serverId: Int,
        val manual: Boolean = false,
    ) : MainAction
    data class Copy(val server: SavedServer) : MainAction
    data class RefreshSubscription(val url: String) : MainAction
    data class OpenSubscription(val url: String) : MainAction
    data class DeleteSubscription(val url: String) : MainAction
    data object OpenImport : MainAction
    data object ShowEmptyServers : MainAction
    data object ShowNoResponsiveServers : MainAction
}
