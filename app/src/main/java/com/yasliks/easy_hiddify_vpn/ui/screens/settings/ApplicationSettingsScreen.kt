package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsValueRow

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yasliks.easy_hiddify_vpn.prefs.AppTheme
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.AppLanguage

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.settings.BalancerStrategy
import com.yasliks.business.settings.DefaultProxyMode
import com.yasliks.business.settings.VpnCore
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.MultiplexSwitch
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsOptionPicker
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.label
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsUiState
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingsLink
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import kotlinx.collections.immutable.persistentListOf

private val logLevels = persistentListOf("trace", "debug", "info", "warn", "error", "fatal")

@Composable
internal fun ApplicationSettingsRoute(
    viewModel: SettingsViewModel,
    onOpenLogs: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ApplicationSettingsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onOpenLogs = onOpenLogs,
        onBack = onBack,
    )
}

@Composable
private fun ApplicationSettingsContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onOpenLogs: () -> Unit,
    onBack: () -> Unit,
) {
    SettingsDetailLayout(
        title = stringResource(id = R.string.settings_group_app),
        onBack = onBack,
    ) { modifier, _ ->
        Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
            AppearanceSettings()
            if (state.settings.simpleSettingsMode) {
                ItemsGroup(title = stringResource(id = R.string.settings_group_app)) {
                    AutoStartSwitch(checked = state.settings.autoStartVpn, onEvent = onEvent)
                }
                return@Column
            }
            ItemsGroup(title = stringResource(id = R.string.settings_vpn_core)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        VpnCore.entries.forEachIndexed { index, core ->
                            SegmentedButton(
                                selected = state.settings.vpnCore == core,
                                enabled = !state.vpnCoreLocked && (!core.isSingBox || state.settings.singBoxAvailable),
                                onClick = { onEvent(SettingsEvent.ChangeVpnCore(core = core)) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = VpnCore.entries.size),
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
                            text = stringResource(id = if (state.vpnCoreLocked) R.string.settings_vpn_core_disconnect_first
                                else R.string.settings_vpn_core_arm64),
                            style = VpnTheme.typography.caption,
                        )
                    }
                }
                BaseHorizontalDivider()
                AutoStartSwitch(checked = state.settings.autoStartVpn, onEvent = onEvent)
            }
            ItemsGroup(title = stringResource(id = R.string.servers_subscription)) {
                SettingSwitchItem(
                    title = stringResource(id = R.string.settings_ping_servers_on_connect),
                    subtitle = stringResource(id = R.string.settings_ping_servers_on_connect_hint),
                    checked = state.settings.pingServersOnConnect,
                    onCheckedChange = {
                        onEvent(
                            SettingsEvent.Toggle(
                                setting = VpnSwitch.PING_SERVERS_ON_CONNECT,
                                enabled = it,
                            ),
                        )
                    },
                )
                BaseHorizontalDivider()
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
            if (!state.settings.vpnCore.isSingBox) {
                ItemsGroup(title = stringResource(id = R.string.settings_group_performance)) {
                    MultiplexSwitch(checked = state.settings.enableMux, onEvent = onEvent)
                }
            }
            ItemsGroup(title = stringResource(id = R.string.settings_diagnostics)) {
                LogLevelPicker(
                    value = state.settings.logLevel,
                    onChange = { onEvent(SettingsEvent.ChangeLogLevel(value = it)) },
                )
                BaseHorizontalDivider()
                SettingsLink(label = stringResource(id = R.string.settings_view_logs), onClick = onOpenLogs)
            }
        }
    }
}

@Composable
private fun AutoStartSwitch(
    checked: Boolean,
    onEvent: (SettingsEvent) -> Unit,
) {
    SettingSwitchItem(
        title = stringResource(id = R.string.settings_auto_start_title),
        subtitle = stringResource(id = R.string.settings_auto_start_subtitle),
        checked = checked,
        onCheckedChange = { onEvent(SettingsEvent.Toggle(setting = VpnSwitch.AUTO_START, enabled = it)) },
    )
}

@Composable
private fun AppearanceSettings() {
    val context = LocalContext.current
    var theme by remember(context) { mutableStateOf(AppTheme.read(context = context)) }
    val currentLanguage = AppCompatDelegate.getApplicationLocales()[0]?.language
    var language by remember(currentLanguage) {
        mutableStateOf(AppLanguage.entries.firstOrNull { it.tag == currentLanguage } ?: AppLanguage.SYSTEM)
    }
    ItemsGroup(title = stringResource(id = R.string.settings_appearance)) {
        SettingsOptionPicker(
            title = stringResource(id = R.string.settings_language),
            selected = language,
            options = AppLanguage.entries,
            label = { it.label },
            onChange = {
                language = it
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it.tag))
            },
        )
        BaseHorizontalDivider()
        SettingsOptionPicker(
            title = stringResource(id = R.string.settings_theme),
            selected = theme,
            options = AppTheme.entries,
            label = { it.label },
            onChange = {
                theme = it
                it.apply(context = context)
            },
        )
    }
}

@Composable
private fun LogLevelPicker(
    value: String,
    onChange: (String) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        SettingsValueRow(
            title = stringResource(id = R.string.settings_log_level_title),
            value = value.uppercase(),
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            logLevels.forEach { level ->
                DropdownMenuItem(
                    text = { Text(text = level.uppercase()) },
                    onClick = {
                        expanded = false
                        onChange(level)
                    },
                )
            }
        }
    }
}
