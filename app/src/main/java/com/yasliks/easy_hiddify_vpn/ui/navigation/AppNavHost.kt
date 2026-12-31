package com.yasliks.easy_hiddify_vpn.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import androidx.navigation.toRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.subscription.SubscriptionRoute
import com.yasliks.business.subscriptions.domain.ImportKind
import com.yasliks.business.subscriptions.domain.ImportRequest
import com.yasliks.easy_hiddify_vpn.ui.screens.apps.AppsRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.logs.LogRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.main.MainRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.main.SimpleServerPicker
import com.yasliks.easy_hiddify_vpn.ui.screens.manualservers.ManualServersRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.about.AboutRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.routing.RoutingRulesRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.InboundRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.TlsRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.DnsRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.SettingsRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.DeepLinksScreen
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.PingRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.BackgroundActivityScreen
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.ApplicationSettingsRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.settings.SingBoxTuningRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.ImportViewModel
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model.ImportEvent
import com.yasliks.business.vpn.VpnLogEntry
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

private const val TAB_TRANSITION_MS = 160
private const val DETAIL_TRANSITION_MS = 240

@Composable
internal fun AppNavHost(
    runOpeningBehavior: Boolean = true,
    navController: NavHostController,
    importViewModel: ImportViewModel,
    logs: Flow<ImmutableList<VpnLogEntry>>,
) {
    NavHost(
        navController = navController,
        startDestination = AppRoute.Main,
        modifier = Modifier.clipToBounds(),
        enterTransition = {
            when {
                opensSettingsDetail() -> slideInHorizontally(
                    animationSpec = tween(durationMillis = DETAIL_TRANSITION_MS),
                    initialOffsetX = { it },
                )
                closesSettingsDetail() -> EnterTransition.None
                else -> fadeIn(animationSpec = tween(durationMillis = TAB_TRANSITION_MS)) +
                    scaleIn(
                        animationSpec = tween(durationMillis = TAB_TRANSITION_MS),
                        initialScale = 1.04f,
                    )
            }
        },
        exitTransition = {
            when {
                opensSettingsDetail() -> ExitTransition.None
                closesSettingsDetail() -> slideOutHorizontally(
                    animationSpec = tween(durationMillis = DETAIL_TRANSITION_MS),
                    targetOffsetX = { it },
                )
                else -> fadeOut(animationSpec = tween(durationMillis = TAB_TRANSITION_MS)) +
                    scaleOut(
                        animationSpec = tween(durationMillis = TAB_TRANSITION_MS),
                        targetScale = 0.96f,
                    )
            }
        },
    ) {
        composable<AppRoute.Main> {
            MainRoute(
                runOpeningBehavior = runOpeningBehavior,
                serverViewModel = hiltViewModel(),
                onImportClick = {
                    importViewModel.onEvent(
                        event = ImportEvent.Open(
                            request = ImportRequest(
                                input = "",
                                kind = ImportKind.AUTO,
                            ),
                        ),
                    )
                },
                onRefreshSubscription = { url ->
                    importViewModel.onEvent(event = ImportEvent.Refresh(url = url))
                },
                onDeleteSubscription = { url ->
                    importViewModel.onEvent(event = ImportEvent.DeleteFromMain(url = url))
                },
                onOpenSubscription = { url ->
                    navController.navigate(route = AppRoute.SubscriptionSettings(url = url))
                },
                onOpenManualSettings = {
                    navController.navigate(route = AppRoute.ManualServerSettings)
                },
                onChooseServer = {
                    navController.navigate(route = AppRoute.SimpleServerGroups) { launchSingleTop = true }
                },
            )
        }
        composable<AppRoute.SimpleServerGroups> { entry ->
            val mainEntry = remember(entry) { navController.getBackStackEntry<AppRoute.Main>() }
            SimpleServerPicker(
                viewModel = hiltViewModel(viewModelStoreOwner = mainEntry),
                groupUrl = null,
                onRefresh = { url -> importViewModel.onEvent(event = ImportEvent.Refresh(url = url)) },
                onOpenGroup = { url ->
                    navController.navigate(route = AppRoute.SimpleServers(subscriptionUrl = url)) {
                        launchSingleTop = true
                    }
                },
                onBack = { navController.popBackStack() },
                onFinish = { navController.popBackStack<AppRoute.Main>(inclusive = false) },
            )
        }
        composable<AppRoute.SimpleServers> { entry ->
            val mainEntry = remember(entry) { navController.getBackStackEntry<AppRoute.Main>() }
            SimpleServerPicker(
                viewModel = hiltViewModel(viewModelStoreOwner = mainEntry),
                groupUrl = entry.toRoute<AppRoute.SimpleServers>().subscriptionUrl.orEmpty(),
                onOpenGroup = null,
                onRefresh = { url -> importViewModel.onEvent(event = ImportEvent.Refresh(url = url)) },
                onBack = { navController.popBackStack() },
                onFinish = { navController.popBackStack<AppRoute.Main>(inclusive = false) },
            )
        }
        composable<AppRoute.Apps> {
            AppsRoute(viewModel = hiltViewModel())
        }
        composable<AppRoute.SubscriptionSettings> { entry ->
            SubscriptionRoute(
                url = entry.toRoute<AppRoute.SubscriptionSettings>().url,
                viewModel = hiltViewModel(),
                onRefresh = { url -> importViewModel.onEvent(event = ImportEvent.Refresh(url = url)) },
                onPreview = { url, preview ->
                    importViewModel.openPreview(url = url, preview = preview)
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.ManualServerSettings> { entry ->
            val mainEntry = remember(entry) { navController.getBackStackEntry<AppRoute.Main>() }
            ManualServersRoute(
                viewModel = hiltViewModel(viewModelStoreOwner = mainEntry),
                onBack = { navController.popBackStack() },
            )
        }
        navigation<AppRoute.SettingsGraph>(startDestination = AppRoute.Settings) {
            composable<AppRoute.Settings> {
                SettingsRoute(
                    viewModel = hiltViewModel(),
                    onOpen = { route ->
                        navController.navigate(route = route) { launchSingleTop = true }
                    },
                    logs = logs,
                )
            }
            composable<AppRoute.ApplicationSettings> {
                ApplicationSettingsRoute(
                    viewModel = hiltViewModel(),
                    onOpenLogs = {
                        navController.navigate(route = AppRoute.Logs) { launchSingleTop = true }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AppRoute.SingBoxTuning> {
                SingBoxTuningRoute(
                    viewModel = hiltViewModel(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AppRoute.About> {
                AboutRoute(
                    viewModel = hiltViewModel(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AppRoute.DeepLinks> {
                DeepLinksScreen(onBack = { navController.popBackStack() })
            }
            composable<AppRoute.Ping> {
                PingRoute(
                    viewModel = hiltViewModel(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AppRoute.BackgroundActivity> {
                BackgroundActivityScreen(onBack = { navController.popBackStack() })
            }
            composable<AppRoute.Tls> {
                TlsRoute(
                    viewModel = hiltViewModel(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AppRoute.Inbound> {
                InboundRoute(
                    viewModel = hiltViewModel(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AppRoute.RoutingRules> {
                RoutingRulesRoute(
                    viewModel = hiltViewModel(),
                    settingsViewModel = hiltViewModel(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AppRoute.Dns> {
                DnsRoute(
                    viewModel = hiltViewModel(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AppRoute.Logs> {
                LogRoute(
                    logs = logs,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.opensSettingsDetail(): Boolean =
    (initialState.destination.hasRoute<AppRoute.Settings>() && targetState.destination.isSettingsDetail()) ||
        (initialState.destination.hasRoute<AppRoute.Main>() &&
            targetState.destination.isMainDetail())

private fun AnimatedContentTransitionScope<NavBackStackEntry>.closesSettingsDetail(): Boolean =
    (initialState.destination.isSettingsDetail() && targetState.destination.hasRoute<AppRoute.Settings>()) ||
        (initialState.destination.isMainDetail() &&
            targetState.destination.hasRoute<AppRoute.Main>())

internal fun NavDestination.isMainDetail(): Boolean =
    hasRoute<AppRoute.SubscriptionSettings>() || hasRoute<AppRoute.ManualServerSettings>() ||
        hasRoute<AppRoute.SimpleServerGroups>() || hasRoute<AppRoute.SimpleServers>()

private fun NavDestination.isSettingsDetail(): Boolean =
    hasRoute<AppRoute.Dns>() || hasRoute<AppRoute.Logs>() || hasRoute<AppRoute.RoutingRules>() ||
        hasRoute<AppRoute.Inbound>() || hasRoute<AppRoute.Tls>() || hasRoute<AppRoute.About>() ||
        hasRoute<AppRoute.ApplicationSettings>() || hasRoute<AppRoute.SingBoxTuning>() ||
        hasRoute<AppRoute.DeepLinks>() || hasRoute<AppRoute.Ping>() || hasRoute<AppRoute.BackgroundActivity>()
