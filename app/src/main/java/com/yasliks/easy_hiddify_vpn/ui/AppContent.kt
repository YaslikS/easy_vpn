package com.yasliks.easy_hiddify_vpn.ui

import com.yasliks.easy_hiddify_vpn.ui.navigation.isMainDetail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.extensions.SystemBarsManager
import com.yasliks.easy_hiddify_vpn.ui.components.base.AppScaffold
import com.yasliks.easy_hiddify_vpn.ui.navigation.AppNavHost
import com.yasliks.easy_hiddify_vpn.ui.navigation.AppRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.ImportRoute
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.ImportViewModel
import com.yasliks.easy_hiddify_vpn.uikit.components.InfoDialog
import com.yasliks.easy_hiddify_vpn.uikit.theme.EasyHiddifyVpnTheme
import com.yasliks.easy_hiddify_vpn.vm.AppViewModel
import com.yasliks.business.vpn.VpnLogSource

@Composable
internal fun AppContent(
    runOpeningBehavior: Boolean = true,
    logSource: VpnLogSource,
    appViewModel: AppViewModel,
    importViewModel: ImportViewModel,
) {
    val state by appViewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val activeTab = when {
        destination?.hierarchy?.any { it.hasRoute<AppRoute.SettingsGraph>() } == true -> AppRoute.SettingsGraph
        destination?.hasRoute<AppRoute.Apps>() == true -> AppRoute.Apps
        else -> AppRoute.Main
    }

    EasyHiddifyVpnTheme(isConnected = state.isConnected) {
        SystemBarsManager(
            isMainScreen = activeTab == AppRoute.Main &&
                destination?.hasRoute<AppRoute.SimpleServerGroups>() != true,
            isConnected = state.isConnected,
        )
        ImportRoute(
            viewModel = importViewModel,
            simpleMode = state.simpleMode,
        )
        if (state.showPermissionDialog) {
            InfoDialog(
                title = stringResource(id = R.string.permission_dialog_title),
                message = stringResource(id = R.string.permission_dialog_desc),
                onDismiss = { appViewModel.setShowPermissionDialog(show = false) },
            )
        }
        if (state.showEmptyServerDialog) {
            InfoDialog(
                title = stringResource(id = R.string.empty_server_dialog_title),
                message = stringResource(id = R.string.empty_server_dialog_desc),
                onDismiss = { appViewModel.setShowEmptyServerDialog(show = false) },
            )
        }

        AppScaffold(
            activeTab = activeTab,
            isConnected = state.isConnected,
            onNavigate = { tab ->
                if (tab == AppRoute.Main && destination?.isMainDetail() == true) {
                    navController.popBackStack<AppRoute.Main>(inclusive = false)
                } else if (tab != activeTab) {
                    navController.navigate(route = tab) {
                        popUpTo(id = navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                } else if (activeTab == AppRoute.SettingsGraph && destination?.hasRoute<AppRoute.Settings>() == false) {
                    navController.popBackStack<AppRoute.Settings>(inclusive = false)
                }
            },
        ) {
            AppNavHost(
                runOpeningBehavior = runOpeningBehavior,
                navController = navController,
                importViewModel = importViewModel,
                simpleMode = state.simpleMode,
                logs = logSource.entries,
            )
        }
    }
}
