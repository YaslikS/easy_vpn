package com.yasliks.easy_hiddify_vpn.ui.screens.main.components

import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle

import com.yasliks.easy_hiddify_vpn.uikit.components.SwipeActionRow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yasliks.business.servers.SavedServer
import com.yasliks.business.subscriptions.domain.Subscription
import com.yasliks.business.subscriptions.domain.SubscriptionTraffic
import android.text.format.Formatter
import androidx.compose.ui.platform.LocalContext
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.business.subscriptions.domain.SubscriptionTitle
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.ui.components.common.ServerItem
import com.yasliks.easy_hiddify_vpn.ui.components.common.ServerItemActions
import com.yasliks.easy_hiddify_vpn.uikit.components.listPanel
import com.yasliks.easy_hiddify_vpn.uikit.components.listPanelColor
import com.yasliks.easy_hiddify_vpn.ui.components.common.rememberSubscriptionTime
import com.yasliks.easy_hiddify_vpn.ui.components.common.subscriptionRemainingLabel
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.ServerGroup
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import com.yasliks.business.vpn.VpnTraffic
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun MainScreenLayout(
    isLandscape: Boolean,
    controls: @Composable () -> Unit,
    servers: @Composable ColumnScope.() -> Unit,
) {
    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(space = 24.dp),
        ) {
            Column(
                modifier = Modifier.weight(weight = 0.4f)
                    .fillMaxHeight()
                    .verticalScroll(state = rememberScrollState()),
            ) { controls() }
            Column(
                modifier = Modifier.weight(weight = 0.6f).fillMaxHeight(),
                content = servers,
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            controls()
            servers()
        }
    }
}

@Composable
internal fun TrafficSection(
    traffic: VpnTraffic,
    isConnected: Boolean,
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TrafficCard(
            title = stringResource(R.string.download),
            speed = traffic.downloadSpeed,
            total = traffic.downloadTotal,
            icon = Icons.Rounded.ArrowDownward,
            iconTint = VpnTheme.colors.success,
            isConnected = isConnected,
            modifier = Modifier.weight(1f)
        )
        TrafficCard(
            title = stringResource(R.string.upload),
            speed = traffic.uploadSpeed,
            total = traffic.uploadTotal,
            icon = Icons.Rounded.ArrowUpward,
            iconTint = VpnTheme.colors.upload,
            isConnected = isConnected,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun ServersHeaderSection(
    hasServers: Boolean,
    isPinging: Boolean,
    mainTextColor: Color,
    buttonBorderColor: Color,
    buttonContentColor: Color,
    onPingClick: () -> Unit,
    onImportClick: () -> Unit,
    onAddServerClick: () -> Unit
) {
    val cancelPingDescription = stringResource(id = R.string.cancel)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(id = R.string.servers_and_subscriptions),
                style = VpnTheme.typography.sectionTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
                color = mainTextColor
            )

            if (hasServers) {
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onPingClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    if (isPinging) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp).semantics {
                                contentDescription = cancelPingDescription
                            },
                            color = mainTextColor,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = stringResource(R.string.cd_ping_servers),
                            tint = mainTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        ServerAddMenu(
            onImportClick = onImportClick,
            onAddServerClick = onAddServerClick,
        ) { openMenu ->
            OutlinedButton(
                onClick = openMenu,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp),
                border = BorderStroke(width = 1.dp, color = buttonBorderColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = buttonContentColor),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = stringResource(id = R.string.add), style = VpnTheme.typography.caption, maxLines = 1)
            }
        }
    }
}

@Composable
internal fun ServerAddMenu(
    onImportClick: () -> Unit,
    onAddServerClick: () -> Unit,
    button: @Composable (() -> Unit) -> Unit,
) {
    var showAddMenu by remember { mutableStateOf(false) }
    Box {
        button { showAddMenu = true }
        DropdownMenu(
            expanded = showAddMenu,
            onDismissRequest = { showAddMenu = false },
        ) {
            DropdownMenuItem(
                text = { Text(text = stringResource(id = R.string.import_menu_server)) },
                onClick = {
                    showAddMenu = false
                    onAddServerClick()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(id = R.string.import_servers)) },
                onClick = {
                    showAddMenu = false
                    onImportClick()
                },
            )
        }
    }
}

