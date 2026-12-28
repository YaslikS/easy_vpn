package com.yasliks.easy_hiddify_vpn.ui.screens.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.LanCredentialsState

@Composable
internal fun LanProxyCredentialsSection(
    state: LanCredentialsState,
    onToggle: () -> Unit,
) {
    Column {
        SettingsValueRow(
            title = stringResource(id = R.string.lan_proxy_credentials_title),
            value = stringResource(
                id = when (state) {
                    is LanCredentialsState.Visible -> R.string.lan_proxy_credentials_hide
                    LanCredentialsState.Loading -> R.string.import_working
                    else -> R.string.lan_proxy_credentials_show
                },
            ),
            enabled = state != LanCredentialsState.Loading,
            onClick = onToggle,
        )
        if (state is LanCredentialsState.Visible) {
            SelectionContainer {
                Text(
                    text = stringResource(R.string.lan_proxy_credentials, state.username, state.password),
                    modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                )
            }
        }
        if (state == LanCredentialsState.Failed) {
            Text(
                text = stringResource(id = R.string.lan_proxy_credentials_failed),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
            )
        }
    }
}
