package com.yasliks.easy_hiddify_vpn.ui.screens.main

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.ServersListSection
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainEvent
import com.yasliks.easy_hiddify_vpn.uikit.components.ScreenWrapper
import com.yasliks.easy_hiddify_vpn.uikit.components.useSideBySideLayout
import kotlinx.coroutines.launch

@Composable
internal fun SimpleServerPicker(
    viewModel: ServerViewModel,
    onRefresh: (String) -> Unit,
    onRefreshAll: (List<String>) -> Unit,
    onDeleteSubscription: (String) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val simpleMode = state.simpleMode ?: return
    LaunchedEffect(simpleMode) {
        if (!simpleMode) onFinish()
    }
    if (!simpleMode) return

    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    ScreenWrapper(
        title = stringResource(id = R.string.servers_and_subscriptions),
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(id = R.string.cd_back),
                )
            }
        },
        actions = {
            if (state.subscriptions.isNotEmpty()) {
                IconButton(onClick = {
                    onRefreshAll(state.subscriptions.sortedByDescending { it.hasPendingPreview }.map { it.url })
                }) {
                    val hasPending = state.subscriptions.any { it.hasPendingPreview }
                    BadgedBox(badge = { if (hasPending) Badge() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(id = if (hasPending) {
                                R.string.subscription_notification_title
                            } else {
                                R.string.refresh_subscriptions
                            }),
                        )
                    }
                }
            }
            if (state.servers.isNotEmpty()) {
                val pingLabel = stringResource(id = if (state.isPinging) R.string.cancel else R.string.cd_ping_servers)
                IconButton(
                    onClick = { viewModel.onEvent(event = MainEvent.ToggleLatencyTest) },
                    modifier = Modifier.semantics { contentDescription = pingLabel },
                ) {
                    if (state.isPinging) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                        )
                    }
                }
            }
        },
    ) { padding ->
        val configuration = LocalConfiguration.current
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(padding)
                .then(
                    if (useSideBySideLayout()) {
                        Modifier.wrapContentWidth(align = Alignment.CenterHorizontally)
                            .width((configuration.screenWidthDp * 0.6f).dp)
                    } else {
                        Modifier.padding(horizontal = 16.dp)
                    },
                ),
        ) {
            if (state.servers.isEmpty()) {
                Text(text = stringResource(id = R.string.list_servers_empty))
            } else if (state.connected) {
                Text(
                    text = stringResource(id = R.string.simple_server_next_connection),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            ServersListSection(
                servers = state.servers,
                subscriptions = state.subscriptions,
                collapsedGroups = state.collapsedGroups,
                onToggleGroup = { key -> viewModel.onEvent(event = MainEvent.ToggleGroup(key = key)) },
                onRefreshSubscription = onRefresh,
                onOpenSubscription = {},
                onConnectFastest = { url ->
                    viewModel.onEvent(event = MainEvent.ConnectFastest(subscriptionUrl = url))
                    onFinish()
                },
                onPingManualServers = { viewModel.onEvent(event = MainEvent.PingManualServers) },
                manualSettings = state.manualSettings,
                onOpenManualSettings = {},
                canConnectFastest = !state.isPinging && !state.connectionState.isTransitioning,
                onDeleteSubscription = onDeleteSubscription,
                pingingServerIds = state.pingingServerIds,
                effectiveSelectedId = state.selectedServerId,
                activeServerId = state.activeServerId,
                isConnected = state.connected,
                useConnectedColors = false,
                onEditClick = {},
                onCopyClick = {},
                onDeleteClick = { server -> viewModel.onEvent(event = MainEvent.Delete(server = server)) },
                showSettings = false,
                onConnectClick = { server ->
                    if (!saving) {
                        saving = true
                        scope.launch {
                            try {
                                viewModel.selectServer(serverId = server.id)
                                onFinish()
                            } finally {
                                saving = false
                            }
                        }
                    }
                },
            )
        }
    }
}
