package com.yasliks.easy_hiddify_vpn.ui.screens.routing

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.routing.RoutingRuleEntry
import com.yasliks.business.settings.VpnSettings
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.routing.components.RoutingRuleEditor
import com.yasliks.easy_hiddify_vpn.ui.screens.routing.components.RoutingRuleRow
import com.yasliks.easy_hiddify_vpn.ui.screens.routing.components.RoutingRegionPicker
import com.yasliks.easy_hiddify_vpn.ui.screens.routing.components.RoutingOptions
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.SettingsViewModel
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.routing.model.RoutingRulesEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.routing.model.RoutingRulesState
import com.yasliks.easy_hiddify_vpn.uikit.components.DeleteConfirmationDialog
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
internal fun RoutingRulesRoute(
    viewModel: RoutingRulesViewModel,
    settingsViewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.state.collectAsStateWithLifecycle()
    RoutingRulesContent(
        state = state,
        onEvent = viewModel::onEvent,
        settings = settingsState.settings,
        onSettingsEvent = settingsViewModel::onEvent,
        onBack = onBack,
    )
}

@Composable
private fun RoutingRulesContent(
    state: RoutingRulesState,
    onEvent: (RoutingRulesEvent) -> Unit,
    settings: VpnSettings,
    onSettingsEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
) {
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    SettingsDetailLayout(
        title = stringResource(id = R.string.settings_routing),
        onBack = onBack,
        actions = {
            RoutingRegionPicker(
                region = state.region,
                onRegionChange = { onEvent(RoutingRulesEvent.SetRegion(region = it)) },
            )
            IconButton(onClick = { onEvent(RoutingRulesEvent.Edit()) }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(id = R.string.routing_rule_add),
                )
            }
        },
    ) { contentModifier, _ ->
        LazyColumn(
            modifier = contentModifier,
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                RoutingOptions(settings = settings, onEvent = onSettingsEvent)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(id = R.string.routing_rules),
                        style = VpnTheme.typography.sectionTitle,
                    )
                    Text(
                        text = stringResource(id = R.string.routing_rule_priority_hint),
                        style = VpnTheme.typography.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_reconnect_warning),
                        style = VpnTheme.typography.caption,
                        color = MaterialTheme.colorScheme.error,
                    )
                    if (state.error && state.draft == null) {
                        Text(
                            text = stringResource(id = R.string.routing_rule_error),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            itemsIndexed(
                items = state.rules,
                key = { _, rule -> rule.id },
            ) { index, entry ->
                RoutingRuleRow(
                    entry = entry,
                    modifier = Modifier.animateItem(
                        fadeInSpec = null,
                        placementSpec = tween(durationMillis = 220),
                        fadeOutSpec = null,
                    ),
                    position = index + 1,
                    canMoveEarlier = index > 0,
                    canMoveLater = index < state.rules.lastIndex,
                    onEdit = {
                        if (entry is RoutingRuleEntry.Custom) {
                            onEvent(RoutingRulesEvent.Edit(rule = entry.rule))
                        }
                    },
                    onMove = { earlier -> onEvent(RoutingRulesEvent.Move(id = entry.id, earlier = earlier)) },
                    onDelete = { deletingId = entry.id },
                    onToggle = { enabled ->
                        onEvent(
                            when (entry) {
                                is RoutingRuleEntry.BuiltIn -> RoutingRulesEvent.ToggleBuiltIn(
                                    rule = entry.kind,
                                    enabled = enabled,
                                )
                                is RoutingRuleEntry.Custom -> RoutingRulesEvent.ToggleCustom(
                                    id = entry.id,
                                    enabled = enabled,
                                )
                            },
                        )
                    },
                )
            }
        }
    }

    state.draft?.let { draft ->
        RoutingRuleEditor(
            draft = draft,
            error = state.error,
            onChange = { onEvent(RoutingRulesEvent.ChangeDraft(draft = it)) },
            onSave = { onEvent(RoutingRulesEvent.Save) },
            onDismiss = { onEvent(RoutingRulesEvent.CloseEditor) },
        )
    }
    deletingId?.let { id ->
        DeleteConfirmationDialog(
            title = stringResource(id = R.string.routing_rule_delete),
            message = stringResource(id = R.string.routing_rule_delete_message),
            onDismiss = { deletingId = null },
            onConfirm = {
                deletingId = null
                onEvent(RoutingRulesEvent.Delete(id = id))
            },
        )
    }
}
