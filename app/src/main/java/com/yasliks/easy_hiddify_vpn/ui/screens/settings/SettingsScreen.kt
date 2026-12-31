package com.yasliks.easy_hiddify_vpn.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.ui.Modifier
import com.yasliks.easy_hiddify_vpn.uikit.components.useSideBySideLayout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.business.settings.VpnSwitch
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.model.SettingsEvent
import com.yasliks.easy_hiddify_vpn.ui.navigation.AppRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.about.AboutRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.routing.RoutingRulesRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.components.LocalSettingsDetailPane
import com.yasliks.business.vpn.VpnLogEntry
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow
import com.yasliks.easy_hiddify_vpn.uikit.components.BaseHorizontalDivider
import com.yasliks.easy_hiddify_vpn.uikit.components.ItemsGroup
import com.yasliks.easy_hiddify_vpn.uikit.components.ScreenWrapper
import com.yasliks.easy_hiddify_vpn.uikit.components.SettingsLink
import com.yasliks.easy_hiddify_vpn.uikit.components.TopBar

@Composable
internal fun SettingsRoute(
    viewModel: SettingsViewModel,
    onOpen: (AppRoute) -> Unit,
    logs: Flow<ImmutableList<VpnLogEntry>>,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isWideLayout = useSideBySideLayout()
    var selected by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled = isWideLayout && selected.isNotEmpty()) {
        selected = if (selected == "logs") "app" else ""
    }
    ScreenWrapper(
        title = stringResource(id = R.string.settings),
        showTopBar = !isWideLayout,
    ) { padding ->
        if (isWideLayout) {
            Row(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Column(modifier = Modifier.weight(.5f).fillMaxHeight()) {
                    TopBar(title = stringResource(id = R.string.settings))
                    SettingsContent(
                        singBox = state.settings.vpnCore.isSingBox,
                        simpleMode = state.settings.simpleSettingsMode,
                        onModeChange = {
                            selected = ""
                            viewModel.onEvent(SettingsEvent.Toggle(setting = VpnSwitch.SIMPLE_SETTINGS_MODE, enabled = it))
                        },
                        onOpen = { route -> selected = route.settingsKey() },
                        selected = selected,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(modifier = Modifier.weight(.5f).fillMaxHeight()) {
                    CompositionLocalProvider(LocalSettingsDetailPane provides true) {
                        when (selected) {
                            "app" -> ApplicationSettingsRoute(
                                viewModel = hiltViewModel(),
                                onOpenLogs = { selected = "logs" },
                                onBack = { selected = "" },
                            )
                            "dns" -> DnsRoute(viewModel = hiltViewModel(), onBack = { selected = "" })
                            "routing" -> RoutingRulesRoute(
                                viewModel = hiltViewModel(),
                                settingsViewModel = hiltViewModel(),
                                onBack = { selected = "" },
                            )
                            "inbound" -> InboundRoute(viewModel = hiltViewModel(), onBack = { selected = "" })
                            "tls" -> TlsRoute(viewModel = hiltViewModel(), onBack = { selected = "" })
                            "singbox" -> if (state.settings.vpnCore.isSingBox) {
                                SingBoxTuningRoute(viewModel = hiltViewModel(), onBack = { selected = "" })
                            }
                            "about" -> AboutRoute(viewModel = hiltViewModel(), onBack = { selected = "" })
                            "deep-links" -> DeepLinksScreen(onBack = { selected = "" })
                            "ping" -> PingRoute(
                                viewModel = hiltViewModel(),
                                onBack = { selected = "" },
                            )
                            "background" -> BackgroundActivityScreen(onBack = { selected = "" })
                            "logs" -> com.yasliks.easy_hiddify_vpn.ui.screens.logs.LogRoute(
                                logs = logs,
                                onBack = { selected = "app" },
                            )
                        }
                    }
                }
            }
        } else {
            SettingsContent(
                singBox = state.settings.vpnCore.isSingBox,
                simpleMode = state.settings.simpleSettingsMode,
                onModeChange = {
                    viewModel.onEvent(SettingsEvent.Toggle(setting = VpnSwitch.SIMPLE_SETTINGS_MODE, enabled = it))
                },
                onOpen = onOpen,
                selected = "",
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun SettingsContent(
    singBox: Boolean,
    simpleMode: Boolean,
    onModeChange: (Boolean) -> Unit,
    onOpen: (AppRoute) -> Unit,
    selected: String,
    modifier: Modifier,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
        ItemsGroup {
            SettingsLink(
                label = stringResource(id = R.string.settings_group_app),
                onClick = { onOpen(AppRoute.ApplicationSettings) },
                leadingIcon = Icons.Default.Settings,
                selected = selected == "app" || selected == "logs",
            )
            AnimatedVisibility(
                visible = !simpleMode,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column {
                    AdvancedSettingsLinks(
                        singBox = singBox,
                        onOpen = { if (!simpleMode) onOpen(it) },
                        selected = selected,
                    )
                }
            }
            BaseHorizontalDivider()
            SettingsLink(
                label = stringResource(id = R.string.ping_settings),
                onClick = { onOpen(AppRoute.Ping) },
                leadingIcon = Icons.Default.Speed,
                selected = selected == "ping",
            )
            BaseHorizontalDivider()
            SettingsLink(
                label = stringResource(id = R.string.settings_background_activity),
                onClick = { onOpen(AppRoute.BackgroundActivity) },
                leadingIcon = Icons.Default.BatteryChargingFull,
                selected = selected == "background",
            )
            BaseHorizontalDivider()
            SettingsLink(
                label = stringResource(id = R.string.about_app),
                onClick = { onOpen(AppRoute.About) },
                leadingIcon = Icons.Default.Info,
                selected = selected == "about",
            )
        }
        TextButton(
            onClick = { onModeChange(!simpleMode) },
            modifier = Modifier.padding(horizontal = 16.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(
                    id = if (simpleMode) R.string.settings_switch_to_advanced else R.string.settings_switch_to_simple,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AdvancedSettingsLinks(
    singBox: Boolean,
    onOpen: (AppRoute) -> Unit,
    selected: String,
) {
    BaseHorizontalDivider()
    SettingsLink(
        label = stringResource(id = R.string.dns_settings),
        onClick = { onOpen(AppRoute.Dns) },
        leadingIcon = Icons.Default.Dns,
        selected = selected == "dns",
    )
    BaseHorizontalDivider()
    SettingsLink(
        label = stringResource(id = R.string.settings_routing),
        onClick = { onOpen(AppRoute.RoutingRules) },
        leadingIcon = Icons.Default.Route,
        selected = selected == "routing",
    )
    BaseHorizontalDivider()
    SettingsLink(
        label = stringResource(id = R.string.settings_inbound),
        onClick = { onOpen(AppRoute.Inbound) },
        leadingIcon = Icons.AutoMirrored.Filled.Input,
        selected = selected == "inbound",
    )
    BaseHorizontalDivider()
    SettingsLink(
        label = stringResource(id = R.string.settings_tls),
        onClick = { onOpen(AppRoute.Tls) },
        leadingIcon = Icons.Default.Security,
        selected = selected == "tls",
    )
    if (singBox) {
        BaseHorizontalDivider()
        SettingsLink(
            label = stringResource(id = R.string.singbox_tuning),
            onClick = { onOpen(AppRoute.SingBoxTuning) },
            leadingIcon = Icons.Default.Tune,
            selected = selected == "singbox",
        )
    }
    BaseHorizontalDivider()
    SettingsLink(
        label = stringResource(id = R.string.settings_deep_links),
        onClick = { onOpen(AppRoute.DeepLinks) },
        leadingIcon = Icons.Default.Link,
        selected = selected == "deep-links",
    )
}

private fun AppRoute.settingsKey(): String = when (this) {
    AppRoute.ApplicationSettings -> "app"
    AppRoute.Dns -> "dns"
    AppRoute.RoutingRules -> "routing"
    AppRoute.Inbound -> "inbound"
    AppRoute.Tls -> "tls"
    AppRoute.SingBoxTuning -> "singbox"
    AppRoute.About -> "about"
    AppRoute.DeepLinks -> "deep-links"
    AppRoute.Ping -> "ping"
    AppRoute.BackgroundActivity -> "background"
    else -> ""
}
