package com.yasliks.easy_hiddify_vpn.ui.screens.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.ServerAddMenu
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.VpnControlPanel
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainUiState
import com.yasliks.easy_hiddify_vpn.uikit.components.useSideBySideLayout

@Composable
internal fun SimpleHome(
    state: MainUiState,
    serverName: String?,
    buttonContentColor: Color,
    buttonBorderColor: Color,
    onToggle: () -> Unit,
    onButtonPositioned: (Offset) -> Unit,
    onChooseServer: () -> Unit,
    onReviewUpdates: () -> Unit,
    onImport: () -> Unit,
    onAddServer: () -> Unit,
) {
    val wide = useSideBySideLayout()
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(state = rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                space = 16.dp,
                alignment = Alignment.CenterVertically,
            ),
        ) {
            VpnControlPanel(
                isConnected = state.connected,
                connectionState = state.connectionState,
                serverName = serverName,
                onToggle = if (!state.connected && state.servers.isEmpty() &&
                    !state.connectionState.isTransitioning
                ) onImport else onToggle,
                onButtonPositioned = onButtonPositioned,
                centered = !wide,
            )
            if (state.servers.isNotEmpty()) {
                OutlinedButton(
                    onClick = onChooseServer,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(
                        width = 1.dp,
                        color = buttonBorderColor,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = buttonContentColor),
                ) {
                    Text(text = stringResource(id = R.string.simple_choose_server))
                }
            }
            if (state.subscriptions.any { it.hasPendingPreview }) {
                TextButton(
                    onClick = onReviewUpdates,
                    colors = ButtonDefaults.textButtonColors(contentColor = buttonContentColor),
                ) {
                    Text(text = stringResource(id = R.string.subscription_notification_title))
                }
            }
            ServerAddMenu(
                onImportClick = onImport,
                onAddServerClick = onAddServer,
            ) { openMenu ->
                TextButton(
                    onClick = openMenu,
                    colors = ButtonDefaults.textButtonColors(contentColor = buttonContentColor),
                ) {
                    Text(text = stringResource(id = R.string.simple_add_link))
                }
            }
        }
    }
}
