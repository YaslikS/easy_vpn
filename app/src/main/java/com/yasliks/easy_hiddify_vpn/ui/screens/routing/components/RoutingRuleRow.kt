package com.yasliks.easy_hiddify_vpn.ui.screens.routing.components

import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yasliks.business.routing.BuiltInRoutingRule
import com.yasliks.business.routing.RoutingAction
import com.yasliks.business.routing.RoutingRuleEntry
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
internal fun RoutingRuleRow(
    entry: RoutingRuleEntry,
    position: Int,
    canMoveEarlier: Boolean,
    canMoveLater: Boolean,
    onEdit: () -> Unit,
    onMove: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            when (entry) {
                is RoutingRuleEntry.Custom -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).clickable(onClick = onEdit)) {
                        RoutingRuleTitle(
                            position = position,
                            title = entry.rule.value,
                            subtitle = stringResource(
                                R.string.routing_rule_summary,
                                stringResource(id = entry.rule.match.label),
                                stringResource(id = entry.rule.action.label),
                            ),
                        )
                    }
                    Switch(
                        checked = entry.rule.enabled,
                        onCheckedChange = onToggle,
                    )
                }
                is RoutingRuleEntry.BuiltIn -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        RoutingRuleTitle(
                            position = position,
                            title = stringResource(id = when (entry.kind) {
                                BuiltInRoutingRule.AD_BLOCK -> R.string.settings_adblock_title
                                BuiltInRoutingRule.DIRECT_DOMAINS -> R.string.settings_split_domains_label
                                BuiltInRoutingRule.BYPASS_LAN -> R.string.settings_bypass_lan_title
                                BuiltInRoutingRule.ANDROID_SERVICES -> R.string.routing_android_services
                                BuiltInRoutingRule.BYPASS_REGION -> R.string.routing_bypass_region
                            }),
                            subtitle = stringResource(
                                R.string.routing_rule_summary,
                                stringResource(id = R.string.routing_rule_builtin),
                                stringResource(id = if (entry.kind == BuiltInRoutingRule.AD_BLOCK) {
                                    RoutingAction.BLOCK.label
                                } else {
                                    RoutingAction.DIRECT.label
                                }),
                            ),
                        )
                    }
                    Switch(
                        checked = entry.enabled,
                        onCheckedChange = onToggle,
                    )
                }
            }
            Row {
                IconButton(
                    onClick = { onMove(true) },
                    enabled = canMoveEarlier,
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(id = R.string.routing_rule_up),
                    )
                }
                IconButton(
                    onClick = { onMove(false) },
                    enabled = canMoveLater,
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(id = R.string.routing_rule_down),
                    )
                }
                if (entry is RoutingRuleEntry.Custom) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(id = R.string.routing_rule_delete),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutingRuleTitle(
    position: Int,
    title: String,
    subtitle: String,
) {
    ListItemTitle(
        text = stringResource(R.string.routing_rule_position, position, title),
    )
    Text(
        text = subtitle,
        style = VpnTheme.typography.caption,
    )
}
