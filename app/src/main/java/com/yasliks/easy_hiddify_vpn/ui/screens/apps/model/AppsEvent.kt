package com.yasliks.easy_hiddify_vpn.ui.screens.apps.model

import com.yasliks.business.apps.AppRoutingMode

internal sealed interface AppsEvent {
    data class Search(val query: String) : AppsEvent
    data class Filter(val filter: AppsFilter) : AppsEvent
    data class ShowSystemApps(val enabled: Boolean) : AppsEvent
    data class ToggleApp(
        val id: Int,
        val mode: AppRoutingMode,
    ) : AppsEvent
    data class SetRoutingMode(val mode: AppRoutingMode) : AppsEvent
    data class ToggleAll(val mode: AppRoutingMode) : AppsEvent
}
