package com.yasliks.easy_hiddify_vpn.ui.screens.main

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.subscriptions.domain.SubscriptionTitle
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.ServersListSection
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainEvent
import com.yasliks.easy_hiddify_vpn.uikit.components.ScreenWrapper
import kotlinx.coroutines.launch

@Composable
internal fun SimpleServerPicker(
    viewModel: ServerViewModel,
    groupUrl: String?,
    onOpenGroup: ((String) -> Unit)?,
    onRefresh: (String) -> Unit,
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
        title = when {
            groupUrl == null -> stringResource(id = R.string.servers_and_subscriptions)
            groupUrl.isEmpty() -> stringResource(id = R.string.servers_added)
            else -> state.subscriptions.firstOrNull { it.url == groupUrl }
                ?.displayTitle?.takeIf { it.isNotBlank() }
                ?: SubscriptionTitle.fromUrl(url = groupUrl)
                ?: stringResource(id = R.string.servers_subscription)
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(id = R.string.cd_back),
                )
            }
        },
        actions = {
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
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            if (state.servers.none { groupUrl == null || it.subscriptionUrlNotNull == groupUrl }) {
                Text(text = stringResource(id = R.string.list_servers_empty))
            } else if (groupUrl != null && state.connected) {
                Text(
                    text = stringResource(id = R.string.simple_server_next_connection),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            ServersListSection(
                servers = state.servers,
                subscriptions = state.subscriptions,
                collapsedGroups = state.collapsedGroups,
                onToggleGroup = {},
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
                onDeleteSubscription = {},
                pingingServerIds = state.pingingServerIds,
                effectiveSelectedId = state.selectedServerId,
                activeServerId = state.activeServerId,
                isConnected = state.connected,
                onConnectClick = {},
                onEditClick = {},
                onCopyClick = {},
                onDeleteClick = {},
                onOpenGroup = onOpenGroup,
                onlyGroup = groupUrl,
                onSelectServer = { server ->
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
