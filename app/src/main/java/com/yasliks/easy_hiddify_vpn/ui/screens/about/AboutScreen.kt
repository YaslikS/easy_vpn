package com.yasliks.easy_hiddify_vpn.ui.screens.about

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.easy_hiddify_vpn.BuildConfig
import com.yasliks.business.vpn.VpnCoreVersions
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.about.model.SubscriptionHwid
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsDetailLayout
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingsLink
import com.yasliks.easy_hiddify_vpn.uikit.components.listPanel
import com.yasliks.easy_hiddify_vpn.uikit.components.listPanelColor
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch

private const val PROJECT_URL = "https://github.com/YaslikS/easy_vpn"

@Composable
internal fun AboutRoute(
    viewModel: AboutViewModel,
    onBack: () -> Unit,
) {
    val hwids by viewModel.subscriptionHwids.collectAsStateWithLifecycle(initialValue = persistentListOf())
    val hiddifyVersion = remember(viewModel) { viewModel.versions.hiddify }
    val clipboard = LocalClipboard.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val hwidLabel = stringResource(id = R.string.about_hwid)
    AboutContent(
        hwids = hwids,
        versions = viewModel.versions,
        hiddifyVersion = hiddifyVersion,
        onOpenLink = uriHandler::openUri,
        onCopyHwid = { value ->
            scope.launch {
                clipboard.setClipEntry(
                    clipEntry = ClipEntry(ClipData.newPlainText(hwidLabel, value)),
                )
            }
        },
        onBack = onBack,
    )
}

@Composable
private fun AboutContent(
    hwids: ImmutableList<SubscriptionHwid>,
    versions: VpnCoreVersions,
    hiddifyVersion: String,
    onOpenLink: (String) -> Unit,
    onCopyHwid: (String) -> Unit,
    onBack: () -> Unit,
) {
    SettingsDetailLayout(
        title = stringResource(id = R.string.about_app),
        onBack = onBack,
    ) { modifier, _ ->
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = 24.dp,
            ),
        ) {
            item(key = "versions") {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    ItemsGroup(title = stringResource(id = R.string.about_app)) {
                        AboutValue(
                            label = stringResource(id = R.string.about_app_version),
                            value = stringResource(R.string.about_version_value, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        )
                        BaseHorizontalDivider()
                        AboutValue(
                            label = stringResource(id = R.string.about_hiddify_sdk),
                            value = versions.hiddifySdk.ifBlank { stringResource(id = R.string.about_version_unknown) },
                        )
                        BaseHorizontalDivider()
                        AboutValue(
                            label = stringResource(id = R.string.about_hiddify_version),
                            value = versions.hiddifyCoreRelease,
                        )
                        BaseHorizontalDivider()
                        AboutValue(
                            label = stringResource(id = R.string.about_hiddify_embedded_engine),
                            value = hiddifyVersion,
                        )
                        BaseHorizontalDivider()
                        AboutValue(
                            label = stringResource(id = R.string.about_singbox_sdk),
                            value = versions.singBoxSdk.ifBlank { stringResource(id = R.string.about_version_unknown) },
                        )
                        BaseHorizontalDivider()
                        AboutValue(
                            label = stringResource(id = R.string.about_singbox_version),
                            value = versions.singBox,
                        )
                    }
                }
            }
            item(key = "links") {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    ItemsGroup(title = stringResource(id = R.string.about_links)) {
                        SettingsLink(
                            label = stringResource(id = R.string.about_source),
                            onClick = { onOpenLink(PROJECT_URL) },
                        )
                        BaseHorizontalDivider()
                        SettingsLink(
                            label = stringResource(id = R.string.about_license),
                            onClick = { onOpenLink("$PROJECT_URL/blob/HEAD/LICENSE.md") },
                        )
                        BaseHorizontalDivider()
                        SettingsLink(
                            label = stringResource(id = R.string.about_libraries),
                            onClick = { onOpenLink("$PROJECT_URL#third-parties-and-components") },
                        )
                        BaseHorizontalDivider()
                        SettingsLink(
                            label = stringResource(id = R.string.about_support),
                            onClick = { onOpenLink("$PROJECT_URL/issues") },
                        )
                    }
                }
            }
            item(key = "device") {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(
                        text = stringResource(id = R.string.about_device),
                        style = VpnTheme.typography.itemTitle,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().listPanel(
                            color = MaterialTheme.colorScheme.listPanelColor,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (hwids.isEmpty()) 16.dp else 0.dp,
                                bottomEnd = if (hwids.isEmpty()) 16.dp else 0.dp,
                            ),
                        ),
                    ) {
                        AboutValue(
                            label = stringResource(id = R.string.about_android_version),
                            value = Build.VERSION.RELEASE,
                        )
                        BaseHorizontalDivider()
                        AboutValue(
                            label = stringResource(id = R.string.about_device_model),
                            value = Build.MODEL,
                        )
                        BaseHorizontalDivider()
                        Text(
                            text = stringResource(id = if (hwids.isEmpty()) R.string.about_hwid_empty else R.string.about_hwid_description),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            style = VpnTheme.typography.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            itemsIndexed(
                items = hwids,
                key = { _, hwid -> hwid.value },
            ) { index, hwid ->
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).listPanel(
                        color = MaterialTheme.colorScheme.listPanelColor,
                        shape = RoundedCornerShape(
                            topStart = 0.dp,
                            topEnd = 0.dp,
                            bottomStart = if (index == hwids.lastIndex) 16.dp else 0.dp,
                            bottomEnd = if (index == hwids.lastIndex) 16.dp else 0.dp,
                        ),
                    ),
                ) {
                    BaseHorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clickable(onClickLabel = stringResource(id = R.string.about_copy_hwid)) { onCopyHwid(hwid.value) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            ListItemTitle(text = hwid.server, style = MaterialTheme.typography.bodyLarge)
                            Text(text = hwid.value, style = VpnTheme.typography.caption)
                        }
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutValue(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ListItemTitle(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
