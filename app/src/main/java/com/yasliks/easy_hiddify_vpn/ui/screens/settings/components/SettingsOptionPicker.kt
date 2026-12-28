package com.yasliks.easy_hiddify_vpn.ui.screens.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.yasliks.business.settings.BalancerStrategy
import com.yasliks.business.settings.DefaultProxyMode
import com.yasliks.business.settings.TunnelIpMode
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle
import kotlin.enums.EnumEntries

@Composable
internal fun <T : Enum<T>> SettingsOptionPicker(
    title: String,
    selected: T,
    options: EnumEntries<T>,
    label: (T) -> Int,
    onChange: (T) -> Unit,
    valueAtEnd: Boolean = false,
    supportingText: String? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        Column(
            modifier = Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = { expanded = true })
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    ListItemTitle(text = title)
                    if (!valueAtEnd) {
                        Text(
                            text = stringResource(id = label(selected)),
                            style = VpnTheme.typography.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (valueAtEnd) {
                    Text(
                        text = stringResource(id = label(selected)),
                        modifier = Modifier.widthIn(max = 144.dp).padding(start = 8.dp),
                        style = VpnTheme.typography.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                )
            }
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    modifier = Modifier.padding(top = 4.dp),
                    style = VpnTheme.typography.captionCompact,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(id = label(option))) },
                    trailingIcon = {
                        if (option == selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onChange(option)
                    },
                )
            }
        }
    }
}

internal val TunnelIpMode.label: Int
    get() = when (this) {
        TunnelIpMode.IPV4_ONLY -> R.string.dns_strategy_ipv4_only
        TunnelIpMode.PREFER_IPV4 -> R.string.dns_strategy_prefer_ipv4
        TunnelIpMode.PREFER_IPV6 -> R.string.dns_strategy_prefer_ipv6
        TunnelIpMode.IPV6_ONLY -> R.string.dns_strategy_ipv6_only
    }

internal val BalancerStrategy.label: Int
    get() = when (this) {
        BalancerStrategy.ROUND_ROBIN -> R.string.settings_subscription_round_robin_title
        BalancerStrategy.CONSISTENT_HASH -> R.string.settings_balancer_consistent_hash
        BalancerStrategy.STICKY_SESSIONS -> R.string.settings_balancer_sticky_sessions
    }

internal val DefaultProxyMode.label: Int
    get() = when (this) {
        DefaultProxyMode.SELECTED_SERVER -> R.string.settings_proxy_selected_server
        DefaultProxyMode.FASTEST -> R.string.settings_proxy_fastest
        DefaultProxyMode.BALANCING -> R.string.settings_subscription_balancing_title
    }
