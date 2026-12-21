package com.yasliks.easy_hiddify_vpn.ui.screens.routing.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yasliks.business.settings.TunnelIpMode
import com.yasliks.business.settings.VpnSettings
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsOptionPicker
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.label
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem

@Composable
internal fun RoutingOptions(
    settings: VpnSettings,
    onEvent: (SettingsEvent) -> Unit,
) {
    var domainsInput by rememberSaveable(settings.customDirectDomains) { mutableStateOf(settings.customDirectDomains) }
    SettingsOptionPicker(
        title = stringResource(id = R.string.settings_tunnel_ip_mode),
        selected = settings.tunnelIpMode,
        options = TunnelIpMode.entries,
        label = { it.label },
        onChange = { onEvent(SettingsEvent.ChangeTunnelIpMode(mode = it)) },
    )
    BaseHorizontalDivider()
    SettingSwitchItem(
        title = stringResource(id = R.string.settings_resolve_destination_title),
        subtitle = stringResource(id = R.string.settings_resolve_destination_subtitle),
        checked = settings.resolveDestination,
        onCheckedChange = { onEvent(SettingsEvent.Toggle(setting = VpnSwitch.RESOLVE_DESTINATION, enabled = it)) },
    )
    BaseHorizontalDivider()
    OutlinedTextField(
        value = domainsInput,
        onValueChange = {
            domainsInput = it
            onEvent(SettingsEvent.ChangeDomains(value = it))
        },
        label = { Text(text = stringResource(id = R.string.settings_split_domains_label)) },
        supportingText = { Text(text = stringResource(id = R.string.settings_split_domains_hint)) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
    )
}