@Composable
internal fun ServersListSection(
    servers: ImmutableList<SavedServer>,
    subscriptions: ImmutableList<Subscription>,
    collapsedGroups: ImmutableSet<String>,
    onToggleGroup: (String) -> Unit,
    onRefreshSubscription: (String) -> Unit,
    onOpenSubscription: (String) -> Unit,
    onConnectFastest: (String) -> Unit,
    onPingManualServers: () -> Unit,
    manualSettings: com.yasliks.business.servers.ManualServerSettings,
    onOpenManualSettings: () -> Unit,
    canConnectFastest: Boolean,
    onDeleteSubscription: (String) -> Unit,
    pingingServerIds: ImmutableSet<Int>,
    effectiveSelectedId: Int,
    activeServerId: Int?,
    isConnected: Boolean,
    onConnectClick: (SavedServer) -> Unit,
    onEditClick: (SavedServer) -> Unit,
    onCopyClick: (SavedServer) -> Unit,
    onDeleteClick: (SavedServer) -> Unit,
    modifier: Modifier = Modifier,
    onOpenGroup: ((String) -> Unit)? = null,
    onlyGroup: String? = null,
    onSelectServer: ((SavedServer) -> Unit)? = null,
) {
    val groups = remember(servers) {
        servers.groupBy { it.subscriptionUrlNotNull }.entries
            .sortedBy { it.key.isNotEmpty() }
            .map { (url, items) ->
                ServerGroup(
                    subscriptionUrl = url,
                    servers = items.toImmutableList(),
                )
            }.toImmutableList()
    }
    val subscriptionSorts = remember(subscriptions) {
        subscriptions.associate { it.url to it.sort }
    }
    val alwaysExpanded = remember(subscriptions) {
        subscriptions.filterNot { it.allowCollapse }.map { it.url }.toSet()
    }
    val titles = remember(subscriptions) {
        subscriptions.associate {
            it.url to (it.displayTitle.takeIf { title -> title.isNotEmpty() } ?: SubscriptionTitle.fromUrl(url = it.url))
        }
    }
    val expirationByUrl = remember(subscriptions) {
        subscriptions.filter { it.expiresAtNotNull > 0 }.associate { it.url to it.expiresAtNotNull }
    }
    val trafficByUrl = remember(subscriptions) {
        subscriptions.mapNotNull { entry -> entry.traffic?.let { entry.url to it } }.toMap()
    }
    val now by rememberSubscriptionTime(active = expirationByUrl.isNotEmpty())
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
    ) {
        groups.forEachIndexed { groupIndex, serverGroup ->
            val (url, unsortedGroup) = serverGroup
            if (onlyGroup != null && url != onlyGroup) return@forEachIndexed
            val sort = if (url.isEmpty()) manualSettings.sort else subscriptionSorts[url]
            val group = sort?.sort(servers = unsortedGroup)?.toImmutableList() ?: unsortedGroup
            val groupKey = serverGroup.key
            val canCollapse = if (url.isEmpty()) manualSettings.allowCollapse else url !in alwaysExpanded
            val expanded = onlyGroup != null || (onOpenGroup == null && (!canCollapse || groupKey !in collapsedGroups))
            item(key = groupKey) {
                Column(modifier = Modifier.animateItem()) {
                    if (onlyGroup == null && groupIndex > 0 &&
                        (onOpenGroup != null || groups[groupIndex - 1].key in collapsedGroups)
                    ) {
                        BaseHorizontalDivider(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            color = if (isConnected) VpnTheme.colors.onConnectedSurface.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            thickness = 1f,
                        )
                    }
                    SwipeActionRow(
                        enabled = onSelectServer == null && onOpenGroup == null,
                        isConnected = isConnected,
                        primaryActionIcon = Icons.Default.Settings,
                        onPrimaryAction = {
                            if (url.isEmpty()) onOpenManualSettings() else onOpenSubscription(url)
                        },
                        onDelete = { onDeleteSubscription(url) },
                        deleteTitle = stringResource(id = R.string.import_delete_subscription),
                        deleteMessage = stringResource(id = R.string.import_delete_subscription_message),
                        deleteEnabled = url.isNotEmpty(),
                        restingShape = RoundedCornerShape(12.dp),
                    ) {
                        ServerGroupHeader(
                            title = if (url.isEmpty()) {
                                stringResource(id = R.string.servers_added)
                            } else {
                                titles[url] ?: SubscriptionTitle.fromUrl(url = url)
                                    ?: stringResource(id = R.string.servers_subscription)
                            },
                            expiresAt = expirationByUrl[url] ?: 0L,
                            traffic = trafficByUrl[url],
                            now = if (url in expirationByUrl) now else 0L,
                            expanded = expanded,
                            isConnected = isConnected,
                            onToggle = when {
                                onOpenGroup != null -> ({ onOpenGroup(url) })
                                onlyGroup == null && canCollapse -> ({ onToggleGroup(groupKey) })
                                else -> null
                            },
                            onRefresh = { onRefreshSubscription(url) },
                            onAutoSelect = if (url.isNotEmpty()) ({ onConnectFastest(url) }) else onPingManualServers,
                            latencyActionLabel = if (url.isNotEmpty()) {
                                R.string.auto_select_server
                            } else {
                                R.string.ping_manual_servers
                            },
                            autoSelectEnabled = canConnectFastest,
                        )
                    }
                }
            }
            if (!expanded) return@forEachIndexed
            itemsIndexed(
                items = group,
                key = { _, server -> server.id },
            ) { index, server ->
                Column(
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = tween(durationMillis = 220),
                            fadeOutSpec = tween(durationMillis = 150),
                        )
                        .listPanel(
                            color = if (isConnected) VpnTheme.colors.onConnectedSurface.copy(alpha = 0.05f)
                            else MaterialTheme.colorScheme.listPanelColor,
                            shape = RoundedCornerShape(
                                topStart = if (index == 0) 16.dp else 0.dp,
                                topEnd = if (index == 0) 16.dp else 0.dp,
                                bottomStart = if (index == group.lastIndex) 16.dp else 0.dp,
                                bottomEnd = if (index == group.lastIndex) 16.dp else 0.dp,
                            ),
                        ),
                ) {
                    ServerItem(
                        server = server,
                        isPinging = server.id in pingingServerIds,
                        isSelected = server.id == effectiveSelectedId,
                        isCurrentConnected = isConnected && activeServerId == server.id,
                        isVpnActive = isConnected,
                        hideSettings = onSelectServer != null || subscriptions.any {
                            it.url == server.subscriptionUrlNotNull && it.hideServerSettings
                        },
                        onSelect = onSelectServer?.let { select -> { select(server) } },
                        actions = if (onSelectServer != null) null else ServerItemActions(
                            onConnect = { onConnectClick(server) },
                            onEdit = { onEditClick(server) },
                            onCopy = { onCopyClick(server) },
                            onDelete = { onDeleteClick(server) },
                        ),
                    )
                    if (index < group.lastIndex) BaseHorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun ServerGroupHeader(
    title: String,
    expiresAt: Long,
    traffic: SubscriptionTraffic?,
    now: Long,
    expanded: Boolean,
    isConnected: Boolean,
    onToggle: (() -> Unit)?,
    onRefresh: () -> Unit,
    onAutoSelect: () -> Unit,
    latencyActionLabel: Int,
    autoSelectEnabled: Boolean,
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "serverGroupArrow",
    )
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = onToggle != null,
                role = Role.Button,
                onClick = { onToggle?.invoke() },
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            ListItemTitle(
                text = title,
                style = VpnTheme.typography.itemTitle,
                color = if (isConnected) VpnTheme.colors.onConnectedSurface else MaterialTheme.colorScheme.onSurface,
            )
            if (traffic != null) {
                SubscriptionTrafficIndicator(
                    traffic = traffic,
                    isConnected = isConnected,
                )
            }
            if (expiresAt > 0) {
                Text(
                    text = subscriptionRemainingLabel(expiresAt = expiresAt, now = now),
                    style = VpnTheme.typography.caption,
                    color = when {
                        isConnected -> VpnTheme.colors.onConnectedSurface.copy(alpha = 0.85f)
                        expiresAt <= now -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (expiresAt <= now) {
                    TextButton(
                        onClick = onRefresh,
                        modifier = Modifier.height(32.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (isConnected) VpnTheme.colors.onConnectedSurface else MaterialTheme.colorScheme.primary,
                        ),
                        contentPadding = PaddingValues(
                            horizontal = 12.dp,
                            vertical = 0.dp,
                        ),
                    ) {
                        Text(text = stringResource(id = R.string.import_refresh))
                    }
                }
            }
        }
        IconButton(
            onClick = onAutoSelect,
            enabled = autoSelectEnabled,
        ) {
            Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = stringResource(id = latencyActionLabel),
            )
        }
        if (onToggle != null) Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription = null,
            tint = if (isConnected) VpnTheme.colors.onConnectedSurface else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.rotate(arrowRotation),
        )
    }
}

@Composable
private fun SubscriptionTrafficIndicator(
    traffic: SubscriptionTraffic,
    isConnected: Boolean,
) {
    val context = LocalContext.current
    val label = stringResource(
        R.string.subscription_traffic_usage,
        Formatter.formatFileSize(context, traffic.usedBytes),
        traffic.totalBytes?.let { Formatter.formatFileSize(context, it) }
            ?: stringResource(id = R.string.subscription_traffic_unlimited),
    )
    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(
            text = label,
            style = VpnTheme.typography.caption,
            color = if (isConnected) VpnTheme.colors.onConnectedSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (traffic.progress != null) {
            LinearProgressIndicator(
                progress = { traffic.progress ?: 0f },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
    }
}
