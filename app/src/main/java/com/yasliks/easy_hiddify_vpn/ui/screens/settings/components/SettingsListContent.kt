package com.yasliks.easy_hiddify_vpn.ui.screens.settings.components

import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.business.settings.VpnCore
import com.yasliks.business.settings.BalancerStrategy
import com.yasliks.business.settings.DefaultProxyMode
import com.yasliks.business.settings.TunnelIpMode
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.LanCredentialsState
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsUiState
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import kotlinx.collections.immutable.persistentListOf

private val logLevels = persistentListOf("trace", "debug", "info", "warn", "error", "fatal")
private val MTU_RANGE = 576..9000

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsListContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onOpenLogs: () -> Unit,
    onOpenDns: () -> Unit,
    onOpenInbound: () -> Unit,
    onOpenTls: () -> Unit,
    onOpenRouting: () -> Unit,
    onOpenAbout: () -> Unit,
    isLandscapeMode: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var mtuInput by remember(state.settings.mtu) { mutableStateOf(state.settings.mtu.toString()) }
    var domainsInput by remember(state.settings.customDirectDomains) { mutableStateOf(state.settings.customDirectDomains) }

    val mtuError = mtuInput.toIntOrNull()?.let { it !in MTU_RANGE } ?: true

    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        if (!isLandscapeMode) {
            stickyHeader {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(top = 8.dp, bottom = 6.dp, start = 24.dp, end = 24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_reconnect_warning),
                        style = VpnTheme.typography.caption,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        item {
            SettingsLink(
                title = stringResource(id = R.string.settings_view_logs),
                onClick = onOpenLogs,
                isLandscapeMode = isLandscapeMode,
            )
        }

        item {
            ItemsGroup(title = stringResource(R.string.settings_group_app)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_vpn_core),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        VpnCore.entries.forEachIndexed { index, core ->
                            SegmentedButton(
                                selected = state.settings.vpnCore == core,
                                enabled = !state.vpnCoreLocked && (!core.isSingBox || state.settings.singBoxAvailable),
                                onClick = { onEvent(SettingsEvent.ChangeVpnCore(core = core)) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = VpnCore.entries.size,
                                ),
                                label = {
                                    Text(text = stringResource(
                                        id = if (core.isSingBox) R.string.settings_core_singbox else R.string.settings_core_hiddify,
                                    ))
                                },
                            )
                        }
                    }
                    if (state.vpnCoreLocked || !state.settings.singBoxAvailable) {
                        Text(
                            text = stringResource(
                                id = if (state.vpnCoreLocked) R.string.settings_vpn_core_disconnect_first
                                    else R.string.settings_vpn_core_arm64,
                            ),
                            style = VpnTheme.typography.caption,
                        )
                    }
                }
                SettingSwitchItem(
                    title = stringResource(R.string.settings_auto_start_title),
                    subtitle = stringResource(R.string.settings_auto_start_subtitle),
                    checked = state.settings.autoStartVpn,
                    onCheckedChange = { enabled ->
                        onEvent(SettingsEvent.Toggle(
                            setting = VpnSwitch.AUTO_START,
                            enabled = enabled,
                        ))
                    },
                )
            }
        }

        item {
            SettingsLink(
                title = stringResource(id = R.string.dns_settings),
                onClick = onOpenDns,
                isLandscapeMode = isLandscapeMode,
            )
            SettingsLink(
                title = stringResource(id = R.string.routing_rules),
                onClick = onOpenRouting,
                isLandscapeMode = isLandscapeMode,
            )
            SettingsLink(
                title = stringResource(id = R.string.settings_inbound),
                onClick = onOpenInbound,
                isLandscapeMode = isLandscapeMode,
            )
            SettingsLink(
                title = stringResource(id = R.string.settings_tls),
                onClick = onOpenTls,
                isLandscapeMode = isLandscapeMode,
            )
            if (state.settings.vpnCore.isSingBox) {
                var tuningOpen by remember { mutableStateOf(false) }
                SettingsLink(
                    title = stringResource(id = R.string.singbox_tuning),
                    onClick = { tuningOpen = true },
                    isLandscapeMode = isLandscapeMode,
                )
                if (tuningOpen) {
                    SingBoxTuningDialog(
                        value = state.settings.singBoxTuning,
                        onSave = {
                            onEvent(SettingsEvent.ChangeSingBoxTuning(value = it))
                            tuningOpen = false
                        },
                        onDismiss = { tuningOpen = false },
                    )
                }
            }
        }

        item {
            ItemsGroup(title = stringResource(id = R.string.servers_subscription)) {
                SettingsOptionPicker(
                    title = stringResource(id = R.string.settings_default_proxy),
                    selected = state.settings.defaultProxyMode,
                    options = DefaultProxyMode.entries,
                    label = { it.label },
                    onChange = { onEvent(SettingsEvent.ChangeDefaultProxyMode(mode = it)) },
                )
                if (state.settings.defaultProxyMode == DefaultProxyMode.BALANCING) {
                    BaseHorizontalDivider()
                    SettingsOptionPicker(
                        title = stringResource(id = R.string.settings_balancer_strategy),
                        selected = state.settings.balancerStrategy,
                        options = BalancerStrategy.entries,
                        label = { it.label },
                        onChange = { onEvent(SettingsEvent.ChangeBalancerStrategy(strategy = it)) },
                    )
                }
            }
        }

        item {
            ItemsGroup(title = stringResource(R.string.settings_group_performance)) {
                SettingSwitchItem(
                    title = stringResource(R.string.settings_mux_title),
                    subtitle = stringResource(R.string.settings_mux_subtitle),
                    checked = state.settings.enableMux,
                    onCheckedChange = { enabled ->
                        onEvent(SettingsEvent.Toggle(
                            setting = VpnSwitch.MUX,
                            enabled = enabled,
                        ))
                    },
                )
            }
        }

        item {
            ItemsGroup(title = stringResource(R.string.settings_group_routing)) {
                SettingsOptionPicker(
                    title = stringResource(id = R.string.settings_tunnel_ip_mode),
                    selected = state.settings.tunnelIpMode,
                    options = TunnelIpMode.entries,
                    label = { it.label },
                    onChange = { onEvent(SettingsEvent.ChangeTunnelIpMode(mode = it)) },
                )
                BaseHorizontalDivider()
                SettingSwitchItem(
                    title = stringResource(id = R.string.settings_resolve_destination_title),
                    subtitle = stringResource(id = R.string.settings_resolve_destination_subtitle),
                    checked = state.settings.resolveDestination,
                    onCheckedChange = { enabled ->
                        onEvent(
                            SettingsEvent.Toggle(
                                setting = VpnSwitch.RESOLVE_DESTINATION,
                                enabled = enabled,
                            ),
                        )
                    },
                )
            }
        }

        item {
            AdvancedTuningGroup(
                domainsInput = domainsInput,
                onDomainsChange = {
                    domainsInput = it
                    onEvent(SettingsEvent.ChangeDomains(value = it))
                },
                mtuInput = mtuInput,
                mtuError = mtuError,
                onMtuChange = {
                    mtuInput = it
                    it.toIntOrNull()
                        ?.takeIf { value -> value in MTU_RANGE }
                        ?.let { onEvent(SettingsEvent.ChangeMtu(value = it)) }
                },
                logLevel = state.settings.logLevel,
                onLogLevelChange = { onEvent(SettingsEvent.ChangeLogLevel(value = it)) },
            )
        }
        item {
            SettingsLink(
                title = stringResource(id = R.string.about_app),
                onClick = onOpenAbout,
                isLandscapeMode = isLandscapeMode,
            )
        }
    }
}

