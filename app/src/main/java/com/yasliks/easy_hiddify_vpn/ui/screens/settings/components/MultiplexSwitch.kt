package com.yasliks.easy_hiddify_vpn.ui.screens.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem

@Composable
internal fun MultiplexSwitch(
    checked: Boolean,
    onEvent: (SettingsEvent) -> Unit,
) {
    SettingSwitchItem(
        title = stringResource(id = R.string.settings_mux_title),
        subtitle = stringResource(id = R.string.settings_mux_subtitle),
        checked = checked,
        onCheckedChange = { onEvent(SettingsEvent.Toggle(setting = VpnSwitch.MUX, enabled = it)) },
    )
}
