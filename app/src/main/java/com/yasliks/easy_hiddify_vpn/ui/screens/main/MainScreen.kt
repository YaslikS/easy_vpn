package com.yasliks.easy_hiddify_vpn.ui.screens.main

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.ui.showVpnStartFeedback
import com.yasliks.easy_hiddify_vpn.ui.screens.main.components.rememberCopyServerConfig
import com.yasliks.easy_hiddify_vpn.ui.screens.main.model.MainAction

@Composable
internal fun MainRoute(
    runOpeningBehavior: Boolean = true,
    serverViewModel: ServerViewModel,
    onImportClick: () -> Unit,
    onRefreshSubscription: (String) -> Unit,
    onDeleteSubscription: (String) -> Unit,
    onOpenSubscription: (String) -> Unit,
    onOpenManualSettings: () -> Unit,
    onChooseServer: () -> Unit,
    onReviewUpdates: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val copyServerConfig = rememberCopyServerConfig(viewModel = serverViewModel)
    val disconnectText = stringResource(id = R.string.push_button_text)

    var pendingServerId by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingManual by rememberSaveable { mutableStateOf(false) }
    val state by serverViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(serverViewModel) {
        if (runOpeningBehavior) serverViewModel.applySubscriptionOpeningBehavior()
    }

    LaunchedEffect(serverViewModel, context, lifecycle) {
        lifecycle.repeatOnLifecycle(state = Lifecycle.State.STARTED) {
            serverViewModel.startResults.collect { context.showVpnStartFeedback(result = it) }
        }
    }

    val startHiddify: () -> Unit = remember(serverViewModel, disconnectText) {
        {
            pendingServerId?.let { id ->
                pendingServerId = null
                serverViewModel.startAfterPermission(
                    serverId = id,
                    disconnectText = disconnectText,
                    manual = pendingManual,
                )
            }
        }
    }

    val vpnPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) startHiddify()
            else pendingServerId = null
        }

    val checkVpnPermissionAndStart: () -> Unit = remember(context, vpnPermissionLauncher, startHiddify, serverViewModel) {
        {
            val intent = if (serverViewModel.requiresVpnPermission()) VpnService.prepare(context) else null
            if (intent != null) vpnPermissionLauncher.launch(input = intent) else startHiddify()
        }
    }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            checkVpnPermissionAndStart()
        }

    val requestPermissions: (MainAction.RequestConnection) -> Unit = remember(
        context,
        notificationPermissionLauncher,
        checkVpnPermissionAndStart,
    ) {
        { action ->
            pendingServerId = action.serverId
            pendingManual = action.manual
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(input = Manifest.permission.POST_NOTIFICATIONS)
            } else checkVpnPermissionAndStart()
        }
    }

    val emptyServersText = stringResource(id = R.string.list_servers_empty)
    val noResponsiveServersText = stringResource(id = R.string.auto_select_no_response)
    LaunchedEffect(serverViewModel, lifecycle, requestPermissions, noResponsiveServersText) {
        lifecycle.repeatOnLifecycle(state = Lifecycle.State.STARTED) {
            serverViewModel.autoConnectActions.collect { action ->
                when (action) {
                    is MainAction.RequestConnection -> {
                        if (pendingServerId == null) requestPermissions(action)
                    }
                    MainAction.ShowNoResponsiveServers ->
                        Toast.makeText(context, noResponsiveServersText, Toast.LENGTH_SHORT).show()
                    else -> Unit
                }
            }
        }
    }
    MainContent(
        state = state,
        onOpenManualSettings = onOpenManualSettings,
        onChooseServer = onChooseServer,
        onReviewUpdates = {
            onReviewUpdates(state.subscriptions.filter { it.hasPendingPreview }.map { it.url })
        },
        onEvent = { event ->
            when (val action = serverViewModel.onEvent(event = event)) {
                is MainAction.RequestConnection -> requestPermissions(action)
                is MainAction.Copy -> copyServerConfig(action.server)
                is MainAction.RefreshSubscription -> onRefreshSubscription(action.url)
                is MainAction.OpenSubscription -> onOpenSubscription(action.url)
                is MainAction.DeleteSubscription -> onDeleteSubscription(action.url)
                MainAction.OpenImport -> onImportClick()
                MainAction.ShowNoResponsiveServers -> Unit
                MainAction.ShowEmptyServers -> Toast.makeText(
                    context,
                    emptyServersText,
                    Toast.LENGTH_SHORT,
                ).show()
                null -> Unit
            }
        },
    )
}