@Composable
internal fun LanProxyCredentialsSection(
    state: LanCredentialsState,
    onToggle: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        TextButton(
            enabled = state != LanCredentialsState.Loading,
            onClick = onToggle,
        ) {
            Text(text = stringResource(id = if (state is LanCredentialsState.Visible) {
                R.string.lan_proxy_hide_credentials
            } else {
                R.string.lan_proxy_show_credentials
            }))
        }
        if (state is LanCredentialsState.Visible) {
            SelectionContainer {
                Text(
                    text = stringResource(R.string.lan_proxy_credentials, state.username, state.password),
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
        if (state == LanCredentialsState.Failed) {
            Text(
                text = stringResource(id = R.string.lan_proxy_credentials_failed),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdvancedTuningGroup(
    domainsInput: String,
    onDomainsChange: (String) -> Unit,
    mtuInput: String,
    mtuError: Boolean,
    onMtuChange: (String) -> Unit,
    logLevel: String,
    onLogLevelChange: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ItemsGroup(title = stringResource(R.string.settings_group_advanced)) {
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = domainsInput,
            onValueChange = onDomainsChange,
            label = { Text(stringResource(R.string.settings_split_domains_label)) },
            supportingText = { Text(stringResource(R.string.settings_split_domains_hint)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done
            ),
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = mtuInput,
            onValueChange = onMtuChange,
            label = { Text(stringResource(R.string.settings_mtu_label)) },
            isError = mtuError,
            supportingText = {
                Text(
                    stringResource(
                        if (mtuError) R.string.settings_mtu_error
                        else R.string.settings_mtu_hint,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
            OutlinedTextField(
                value = logLevel.uppercase(),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.settings_log_level_label)) },
                supportingText = { Text(stringResource(R.string.settings_log_level_hint)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier
                    .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                logLevels.forEach { level ->
                    DropdownMenuItem(
                        text = { Text(level.uppercase()) },
                        onClick = { onLogLevelChange(level); expanded = false })
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SettingsLink(
    title: String,
    onClick: () -> Unit,
    isLandscapeMode: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp, top = if (isLandscapeMode) 12.dp else 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = VpnTheme.typography.sectionTitle,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
