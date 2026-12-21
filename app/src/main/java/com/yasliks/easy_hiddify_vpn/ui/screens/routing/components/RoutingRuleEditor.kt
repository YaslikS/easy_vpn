package com.yasliks.easy_hiddify_vpn.ui.screens.routing.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yasliks.business.routing.RoutingAction
import com.yasliks.business.routing.RoutingMatch
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.routing.model.RoutingRuleDraft
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
internal fun RoutingRuleEditor(
    draft: RoutingRuleDraft,
    error: Boolean,
    onChange: (RoutingRuleDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = if (draft.id == null) R.string.routing_rule_add else R.string.routing_rule_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RulePicker(title = stringResource(id = draft.match.label)) { dismiss ->
                    RoutingMatch.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = option.label)) },
                            onClick = {
                                dismiss()
                                onChange(draft.copy(match = option))
                            },
                        )
                    }
                }
                OutlinedTextField(
                    value = draft.value,
                    onValueChange = { onChange(draft.copy(value = it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(id = draft.match.label)) },
                    placeholder = {
                        Text(
                            text = stringResource(
                                id = when (draft.match) {
                                    RoutingMatch.IP_CIDR -> R.string.routing_example_cidr
                                    RoutingMatch.RULE_SET_URL -> R.string.routing_example_rule_set_url
                                    RoutingMatch.GEOIP -> R.string.routing_example_geoip
                                    RoutingMatch.GEOSITE -> R.string.routing_example_geosite
                                    RoutingMatch.DOMAIN, RoutingMatch.DOMAIN_SUFFIX -> R.string.routing_example_domain
                                },
                            ),
                        )
                    },
                    supportingText = {
                        when {
                            error -> Text(text = stringResource(id = R.string.routing_rule_invalid_value))
                            draft.match == RoutingMatch.RULE_SET_URL ->
                                Text(text = stringResource(id = R.string.routing_rule_set_url_hint))
                            draft.match == RoutingMatch.GEOIP ->
                                Text(text = stringResource(id = R.string.routing_geoip_hint))
                            draft.match == RoutingMatch.GEOSITE ->
                                Text(text = stringResource(id = R.string.routing_geosite_hint))
                        }
                    },
                    isError = error,
                    singleLine = true,
                )
                Text(
                    text = stringResource(id = R.string.routing_rule_action),
                    style = VpnTheme.typography.caption,
                )
                RulePicker(title = stringResource(id = draft.action.label)) { dismiss ->
                    RoutingAction.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = option.label)) },
                            onClick = {
                                dismiss()
                                onChange(draft.copy(action = option))
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSave,
                enabled = draft.value.isNotBlank(),
            ) { Text(text = stringResource(id = R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(id = R.string.cancel)) }
        },
    )
}

@Composable
private fun RulePicker(
    title: String,
    content: @Composable (() -> Unit) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(text = title)
            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) { content { expanded = false } }
    }
}

@get:StringRes
internal val RoutingMatch.label: Int
    get() = when (this) {
        RoutingMatch.DOMAIN -> R.string.routing_match_domain
        RoutingMatch.DOMAIN_SUFFIX -> R.string.routing_match_suffix
        RoutingMatch.IP_CIDR -> R.string.routing_match_cidr
        RoutingMatch.RULE_SET_URL -> R.string.routing_match_rule_set_url
        RoutingMatch.GEOIP -> R.string.routing_match_geoip
        RoutingMatch.GEOSITE -> R.string.routing_match_geosite
    }

@get:StringRes
internal val RoutingAction.label: Int
    get() = when (this) {
        RoutingAction.DIRECT -> R.string.routing_action_direct
        RoutingAction.PROXY -> R.string.routing_action_proxy
        RoutingAction.BLOCK -> R.string.routing_action_block
    }
