package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.navigation.AppRoute
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.ScreenWrapper
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingsLink
import com.yasliks.easy_hiddify_vpn.uikit.components.TopBar

@Composable
internal fun SettingsRoute(
    viewModel: SettingsViewModel,
    onOpen: (AppRoute) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ScreenWrapper(
        title = stringResource(id = R.string.settings),
        showTopBar = LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE,
    ) { padding ->
        if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(.3f)) {
                    TopBar(title = stringResource(id = R.string.settings))
                }
                SettingsContent(
                    singBox = state.settings.vpnCore.isSingBox,
                    onOpen = onOpen,
                    modifier = Modifier.weight(.7f).statusBarsPadding(),
                )
            }
        } else {
            SettingsContent(
                singBox = state.settings.vpnCore.isSingBox,
                onOpen = onOpen,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun SettingsContent(
    singBox: Boolean,
    onOpen: (AppRoute) -> Unit,
    modifier: Modifier,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
        ItemsGroup {
            SettingsLink(label = stringResource(id = R.string.settings_group_app), onClick = { onOpen(AppRoute.ApplicationSettings) })
            BaseHorizontalDivider()
            SettingsLink(label = stringResource(id = R.string.dns_settings), onClick = { onOpen(AppRoute.Dns) })
            BaseHorizontalDivider()
            SettingsLink(label = stringResource(id = R.string.settings_routing), onClick = { onOpen(AppRoute.RoutingRules) })
            BaseHorizontalDivider()
            SettingsLink(label = stringResource(id = R.string.settings_inbound), onClick = { onOpen(AppRoute.Inbound) })
            BaseHorizontalDivider()
            SettingsLink(label = stringResource(id = R.string.settings_tls), onClick = { onOpen(AppRoute.Tls) })
            if (singBox) {
                BaseHorizontalDivider()
                SettingsLink(label = stringResource(id = R.string.singbox_tuning), onClick = { onOpen(AppRoute.SingBoxTuning) })
            }
            BaseHorizontalDivider()
            SettingsLink(label = stringResource(id = R.string.about_app), onClick = { onOpen(AppRoute.About) })
        }
    }
}
