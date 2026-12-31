package com.yasliks.easy_hiddify_vpn.ui.screens.apps

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.yasliks.easy_hiddify_vpn.uikit.components.useSideBySideLayout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.apps.AppRoutingMode
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.components.AppRoutingModePicker
import com.yasliks.easy_hiddify_vpn.uikit.components.ScreenWrapper
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.components.AppsDropdown
import com.yasliks.easy_hiddify_vpn.uikit.components.TopBar
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.components.AppsList
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.components.AppsSearchField
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.components.AppsTopBarActions
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.model.AppsEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.model.AppsUiState

@Composable
internal fun AppsRoute(viewModel: AppsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AppsContent(
        state = state,
        onEvent = viewModel::onEvent,
    )
}

@Composable
private fun AppsContent(
    state: AppsUiState,
    onEvent: (AppsEvent) -> Unit,
) {
    val isLandscape = useSideBySideLayout()

    ScreenWrapper(
        title = stringResource(R.string.tunneling),
        showTopBar = !isLandscape,
        actions = {
            if (state.routingMode != AppRoutingMode.ALL) AppsTopBarActions(
                isConnected = !state.canEditSelection,
                isAllSelected = state.allSelected,
                appsFilter = state.filter,
                onFilterChange = { onEvent(AppsEvent.Filter(filter = it)) },
                onToggleAll = { onEvent(AppsEvent.ToggleAll(mode = state.routingMode)) },
            )
        },
    ) { innerPadding ->
        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(.4f)
                        .fillMaxHeight()
                ) {
                    TopBar(
                        title = stringResource(R.string.tunneling),
                        actions = {
                            if (state.routingMode != AppRoutingMode.ALL) AppsTopBarActions(
                                isConnected = !state.canEditSelection,
                                isAllSelected = state.allSelected,
                                appsFilter = state.filter,
                                onFilterChange = { onEvent(AppsEvent.Filter(filter = it)) },
                                onToggleAll = { onEvent(AppsEvent.ToggleAll(mode = state.routingMode)) },
                            )
                        },
                    )
                    AppsPickers(state = state, onEvent = onEvent)
                    AppsSearchField(
                        searchQuery = state.searchQuery,
                        onQueryChange = { onEvent(AppsEvent.Search(query = it)) },
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                AppsList(
                    apps = state.apps,
                    isConnected = !state.canEditSelection,
                    onAppClick = {
                        onEvent(
                            AppsEvent.ToggleApp(
                                id = it.id,
                                mode = state.routingMode,
                            ),
                        )
                    },
                    modifier = Modifier
                        .weight(.6f)
                        .statusBarsPadding()
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(modifier = Modifier.height(innerPadding.calculateTopPadding()))
                AppsPickers(state = state, onEvent = onEvent)
                AppsSearchField(
                    searchQuery = state.searchQuery,
                    onQueryChange = { onEvent(AppsEvent.Search(query = it)) },
                )
                AppsList(
                    apps = state.apps,
                    isConnected = !state.canEditSelection,
                    onAppClick = {
                        onEvent(
                            AppsEvent.ToggleApp(
                                id = it.id,
                                mode = state.routingMode,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
private fun AppsPickers(
    state: AppsUiState,
    onEvent: (AppsEvent) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.showRoutingModePicker) {
            Box(modifier = Modifier.weight(1f)) {
                AppRoutingModePicker(
                    mode = state.routingMode,
                    enabled = !state.selectionLocked && state.apps != null,
                    onModeChange = { onEvent(AppsEvent.SetRoutingMode(mode = it)) },
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            AppsDropdown(
                selected = state.showSystemApps,
                options = listOf(true, false),
                label = { if (it) R.string.filter_all else R.string.apps_installed_only },
                onChange = { onEvent(AppsEvent.ShowSystemApps(enabled = it)) },
            )
        }
    }
}
