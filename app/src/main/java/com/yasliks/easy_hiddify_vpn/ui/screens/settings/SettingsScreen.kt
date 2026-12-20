package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsUiState
import com.yasliks.easy_hiddify_vpn.uikit.components.ScreenWrapper
import com.yasliks.easy_hiddify_vpn.uikit.components.TopBar
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsListContent
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme

@Composable
internal fun SettingsRoute(
    viewModel: SettingsViewModel,
    onOpenLogs: () -> Unit,
    onOpenDns: () -> Unit,
    onOpenInbound: () -> Unit,
    onOpenTls: () -> Unit,
    onOpenRouting: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DisposableEffect(viewModel) {
        onDispose { viewModel.hideLanCredentials() }
    }
    SettingsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onOpenLogs = onOpenLogs,
        onOpenDns = onOpenDns,
        onOpenInbound = onOpenInbound,
        onOpenTls = onOpenTls,
        onOpenRouting = onOpenRouting,
        onOpenAbout = onOpenAbout,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onOpenLogs: () -> Unit,
    onOpenDns: () -> Unit,
    onOpenInbound: () -> Unit,
    onOpenTls: () -> Unit,
    onOpenRouting: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    ScreenWrapper(
        title = stringResource(R.string.settings),
        showTopBar = !isLandscape,
    ) { innerPadding ->
        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(.3f).fillMaxHeight()) {
                    TopBar(title = stringResource(R.string.settings))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.settings_reconnect_warning),
                        style = VpnTheme.typography.caption,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                SettingsListContent(
                    state = state,
                    onEvent = onEvent,
                    onOpenLogs = onOpenLogs,
                    onOpenDns = onOpenDns,
                    onOpenInbound = onOpenInbound,
                    onOpenTls = onOpenTls,
                    onOpenRouting = onOpenRouting,
                    onOpenAbout = onOpenAbout,
                    isLandscapeMode = true,
                    modifier = Modifier
                        .weight(.7f)
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                )
            }
        } else {
            SettingsListContent(
                state = state,
                onEvent = onEvent,
                onOpenLogs = onOpenLogs,
                onOpenDns = onOpenDns,
                onOpenInbound = onOpenInbound,
                onOpenTls = onOpenTls,
                onOpenRouting = onOpenRouting,
                onOpenAbout = onOpenAbout,
                isLandscapeMode = false,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentPadding = PaddingValues(bottom = 16.dp),
            )
        }
    }
}
