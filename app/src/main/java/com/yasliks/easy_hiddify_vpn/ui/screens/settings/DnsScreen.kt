package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.settings.DnsSettings
import com.yasliks.business.settings.DnsStrategy
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import kotlinx.collections.immutable.persistentListOf

private val dnsPresets = persistentListOf(
    "local",
    "udp://1.1.1.1",
    "tcp://8.8.8.8",
    "tcp://1.1.1.1",
    "https://1.1.1.1/dns-query",
    "https://dns.google/dns-query",
    "https://dns.cloudflare.com/dns-query",
)

@Composable
internal fun DnsRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DnsContent(
        settings = state.settings.dns,
        fakeIp = state.settings.enableFakeIp,
        normalizeDns = viewModel::normalizeDns,
        onEvent = viewModel::onEvent,
        onBack = onBack,
    )
}

@Composable
private fun DnsContent(
    settings: DnsSettings,
    fakeIp: Boolean,
    normalizeDns: (String) -> String?,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
) {
    var remote by rememberSaveable(settings.remote) { mutableStateOf(settings.remote) }
    var direct by rememberSaveable(settings.direct) { mutableStateOf(settings.direct) }
    var remoteStrategy by rememberSaveable(settings.remoteStrategy) { mutableStateOf(settings.remoteStrategy) }
    var directStrategy by rememberSaveable(settings.directStrategy) { mutableStateOf(settings.directStrategy) }
    val remoteEndpoint = remember(remote, normalizeDns) { normalizeDns(remote) }
    val directEndpoint = remember(direct, normalizeDns) { normalizeDns(direct) }

    SettingsDetailLayout(
        title = stringResource(id = R.string.dns_settings),
        onBack = onBack,
        saveEnabled = remoteEndpoint != null && directEndpoint != null &&
            (remoteEndpoint != settings.remote || directEndpoint != settings.direct ||
                remoteStrategy != settings.remoteStrategy || directStrategy != settings.directStrategy),
        onSave = {
            onEvent(SettingsEvent.ChangeDns(value = DnsSettings(
                remote = remote,
                direct = direct,
                remoteStrategy = remoteStrategy,
                directStrategy = directStrategy,
            )))
        },
    ) { contentModifier, _ ->
        LazyColumn(
            modifier = contentModifier,
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            stickyHeader {
                Text(
                    text = stringResource(id = R.string.settings_reconnect_warning),
                    style = VpnTheme.typography.caption,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 10.dp),
                )
            }
            item {
                ItemsGroup(title = stringResource(id = R.string.dns_remote)) {
                    DnsEndpointField(
                        title = stringResource(id = R.string.dns_remote),
                        value = remote,
                        invalid = remoteEndpoint == null,
                        onChange = { remote = it },
                    )
                    BaseHorizontalDivider()
                    DnsStrategyPicker(
                        title = stringResource(id = R.string.dns_remote_strategy),
                        strategy = remoteStrategy,
                        onChange = { remoteStrategy = it },
                    )
                }
            }
            item {
                ItemsGroup(title = stringResource(id = R.string.dns_direct)) {
                    DnsEndpointField(
                        title = stringResource(id = R.string.dns_direct),
                        value = direct,
                        invalid = directEndpoint == null,
                        onChange = { direct = it },
                    )
                    BaseHorizontalDivider()
                    DnsStrategyPicker(
                        title = stringResource(id = R.string.dns_direct_strategy),
                        strategy = directStrategy,
                        onChange = { directStrategy = it },
                    )
                }
            }
            item {
                ItemsGroup(title = stringResource(id = R.string.settings_group_advanced)) {
                    SettingSwitchItem(
                        title = stringResource(id = R.string.settings_fake_ip_title),
                        subtitle = stringResource(id = R.string.settings_fake_ip_subtitle),
                        checked = fakeIp,
                        onCheckedChange = { enabled ->
                            onEvent(SettingsEvent.Toggle(
                                setting = VpnSwitch.FAKE_IP,
                                enabled = enabled,
                            ))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DnsEndpointField(
    title: String,
    value: String,
    invalid: Boolean,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        shape = RoundedCornerShape(size = 12.dp),
        singleLine = true,
        isError = invalid,
        label = { Text(text = title) },
        supportingText = {
            if (invalid) Text(text = stringResource(id = R.string.dns_endpoint_error))
        },
        trailingIcon = {
            DnsMenu(
                anchor = { expand ->
                    IconButton(onClick = expand) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = stringResource(id = R.string.dns_presets),
                        )
                    }
                },
            ) { dismiss ->
                dnsPresets.forEach { preset ->
                    DropdownMenuItem(
                        text = { Text(text = if (preset == "local") stringResource(id = R.string.dns_system) else preset) },
                        onClick = {
                            dismiss()
                            onChange(preset)
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun DnsStrategyPicker(
    title: String,
    strategy: DnsStrategy,
    onChange: (DnsStrategy) -> Unit,
) {
    DnsMenu(
        anchor = { expand ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clickable(role = Role.Button, onClick = expand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = VpnTheme.typography.sectionTitle,
                    )
                    Text(
                        text = stringResource(id = strategy.label),
                        style = VpnTheme.typography.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
    ) { dismiss ->
        DnsStrategy.entries.forEach { option ->
            DropdownMenuItem(
                text = { Text(text = stringResource(id = option.label)) },
                onClick = {
                    dismiss()
                    onChange(option)
                },
            )
        }
    }
}

@Composable
private fun DnsMenu(
    anchor: @Composable (() -> Unit) -> Unit,
    options: @Composable (() -> Unit) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        anchor { expanded = true }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) { options { expanded = false } }
    }
}

@get:StringRes
private val DnsStrategy.label: Int
    get() = when (this) {
        DnsStrategy.AUTO -> R.string.dns_strategy_auto
        DnsStrategy.PREFER_IPV4 -> R.string.dns_strategy_prefer_ipv4
        DnsStrategy.PREFER_IPV6 -> R.string.dns_strategy_prefer_ipv6
        DnsStrategy.IPV4_ONLY -> R.string.dns_strategy_ipv4_only
        DnsStrategy.IPV6_ONLY -> R.string.dns_strategy_ipv6_only
    }
