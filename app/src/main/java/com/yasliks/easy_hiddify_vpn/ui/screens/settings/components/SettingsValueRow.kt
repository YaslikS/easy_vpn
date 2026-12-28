package com.yasliks.easy_hiddify_vpn.ui.screens.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemRow
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
internal fun SettingsValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    ListItemRow(
        modifier = Modifier.clickable(
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        ),
        trailing = {
            Text(
                text = value,
                modifier = Modifier.widthIn(max = 144.dp),
                style = VpnTheme.typography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        ListItemTitle(text = title)
    }
}
