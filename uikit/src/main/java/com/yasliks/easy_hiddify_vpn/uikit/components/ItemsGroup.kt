package com.yasliks.easy_hiddify_vpn.uikit.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
fun ItemsGroup(
    title: String = "",
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = VpnTheme.typography.itemTitle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 6.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .listPanel(color = MaterialTheme.colorScheme.listPanelColor),
        ) {
            content()
        }
    }
}
