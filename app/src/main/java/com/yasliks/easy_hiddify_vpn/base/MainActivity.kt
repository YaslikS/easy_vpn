package com.yasliks.easy_hiddify_vpn.base

import android.content.Intent
import android.net.VpnService
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewModelScope
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.business.subscriptions.domain.ImportDeepLinkParser
import com.yasliks.easy_hiddify_vpn.prefs.AppPrefs
import com.yasliks.easy_hiddify_vpn.ui.AppContent
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.ImportViewModel
import com.yasliks.business.vpn.VpnConnection
import com.yasliks.business.vpn.QuickConnect
import com.yasliks.business.vpn.QuickConnectResult
import com.yasliks.business.vpn.VpnCommand
import com.yasliks.easy_hiddify_vpn.ui.showVpnStartFeedback
import com.yasliks.easy_hiddify_vpn.utils.hasVpnStartPermissions
import com.yasliks.easy_hiddify_vpn.vm.AppViewModel
import com.yasliks.business.vpn.VpnLogSource
import com.yasliks.easy_hiddify_vpn.data.vpn.isOpenedFromVpnNotification
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var logSource: VpnLogSource

    @Inject
    lateinit var vpn: VpnConnection

    @Inject
    lateinit var quickConnect: QuickConnect

    private val deepLinkPermission = registerForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK) runVpnCommand(command = VpnCommand.CONNECT)
    }

    private val appViewModel: AppViewModel by viewModels()
    private val importViewModel: ImportViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == AppPrefs.RECEIVER_QUICK_CONNECT) {
            if (savedInstanceState == null) launchQuickConnect()
            finish()
            return
        }
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            handleIntent(intent = intent)
            if (intent?.action != Intent.ACTION_VIEW &&
                intent?.isOpenedFromVpnNotification() != true &&
                hasVpnStartPermissions(requiresVpnPermission = vpn.requiresVpnPermission())
            ) {
                val disconnectText = getString(R.string.push_button_text)
                appViewModel.viewModelScope.launch {
                    val result = vpn.startAutomatically(disconnectText = disconnectText)
                    applicationContext.showVpnStartFeedback(result = result)
                }
            }
        }

        setContent {
            AppContent(
                logSource = logSource,
                appViewModel = appViewModel,
                importViewModel = importViewModel,
                runOpeningBehavior = intent?.action != Intent.ACTION_VIEW,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == AppPrefs.RECEIVER_QUICK_CONNECT) {
            launchQuickConnect()
        } else {
            handleIntent(intent = intent)
        }
    }

    private fun launchQuickConnect() {
        startActivity(
            Intent(this, QuickConnectActivity::class.java).apply {
                action = AppPrefs.RECEIVER_QUICK_CONNECT
            },
        )
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_VIEW) {
            VpnCommand.fromDeepLink(link = intent.dataString)?.let { runVpnCommand(command = it) }
            ImportDeepLinkParser.parseRequests(link = intent.dataString)?.let(importViewModel::openDeepLink)
            return
        }
        if (intent.getBooleanExtra(AppPrefs.SHOW_PERMISSION_DIALOG, false)) {
            appViewModel.setShowPermissionDialog(show = true)
            intent.removeExtra(AppPrefs.SHOW_PERMISSION_DIALOG)
        }
        if (intent.getBooleanExtra(AppPrefs.EMPTY_SERVER_DIALOG, false)) {
            appViewModel.setShowEmptyServerDialog(show = true)
            intent.removeExtra(AppPrefs.EMPTY_SERVER_DIALOG)
        }
    }

    private fun runVpnCommand(command: VpnCommand) {
        appViewModel.viewModelScope.launch {
            when (val result = quickConnect(
                disconnectText = getString(R.string.push_button_text),
                hasPermissions = { !quickConnect.requiresVpnPermission() || VpnService.prepare(this@MainActivity) == null },
                command = command,
            )) {
                QuickConnectResult.PermissionRequired -> VpnService.prepare(this@MainActivity)?.let {
                    deepLinkPermission.launch(input = it)
                }
                is QuickConnectResult.StartAttempt -> applicationContext.showVpnStartFeedback(result = result.result)
                QuickConnectResult.Ignored, QuickConnectResult.StopRequested -> Unit
            }
        }
    }

}
