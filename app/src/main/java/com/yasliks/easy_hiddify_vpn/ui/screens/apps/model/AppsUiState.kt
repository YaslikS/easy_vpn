package com.yasliks.easy_hiddify_vpn.ui.screens.apps.model

import com.yasliks.business.apps.AppRoutingMode
import com.yasliks.business.apps.InstalledApp
import kotlinx.collections.immutable.ImmutableList

internal data class AppsUiState(
    val apps: ImmutableList<InstalledApp>? = null,
    val searchQuery: String = "",
    val filter: AppsFilter = AppsFilter.ALL,
    val allSelected: Boolean = false,
    val showSystemApps: Boolean = false,
    val selectionLocked: Boolean = false,
    val routingMode: AppRoutingMode = AppRoutingMode.ONLY_SELECTED,
    val showRoutingModePicker: Boolean = false,
) {
    val canEditSelection: Boolean
        get() = !selectionLocked && routingMode != AppRoutingMode.ALL && apps != null
}
