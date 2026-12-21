package com.yasliks.easy_hiddify_vpn.ui.screens.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
