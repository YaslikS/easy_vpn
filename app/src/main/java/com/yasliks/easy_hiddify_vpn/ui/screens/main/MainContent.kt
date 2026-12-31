package com.yasliks.easy_hiddify_vpn.ui.screens.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.yasliks.easy_hiddify_vpn.uikit.components.useSideBySideLayout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.yasliks.easy_hiddify_vpn.uikit.components.ScreenWrapper
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.MainScreenLayout
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.ServerBottomSheet
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.ServersHeaderSection
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.TrafficSection
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.ServersListSection
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.VpnControlPanel
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainEvent
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainUiState
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import kotlin.math.hypot

@Composable
internal fun MainContent(
    state: MainUiState,
    onOpenManualSettings: () -> Unit,
    onChooseServer: () -> Unit,
    onReviewUpdates: () -> Unit,
    onEvent: (MainEvent) -> Unit,
) {
    val simpleMode = state.simpleMode ?: return
    val displayedServerName = remember(
        state.connected,
        state.serviceActiveServerName,
        state.activeServerId,
        state.selectedServerId,
        state.servers,
    ) {
        if (state.connected) {
            state.serviceActiveServerName.takeIf { it.isNotBlank() }
                ?: state.servers.firstOrNull { it.id == state.activeServerId }?.name
        } else {
            state.servers.firstOrNull { it.id == state.selectedServerId }?.name
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = useSideBySideLayout()
    val density = LocalDensity.current

    val maxRadius = remember(configuration.screenWidthDp, configuration.screenHeightDp, density) {
        val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
        val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
        hypot(screenWidthPx, screenHeightPx)
    }

    var boxPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    var buttonCenterInRoot by remember { mutableStateOf(Offset.Zero) }

    val animatedRadius by animateFloatAsState(
        targetValue = if (state.connected) maxRadius else 0f,
        animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
        label = "reveal"
    )

    val connectedSurface = VpnTheme.colors.connectedSurface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline

    val mainTextColor by animateColorAsState(
        targetValue = if (state.connected) VpnTheme.colors.onConnectedSurface else onSurfaceColor,
        animationSpec = tween(durationMillis = 1000),
        label = "mainText",
    )
    val buttonContentColor by animateColorAsState(
        targetValue = if (state.connected) VpnTheme.colors.onConnectedSurface else primaryColor,
        animationSpec = tween(durationMillis = 1000),
        label = "btnContent",
    )
    val buttonBorderColor by animateColorAsState(
        targetValue = if (state.connected) VpnTheme.colors.onConnectedSurface.copy(alpha = 0.5f) else outlineColor,
        animationSpec = tween(durationMillis = 1000),
        label = "btnBorder",
    )

    ScreenWrapper(showTopBar = false) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates ->
                    boxPositionInRoot = coordinates.positionInRoot()
                }
                .drawBehind {
                    val centerOffset = if (buttonCenterInRoot != Offset.Zero) {
                        buttonCenterInRoot - boxPositionInRoot
                    } else {
                        Offset(size.width / 2f, size.height / 2f)
                    }
                    drawCircle(connectedSurface, animatedRadius, centerOffset)
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
            ) {
                if (simpleMode) {
                    SimpleHome(
                        state = state,
                        serverName = displayedServerName,
                        buttonContentColor = buttonContentColor,
                        buttonBorderColor = buttonBorderColor,
                        onToggle = { onEvent(MainEvent.ToggleVpn) },
                        onButtonPositioned = { buttonCenterInRoot = it },
                        onChooseServer = onChooseServer,
                        onReviewUpdates = onReviewUpdates,
                        onImport = { onEvent(MainEvent.Import) },
                        onAddServer = { onEvent(MainEvent.Edit()) },
                    )
                } else MainScreenLayout(
                    isLandscape = isLandscape,
                    controls = {
                        VpnControlPanel(
                            isConnected = state.connected,
                            connectionState = state.connectionState,
                            serverName = displayedServerName,
                            onToggle = { onEvent(MainEvent.ToggleVpn) },
                            onButtonPositioned = { buttonCenterInRoot = it },
                            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                        )
                        TrafficSection(
                            traffic = state.traffic,
                            isConnected = state.connected,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    },
                    servers = {
                        if (isLandscape) Spacer(modifier = Modifier.height(8.dp))
                        ServersHeaderSection(
                            hasServers = state.servers.isNotEmpty(),
                            isPinging = state.isPinging,
                            mainTextColor = mainTextColor,
                            buttonBorderColor = buttonBorderColor,
                            buttonContentColor = buttonContentColor,
                            onPingClick = { onEvent(MainEvent.ToggleLatencyTest) },
                            onImportClick = { onEvent(MainEvent.Import) },
                            onAddServerClick = { onEvent(MainEvent.Edit()) },
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ServersListSection(
                            servers = state.servers,
                            subscriptions = state.subscriptions,
                            collapsedGroups = state.collapsedGroups,
                            onToggleGroup = { onEvent(MainEvent.ToggleGroup(key = it)) },
                            onRefreshSubscription = { onEvent(MainEvent.RefreshSubscription(url = it)) },
                            onOpenSubscription = { onEvent(MainEvent.OpenSubscription(url = it)) },
                            onConnectFastest = { onEvent(MainEvent.ConnectFastest(subscriptionUrl = it)) },
                            onPingManualServers = { onEvent(MainEvent.PingManualServers) },
                            manualSettings = state.manualSettings,
                            onOpenManualSettings = onOpenManualSettings,
                            canConnectFastest = !state.isPinging && !state.connectionState.isTransitioning,
                            onDeleteSubscription = { onEvent(MainEvent.DeleteSubscription(url = it)) },
                            pingingServerIds = state.pingingServerIds,
                            effectiveSelectedId = state.selectedServerId,
                            activeServerId = state.activeServerId,
                            isConnected = state.connected,
                            onConnectClick = { onEvent(MainEvent.Connect(server = it)) },
                            onEditClick = { onEvent(MainEvent.Edit(server = it)) },
                            onCopyClick = { onEvent(MainEvent.Copy(server = it)) },
                            onDeleteClick = { onEvent(MainEvent.Delete(server = it)) },
                            modifier = Modifier.weight(weight = 1f, fill = false),
                        )
                    },
                )
            }

            state.editor?.let { draft ->
                ServerBottomSheet(
                    draft = draft,
                    onNameChange = { onEvent(MainEvent.EditorName(value = it)) },
                    onConfigChange = { onEvent(MainEvent.EditorConfig(value = it)) },
                    onDismiss = { onEvent(MainEvent.CloseEditor) },
                    onSave = { onEvent(MainEvent.SaveEditor) },
                )
            }
        }
    }
}
