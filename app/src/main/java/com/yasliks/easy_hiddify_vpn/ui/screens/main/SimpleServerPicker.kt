package com.yasliks.easy_hiddify_vpn.ui.screens.main

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.subscriptions.domain.SubscriptionTitle
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle
import com.yasliks.easy_hiddify_vpn.uikit.components.ScreenWrapper
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingsLink
import kotlinx.coroutines.launch

@Composable
internal fun SimpleServerPicker(
    viewModel: ServerViewModel,
    showGroups: Boolean,
    subscriptionUrl: String?,
    onOpenGroup: (String?) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val simpleMode = state.simpleMode ?: return
    LaunchedEffect(simpleMode) {
        if (!simpleMode) onFinish()
    }
    if (!simpleMode) return

    val serversByGroup = remember(state.servers) {
        state.servers.groupBy { it.subscriptionUrlNotNull }
    }
    val titles = remember(state.subscriptions) {
        state.subscriptions.associate { it.url to it.displayTitle }
    }
    val groupUrl = subscriptionUrl.orEmpty()
    val manualTitle = stringResource(id = R.string.simple_manual_servers)
    val subscriptionTitle = stringResource(id = R.string.servers_subscription)
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }

    ScreenWrapper(
        title = when {
            showGroups -> stringResource(id = R.string.servers_and_subscriptions)
            groupUrl.isEmpty() -> manualTitle
            else -> titles[groupUrl]?.takeIf { it.isNotBlank() }
                ?: SubscriptionTitle.fromUrl(url = groupUrl)
                ?: subscriptionTitle
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(id = R.string.cd_back),
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showGroups) {
                    if (serversByGroup.isEmpty()) {
                        item { Text(text = stringResource(id = R.string.list_servers_empty)) }
                    }
                    items(
                        items = serversByGroup.keys.sortedBy { it.isNotEmpty() },
                        key = { it },
                    ) { url ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            SettingsLink(
                                label = if (url.isEmpty()) manualTitle else
                                    titles[url]?.takeIf { it.isNotBlank() }
                                        ?: SubscriptionTitle.fromUrl(url = url)
                                        ?: subscriptionTitle,
                                onClick = { onOpenGroup(url.takeIf { it.isNotEmpty() }) },
                            )
                        }
                    }
                } else {
                    if (state.connected) {
                        item {
                            Text(
                                text = stringResource(id = R.string.simple_server_next_connection),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    if (serversByGroup[groupUrl].isNullOrEmpty()) {
                        item { Text(text = stringResource(id = R.string.list_servers_empty)) }
                    }
                    items(
                        items = serversByGroup[groupUrl].orEmpty(),
                        key = { it.id },
                    ) { server ->
                        Surface(
                            selected = server.id == state.selectedServerId,
                            enabled = !saving,
                            onClick = {
                                saving = true
                                scope.launch {
                                    try {
                                        viewModel.selectServer(serverId = server.id)
                                        onFinish()
                                    } finally {
                                        saving = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = server.id == state.selectedServerId,
                                    onClick = null,
                                )
                                ListItemTitle(
                                    text = server.name,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
