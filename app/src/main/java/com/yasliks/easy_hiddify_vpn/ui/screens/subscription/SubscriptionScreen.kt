package com.yasliks.easy_hiddify_vpn.ui.screens.subscription

import android.Manifest
import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.platform.LocalConfiguration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat

import android.text.format.Formatter
import android.content.ClipData
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.business.servers.SavedServer
import com.yasliks.business.subscriptions.domain.Subscription
import com.yasliks.business.subscriptions.domain.SubscriptionTitle
import com.yasliks.business.subscriptions.domain.SubscriptionSort
import com.yasliks.business.subscriptions.domain.SubscriptionCleanup
import com.yasliks.business.subscriptions.domain.ImportPreview
import com.yasliks.business.subscriptions.domain.SubscriptionRequestOptions
import com.yasliks.business.subscriptions.domain.SubscriptionAutoConnect
import com.yasliks.business.subscriptions.domain.SubscriptionWifiSwitch
import com.yasliks.business.routing.SubscriptionRoutingProfile
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.SettingsOptionPicker
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.components.common.ServerItem
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemRow
import com.yasliks.easy_hiddify_vpn.uikit.components.ListItemTitle
import com.yasliks.easy_hiddify_vpn.uikit.theme.VpnTheme
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingSwitchItem
import com.yasliks.easy_hiddify_vpn.uikit.components.listPanel
import com.yasliks.easy_hiddify_vpn.uikit.components.listPanelColor
import com.yasliks.easy_hiddify_vpn.uikit.components.useSideBySideLayout
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun SubscriptionRoute(
    url: String,
    simpleMode: Boolean,
    viewModel: SubscriptionViewModel,
    onRefresh: (String) -> Unit,
    onPreview: (String, ImportPreview) -> Boolean,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val preview by viewModel.preview.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val loadFailed by viewModel.loadFailed.collectAsStateWithLifecycle()
    LaunchedEffect(url, state.first) {
        state.first.firstOrNull { it.url == url }?.let {
            if (viewModel.shouldRefreshOnOpen(url = url, enabled = it.refreshOnOpen)) viewModel.downloadPreview(url = url)
        }
    }
    SubscriptionContent(
        url = url,
        simpleMode = simpleMode,
        subscription = state.first.firstOrNull { it.url == url },
        servers = remember(state.second, state.first, url) {
            (state.first.firstOrNull { it.url == url }?.sort ?: SubscriptionSort.LATENCY)
                .sort(servers = state.second.filter { it.subscriptionUrlNotNull == url }).toImmutableList()
        },
        onSort = { sort -> viewModel.setSort(url = url, sort = sort) },
        onRefreshOnOpen = { enabled -> viewModel.setRefreshOnOpen(url = url, enabled = enabled) },
        onRequestOptions = { options -> viewModel.setRequestOptions(url = url, options = options) },
        onAutoRefreshHours = { hours -> viewModel.setAutoRefreshHours(url = url, hours = hours) },
        onOpenPendingPreview = {
            viewModel.openPendingPreview(url = url) { pending -> onPreview(url, pending) }
        },
        loading = loading,
        loadFailed = loadFailed,
        hasPreview = preview != null,
        onOpenPreview = {
            preview?.let {
                if (onPreview(url, it)) viewModel.consumePreview()
            }
        },
        onRetry = { viewModel.downloadPreview(url = url) },
        onRefresh = { onRefresh(url) },
        onRename = { title -> viewModel.rename(url = url, title = title) },
        onRemoveUnreachable = { candidates -> viewModel.removeUnreachable(url = url, candidates = candidates) },
        onBack = onBack,
        extraSettings = {
            state.first.firstOrNull { it.url == url }?.let { subscription ->
                ItemsGroup(title = stringResource(id = R.string.subscription_opening_behavior)) {
                    SettingsOptionPicker(
                        title = stringResource(id = R.string.subscription_wifi_switch),
                        selected = subscription.wifiSwitch,
                        options = SubscriptionWifiSwitch.entries,
                        label = {
                            when (it) {
                                SubscriptionWifiSwitch.DISABLED -> R.string.subscription_auto_refresh_disabled
                                SubscriptionWifiSwitch.NOTIFY -> R.string.subscription_wifi_notify
                                SubscriptionWifiSwitch.SWITCH -> R.string.subscription_wifi_switch_only
                                SubscriptionWifiSwitch.SWITCH_AND_NOTIFY -> R.string.subscription_wifi_switch_and_notify
                            }
                        },
                        onChange = { viewModel.setWifiSwitch(url = url, mode = it) },
                        valueAtEnd = true,
                    )
                    BaseHorizontalDivider()
                    SubscriptionValueEditor(
                        title = stringResource(id = R.string.subscription_wifi_delay_title),
                        displayValue = stringResource(R.string.subscription_wifi_delay_value, subscription.wifiDelayMinutes),
                        label = stringResource(id = R.string.subscription_wifi_delay_range),
                        value = subscription.wifiDelayMinutes.toString(),
                        singleLine = true,
                        isValid = { it.toIntOrNull() in 1..20 },
                        onSave = { viewModel.setWifiDelay(url = url, minutes = it.toInt()) },
                    )
                    BaseHorizontalDivider()
                    SubscriptionValueEditor(
                        title = stringResource(id = R.string.subscription_routing_profile),
                        label = stringResource(id = R.string.subscription_routing_profile_hint),
                        supportingText = stringResource(id = R.string.subscription_routing_profile_help),
                        value = subscription.routingProfile,
                        singleLine = false,
                        isValid = { runCatching { SubscriptionRoutingProfile.parse(input = it) }.isSuccess },
                        onSave = { viewModel.setRoutingProfile(url = url, profile = it) },
                    )
                    BaseHorizontalDivider()
                    SettingSwitchItem(
                        title = stringResource(id = R.string.subscription_ping_on_open),
                        subtitle = stringResource(id = R.string.subscription_on_open_hint),
                        checked = subscription.pingOnOpen,
                        onCheckedChange = { viewModel.updateOpeningBehavior(url = url, ping = it) },
                    )
                    BaseHorizontalDivider()
                    SettingsOptionPicker(
                        title = stringResource(id = R.string.subscription_connect_on_open),
                        selected = subscription.autoConnect,
                        options = SubscriptionAutoConnect.entries,
                        label = {
                            when (it) {
                                SubscriptionAutoConnect.DISABLED -> R.string.subscription_auto_refresh_disabled
                                SubscriptionAutoConnect.LAST_USED -> R.string.subscription_connect_last
                                SubscriptionAutoConnect.LOWEST_DELAY -> R.string.subscription_sort_latency
                                SubscriptionAutoConnect.RANDOM -> R.string.subscription_connect_random
                            }
                        },
                        onChange = { viewModel.updateOpeningBehavior(url = url, connect = it) },
                        valueAtEnd = true,
                    )
                    BaseHorizontalDivider()
                    SettingSwitchItem(
                        title = stringResource(id = R.string.subscription_allow_collapse),
                        subtitle = stringResource(id = R.string.subscription_allow_collapse_hint),
                        checked = subscription.allowCollapse,
                        onCheckedChange = { viewModel.updateOpeningBehavior(url = url, collapse = it) },
                    )
                }
                val context = LocalContext.current
                val permission = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) {}
                ItemsGroup(title = stringResource(id = R.string.subscription_extra_settings)) {
                    SettingSwitchItem(
                        title = stringResource(id = R.string.subscription_hide_server_settings),
                        subtitle = stringResource(id = R.string.subscription_hide_server_settings_hint),
                        checked = subscription.hideServerSettings,
                        onCheckedChange = { viewModel.setHideServerSettings(url = url, enabled = it) },
                    )
                    BaseHorizontalDivider()
                    SettingSwitchItem(
                        title = stringResource(id = R.string.subscription_notify_on_refresh),
                        subtitle = stringResource(id = R.string.subscription_notify_on_refresh_hint),
                        checked = subscription.notifyOnRefresh,
                        onCheckedChange = { enabled ->
                            viewModel.setNotifyOnRefresh(url = url, enabled = enabled)
                            if (enabled && Build.VERSION.SDK_INT >= 33 &&
                                !NotificationManagerCompat.from(context).areNotificationsEnabled()
                            ) {
                                permission.launch(input = Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun SubscriptionValueEditor(
    title: String,
    label: String,
    value: String,
    singleLine: Boolean,
    isValid: (String) -> Boolean,
    onSave: (String) -> Unit,
    displayValue: String? = null,
    supportingText: String? = null,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf(value) }
    SubscriptionActionRow(
        title = title,
        value = displayValue,
        onClick = {
            draft = value
            editing = true
        },
    )
    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(text = title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = draft,
                        onValueChange = { draft = it.take(8_192) },
                        label = { Text(text = label) },
                        supportingText = if (supportingText == null) null else {
                            { Text(text = supportingText) }
                        },
                        isError = !isValid(draft),
                        singleLine = singleLine,
                        minLines = if (singleLine) 1 else 2,
                        maxLines = if (singleLine) 1 else 4,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isValid(draft),
                    onClick = {
                        onSave(draft)
                        editing = false
                    },
                ) { Text(text = stringResource(id = R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) {
                    Text(text = stringResource(id = R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SubscriptionActionRow(
    title: String,
    onClick: () -> Unit,
    value: String? = null,
    enabled: Boolean = true,
) {
    ListItemRow(
        modifier = Modifier.clickable(
            enabled = enabled,
            role = androidx.compose.ui.semantics.Role.Button,
            onClick = onClick,
        ),
        trailing = if (value == null) null else {
            {
                Text(
                    text = value,
                    style = VpnTheme.typography.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        ListItemTitle(
            text = title,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
            modifier = Modifier.padding(vertical = 2.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionContent(
    url: String,
    simpleMode: Boolean,
    subscription: Subscription?,
    servers: ImmutableList<SavedServer>,
    onRefresh: () -> Unit,
    onRename: (String) -> Unit,
    onRemoveUnreachable: (List<SavedServer>) -> Unit,
    onSort: (SubscriptionSort) -> Unit,
    onRefreshOnOpen: (Boolean) -> Unit,
    onRequestOptions: (SubscriptionRequestOptions) -> Unit,
    onAutoRefreshHours: (Int) -> Unit,
    onOpenPendingPreview: () -> Unit,
    loading: Boolean,
    loadFailed: Boolean,
    hasPreview: Boolean,
    onOpenPreview: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    extraSettings: @Composable () -> Unit,
) {
    var title by rememberSaveable(url, subscription?.customTitle) { mutableStateOf(subscription?.customTitle.orEmpty()) }
    var pendingDeletion by remember { mutableStateOf<ImmutableList<SavedServer>?>(null) }
    pendingDeletion?.let { candidates ->
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text(text = stringResource(id = R.string.subscription_cleanup_title)) },
            text = { Text(text = stringResource(R.string.subscription_cleanup_confirm, candidates.size)) },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveUnreachable(candidates)
                    pendingDeletion = null
                }) { Text(text = stringResource(id = R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletion = null }) { Text(text = stringResource(id = R.string.cancel)) }
            },
        )
    }
    val configuration = LocalConfiguration.current
    val barInLeftPane = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
        configuration.smallestScreenWidthDp in 1 until 600
    val topBar: @Composable () -> Unit = {
        TopAppBar(
            windowInsets = if (barInLeftPane) {
                WindowInsets(left = 0, top = 0, right = 0, bottom = 0)
            } else {
                TopAppBarDefaults.windowInsets
            },
            title = {
                Text(
                    text = stringResource(id = R.string.subscription_settings),
                    maxLines = if (barInLeftPane) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(id = R.string.import_refresh),
                    )
                }
                IconButton(
                    enabled = title.length <= 200 && title.trim() != subscription?.customTitle.orEmpty(),
                    onClick = { onRename(title) },
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = stringResource(id = R.string.save),
                    )
                }
            },
        )
    }
    Scaffold(
        topBar = { if (!barInLeftPane) topBar() },
    ) { padding ->
        if (useSideBySideLayout()) {
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(modifier = Modifier.weight(1f)) {
                    if (barInLeftPane) topBar()
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        extraSettings()
                        SubscriptionInfo(url = url, subscription = subscription, title = title, onTitleChange = { title = it }, onSort = onSort, onRefreshOnOpen = onRefreshOnOpen, onRequestOptions = onRequestOptions, onAutoRefreshHours = onAutoRefreshHours, onOpenPendingPreview = onOpenPendingPreview, loading = loading, loadFailed = loadFailed, hasPreview = hasPreview, onOpenPreview = onOpenPreview, onRetry = onRetry, cleanupCount = servers.count { SubscriptionCleanup.matches(it) }, onCleanup = { pendingDeletion = servers.filter { SubscriptionCleanup.matches(it) }.toImmutableList() })
                    }
                }
                SubscriptionServers(
                    servers = servers,
                    modifier = Modifier.weight(1f),
                    hideSettings = simpleMode || subscription?.hideServerSettings == true,
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                item { extraSettings() }
                item { SubscriptionInfo(url = url, subscription = subscription, title = title, onTitleChange = { title = it }, onSort = onSort, onRefreshOnOpen = onRefreshOnOpen, onRequestOptions = onRequestOptions, onAutoRefreshHours = onAutoRefreshHours, onOpenPendingPreview = onOpenPendingPreview, loading = loading, loadFailed = loadFailed, hasPreview = hasPreview, onOpenPreview = onOpenPreview, onRetry = onRetry, cleanupCount = servers.count { SubscriptionCleanup.matches(it) }, onCleanup = { pendingDeletion = servers.filter { SubscriptionCleanup.matches(it) }.toImmutableList() }) }
                item { Text(text = stringResource(id = R.string.servers_subscription), modifier = Modifier.padding(16.dp)) }
                itemsIndexed(items = servers, key = { _, server -> server.id }) { index, server ->
                    SubscriptionServerRow(
                        server = server,
                        index = index,
                        count = servers.size,
                        hideSettings = simpleMode || subscription?.hideServerSettings == true,
                    )
                }
            }
        }
    }
}

@Composable
private fun SubscriptionInfo(
    url: String,
    subscription: Subscription?,
    title: String,
    onTitleChange: (String) -> Unit,
    onSort: (SubscriptionSort) -> Unit,
    onRefreshOnOpen: (Boolean) -> Unit,
    onRequestOptions: (SubscriptionRequestOptions) -> Unit,
    onAutoRefreshHours: (Int) -> Unit,
    onOpenPendingPreview: () -> Unit,
    loading: Boolean,
    loadFailed: Boolean,
    hasPreview: Boolean,
    onOpenPreview: () -> Unit,
    onRetry: () -> Unit,
    cleanupCount: Int,
    onCleanup: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(id = R.string.subscription_link)
    val copied = stringResource(id = R.string.subscription_link_copied)
    ItemsGroup(title = stringResource(id = R.string.subscription_settings)) {
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 200) onTitleChange(it) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            label = { Text(text = stringResource(id = R.string.subscription_custom_title)) },
            placeholder = { Text(text = subscription?.titleNotNull?.takeIf { it.isNotBlank() }
                ?: SubscriptionTitle.fromUrl(url = url).orEmpty()) },
            supportingText = { Text(text = stringResource(id = R.string.subscription_custom_title_hint)) },
            singleLine = true,
        )
        BaseHorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth().clickable(
                onClickLabel = stringResource(id = R.string.subscription_copy_link),
            ) {
                scope.launch {
                    clipboard.setClipEntry(clipEntry = ClipEntry(ClipData.newPlainText(label, url)))
                    if (Build.VERSION.SDK_INT <= 32) Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                }
            }.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = url,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        BaseHorizontalDivider()
        SettingsOptionPicker(
            title = stringResource(id = R.string.subscription_sort),
            selected = subscription?.sort ?: SubscriptionSort.LATENCY,
            options = SubscriptionSort.entries,
            label = {
                when (it) {
                    SubscriptionSort.LATENCY -> R.string.subscription_sort_latency
                    SubscriptionSort.NAME -> R.string.subscription_sort_name
                }
            },
            onChange = onSort,
            valueAtEnd = true,
        )
        BaseHorizontalDivider()
        SettingSwitchItem(
            title = stringResource(id = R.string.subscription_refresh_on_open),
            subtitle = stringResource(id = R.string.subscription_refresh_on_open_hint),
            checked = subscription?.refreshOnOpen == true,
            onCheckedChange = onRefreshOnOpen,
        )
        subscription?.let { current ->
            BaseHorizontalDivider()
            AutoRefreshEditor(
                hours = current.autoRefreshHours,
                onSave = onAutoRefreshHours,
            )
            if (current.hasPendingPreview) {
                BaseHorizontalDivider()
                SubscriptionActionRow(
                    title = stringResource(id = R.string.subscription_refresh_ready),
                    onClick = onOpenPendingPreview,
                )
            }
            BaseHorizontalDivider()
            SettingSwitchItem(
                title = stringResource(id = R.string.subscription_send_hwid),
                subtitle = stringResource(id = R.string.subscription_send_hwid_hint),
                checked = current.requestOptions.sendDeviceInfo,
                onCheckedChange = { enabled ->
                    onRequestOptions(current.requestOptions.copy(sendDeviceInfo = enabled))
                },
            )
            BaseHorizontalDivider()
            SettingSwitchItem(
                title = stringResource(id = R.string.subscription_send_hwid_cookie),
                subtitle = stringResource(id = R.string.subscription_send_hwid_cookie_hint),
                checked = current.requestOptions.sendHwidCookie,
                onCheckedChange = { enabled ->
                    onRequestOptions(current.requestOptions.copy(sendHwidCookie = enabled))
                },
            )
            BaseHorizontalDivider()
            RequestOptionsEditor(
                options = current.requestOptions,
                onSave = onRequestOptions,
            )
        }
        BaseHorizontalDivider()
        SubscriptionActionRow(
            title = stringResource(R.string.subscription_cleanup_button, cleanupCount),
            onClick = onCleanup,
            enabled = cleanupCount > 0,
        )
        if (loading) {
            BaseHorizontalDivider()
            Text(text = stringResource(id = R.string.subscription_refresh_loading), modifier = Modifier.padding(16.dp))
        } else if (loadFailed) {
            BaseHorizontalDivider()
            SubscriptionActionRow(
                title = stringResource(id = R.string.subscription_refresh_retry),
                onClick = onRetry,
            )
        } else if (hasPreview) {
            BaseHorizontalDivider()
            SubscriptionActionRow(
                title = stringResource(id = R.string.subscription_refresh_ready),
                onClick = onOpenPreview,
            )
        }
        subscription?.traffic?.let { traffic ->
            BaseHorizontalDivider()
            Text(
                text = stringResource(
                    R.string.subscription_traffic_usage,
                    Formatter.formatFileSize(context, traffic.usedBytes),
                    traffic.totalBytes?.let { Formatter.formatFileSize(context, it) }
                        ?: stringResource(id = R.string.subscription_traffic_unlimited),
                ),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (traffic.progress != null) {
                LinearProgressIndicator(
                    progress = { traffic.progress ?: 0f },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun AutoRefreshEditor(
    hours: Int,
    onSave: (Int) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var interval by rememberSaveable(hours) { mutableStateOf(if (hours > 0) hours.toString() else "1") }
    SettingSwitchItem(
        title = stringResource(id = R.string.subscription_auto_refresh),
        subtitle = if (hours > 0) {
            stringResource(id = R.string.subscription_auto_refresh_interval_value, hours)
        } else {
            stringResource(id = R.string.subscription_auto_refresh_disabled)
        },
        checked = hours > 0,
        onCheckedChange = { enabled ->
            if (enabled) editing = true else onSave(0)
        },
    )
    if (hours > 0) {
        BaseHorizontalDivider()
        SubscriptionActionRow(
            title = stringResource(id = R.string.subscription_auto_refresh_change),
            value = stringResource(R.string.subscription_auto_refresh_interval_value, hours),
            onClick = { editing = true },
        )
    }
    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(text = stringResource(id = R.string.subscription_auto_refresh_change)) },
            text = {
                OutlinedTextField(
                    value = interval,
                    onValueChange = { interval = it.filter(Char::isDigit).take(3) },
                    label = { Text(text = stringResource(id = R.string.subscription_auto_refresh_interval)) },
                    isError = interval.toIntOrNull() !in 1..730,
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = interval.toIntOrNull() in 1..730,
                    onClick = {
                        onSave(requireNotNull(interval.toIntOrNull()))
                        editing = false
                    },
                ) { Text(text = stringResource(id = R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text(text = stringResource(id = R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun RequestOptionsEditor(
    options: SubscriptionRequestOptions,
    onSave: (SubscriptionRequestOptions) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var timeout by rememberSaveable(options.timeoutSeconds) { mutableStateOf(options.timeoutSeconds.toString()) }
    var userAgent by rememberSaveable(options.userAgent) { mutableStateOf(options.userAgent.orEmpty()) }
    SubscriptionActionRow(
        title = stringResource(id = R.string.subscription_request_settings),
        onClick = { editing = true },
    )
    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(text = stringResource(id = R.string.subscription_request_settings)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = timeout,
                        onValueChange = { timeout = it.filter(Char::isDigit).take(2) },
                        label = { Text(text = stringResource(id = R.string.subscription_request_timeout)) },
                        isError = timeout.toIntOrNull() !in 5..15,
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = userAgent,
                        onValueChange = { userAgent = it.take(512) },
                        label = { Text(text = stringResource(id = R.string.subscription_user_agent)) },
                        isError = userAgent.any { it.code !in 32..126 },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = timeout.toIntOrNull() in 5..15 && userAgent.all { it.code in 32..126 },
                    onClick = {
                        onSave(
                            options.copy(
                                timeoutSeconds = requireNotNull(timeout.toIntOrNull()),
                                userAgent = userAgent.takeIf { it.isNotBlank() },
                            ),
                        )
                        editing = false
                    },
                ) { Text(text = stringResource(id = R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text(text = stringResource(id = R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun SubscriptionServers(
    servers: ImmutableList<SavedServer>,
    modifier: Modifier,
    hideSettings: Boolean,
) {
    LazyColumn(modifier = modifier) {
        item { Text(text = stringResource(id = R.string.servers_subscription), modifier = Modifier.padding(16.dp)) }
        itemsIndexed(items = servers, key = { _, server -> server.id }) { index, server ->
            SubscriptionServerRow(
                server = server,
                index = index,
                count = servers.size,
                hideSettings = hideSettings,
            )
        }
    }
}

@Composable
private fun SubscriptionServerRow(
    server: SavedServer,
    index: Int,
    count: Int,
    hideSettings: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).listPanel(
            color = MaterialTheme.colorScheme.listPanelColor,
            shape = RoundedCornerShape(
                topStart = if (index == 0) 16.dp else 0.dp,
                topEnd = if (index == 0) 16.dp else 0.dp,
                bottomStart = if (index == count - 1) 16.dp else 0.dp,
                bottomEnd = if (index == count - 1) 16.dp else 0.dp,
            ),
        ),
    ) {
        ServerItem(server = server, hideSettings = hideSettings)
        if (index < count - 1) BaseHorizontalDivider()
    }
}
