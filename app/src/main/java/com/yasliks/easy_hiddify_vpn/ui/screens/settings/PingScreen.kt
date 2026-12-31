package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.settings.PingSettings
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem

@Composable
internal fun PingRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.settings.simpleSettingsMode) {
        SettingsDetailLayout(
            title = stringResource(id = R.string.ping_settings),
            onBack = onBack,
        ) { modifier, _ ->
            Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
                ItemsGroup {
                    SettingSwitchItem(
                        title = stringResource(id = R.string.settings_ping_servers_on_connect),
                        subtitle = stringResource(id = R.string.settings_ping_servers_on_connect_hint),
                        checked = state.settings.pingServersOnConnect,
                        onCheckedChange = {
                            viewModel.onEvent(
                                event = SettingsEvent.Toggle(
                                    setting = VpnSwitch.PING_SERVERS_ON_CONNECT,
                                    enabled = it,
                                ),
                            )
                        },
                    )
                }
            }
        }
        return
    }
    PingContent(
        settings = state.settings.pingSettings,
        onSave = { viewModel.onEvent(event = SettingsEvent.ChangePingSettings(value = it)) },
        onBack = onBack,
    )
}

@Composable
private fun PingContent(
    settings: PingSettings,
    onSave: (PingSettings) -> Unit,
    onBack: () -> Unit,
) {
    var url by rememberSaveable(settings.url) { mutableStateOf(settings.url) }
    var timeout by rememberSaveable(settings.timeoutSeconds) { mutableStateOf(settings.timeoutSeconds.toString()) }
    val draft = androidx.compose.runtime.remember(url, timeout) {
        PingSettings(
            url = url.trim(),
            timeoutSeconds = timeout.toIntOrNull() ?: 0,
        )
    }
    SettingsDetailLayout(
        title = stringResource(id = R.string.ping_settings),
        onBack = onBack,
        saveEnabled = draft.isValid && draft != settings,
        onSave = { onSave(draft) },
    ) { modifier, _ ->
        Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
            ItemsGroup(title = stringResource(id = R.string.ping_proxy_test)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it.take(2048) },
                    label = { Text(text = stringResource(id = R.string.ping_url)) },
                    supportingText = { Text(text = stringResource(id = R.string.ping_url_hint)) },
                    isError = !PingSettings(url = draft.url).isValid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
                BaseHorizontalDivider()
                OutlinedTextField(
                    value = timeout,
                    onValueChange = { timeout = it.filter(Char::isDigit).take(2) },
                    label = { Text(text = stringResource(id = R.string.ping_timeout_setting)) },
                    supportingText = { Text(text = stringResource(id = R.string.ping_timeout_hint)) },
                    isError = draft.timeoutSeconds !in 5..15,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
            }
        }
    }
}
