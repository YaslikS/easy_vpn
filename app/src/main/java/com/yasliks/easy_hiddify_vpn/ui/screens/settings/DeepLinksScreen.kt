package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import android.content.ClipData
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingsLink
import kotlinx.coroutines.launch

private val vpnLinks = listOf("easyvpn://connect", "easyvpn://disconnect", "easyvpn://toggle")
private val importLinks = listOf(
    "easyvpn://import/server?data=…",
    "easyvpn://import/servers?data=…",
    "easyvpn://import/subscription?url=…",
    "easyvpn://import/subscriptions?data=…",
)

@Composable
internal fun DeepLinksScreen(onBack: () -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val title = stringResource(id = R.string.settings_deep_links)
    SettingsDetailLayout(title = title, onBack = onBack) { modifier, _ ->
        Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
            ItemsGroup(title = stringResource(id = R.string.settings_deep_links_vpn)) {
                vpnLinks.forEachIndexed { index, link ->
                    if (index > 0) BaseHorizontalDivider()
                    SettingsLink(label = link, onClick = {
                        scope.launch { clipboard.setClipEntry(clipEntry = ClipEntry(ClipData.newPlainText(title, link))) }
                    })
                }
            }
            ItemsGroup(title = stringResource(id = R.string.import_servers)) {
                importLinks.forEachIndexed { index, link ->
                    if (index > 0) BaseHorizontalDivider()
                    SettingsLink(label = link, onClick = {
                        scope.launch { clipboard.setClipEntry(clipEntry = ClipEntry(ClipData.newPlainText(title, link))) }
                    })
                }
                BaseHorizontalDivider()
                Text(
                    text = stringResource(id = R.string.settings_deep_links_encoding),
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}
