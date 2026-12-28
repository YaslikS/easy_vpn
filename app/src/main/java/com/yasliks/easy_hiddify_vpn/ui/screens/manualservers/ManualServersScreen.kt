package com.yasliks.easy_hiddify_vpn.ui.screens.manualservers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.servers.LatencyStatus
import com.yasliks.business.servers.ManualServerSettings
import com.yasliks.business.servers.SavedServer
import com.yasliks.business.subscriptions.domain.SubscriptionSort
import com.yasliks.business.subscriptions.domain.SubscriptionWifiSwitch
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainUiState
import com.yasliks.easy_hiddify_vpn.ui.screens.main.ServerViewModel
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsOptionPicker
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.DeleteConfirmationDialog
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemRow
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem

@Composable
internal fun ManualServersRoute(
    viewModel: ServerViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ManualServersContent(
        state = state,
        onUpdate = viewModel::updateManualSettings,
        onDelete = viewModel::deleteUnresponsiveManualServers,
        onBack = onBack,
    )
}

@Composable
private fun ManualServersContent(
    state: MainUiState,
    onUpdate: ((ManualServerSettings) -> ManualServerSettings) -> Unit,
    onDelete: (List<SavedServer>) -> Unit,
    onBack: () -> Unit,
) {
    val candidates = remember(state.servers) {
        state.servers.filter {
            it.subscriptionUrlNotNull.isEmpty() && LatencyStatus.isUnresponsive(pingMs = it.pingMs)
        }
    }
    var pendingDeletion by remember { mutableStateOf<List<SavedServer>?>(null) }
    pendingDeletion?.let { confirmed ->
        DeleteConfirmationDialog(
            title = stringResource(id = R.string.manual_delete_unresponsive),
            message = stringResource(R.string.manual_delete_unresponsive_confirm, confirmed.size),
            onDismiss = { pendingDeletion = null },
            onConfirm = {
                pendingDeletion = null
                onDelete(confirmed)
            },
        )
    }
    SettingsDetailLayout(
        title = stringResource(id = R.string.manual_server_settings),
        onBack = onBack,
    ) { modifier, _ ->
        Column(modifier = modifier.verticalScroll(rememberScrollState())) {
            ItemsGroup {
                SettingsOptionPicker(
                    title = stringResource(id = R.string.subscription_sort),
                    selected = state.manualSettings.sort,
                    options = SubscriptionSort.entries,
                    label = {
                        when (it) {
                            SubscriptionSort.LATENCY -> R.string.subscription_sort_latency
                            SubscriptionSort.NAME -> R.string.subscription_sort_name
                        }
                    },
                    onChange = { sort -> onUpdate { it.copy(sort = sort) } },
                    valueAtEnd = true,
                )
                BaseHorizontalDivider()
                SettingSwitchItem(
                    title = stringResource(id = R.string.subscription_allow_collapse),
                    subtitle = stringResource(id = R.string.subscription_allow_collapse_hint),
                    checked = state.manualSettings.allowCollapse,
                    onCheckedChange = { enabled -> onUpdate { it.copy(allowCollapse = enabled) } },
                )
                BaseHorizontalDivider()
                SettingSwitchItem(
                    title = stringResource(id = R.string.subscription_ping_on_open),
                    subtitle = stringResource(id = R.string.manual_ping_on_open_hint),
                    checked = state.manualSettings.pingOnOpen,
                    onCheckedChange = { enabled -> onUpdate { it.copy(pingOnOpen = enabled) } },
                )
                BaseHorizontalDivider()
                SettingsOptionPicker(
                    title = stringResource(id = R.string.subscription_wifi_switch),
                    selected = state.manualSettings.wifiSwitch,
                    options = SubscriptionWifiSwitch.entries,
                    label = {
                        when (it) {
                            SubscriptionWifiSwitch.DISABLED -> R.string.subscription_auto_refresh_disabled
                            SubscriptionWifiSwitch.NOTIFY -> R.string.subscription_wifi_notify
                            SubscriptionWifiSwitch.SWITCH -> R.string.subscription_wifi_switch_only
                            SubscriptionWifiSwitch.SWITCH_AND_NOTIFY -> R.string.subscription_wifi_switch_and_notify
                        }
                    },
                    onChange = { mode -> onUpdate { it.copy(wifiSwitch = mode) } },
                    valueAtEnd = true,
                    supportingText = stringResource(id = R.string.manual_wifi_switch_hint),
                )
                BaseHorizontalDivider()
                ListItemRow(
                    modifier = Modifier.clickable(
                        enabled = !state.isPinging && candidates.isNotEmpty(),
                        role = Role.Button,
                        onClick = { pendingDeletion = candidates },
                    ),
                    trailing = { Text(text = candidates.size.toString()) },
                ) {
                    ListItemTitle(text = stringResource(id = R.string.manual_delete_unresponsive))
                }
            }
        }
    }
}
