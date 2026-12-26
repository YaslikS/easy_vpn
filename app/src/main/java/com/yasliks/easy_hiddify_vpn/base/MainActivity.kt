package com.yasliks.easy_hiddify_vpn.base

import android.content.Intent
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
import com.yasliks.easy_hiddify_vpn.ui.screens.subscriptionimport.model.ImportEvent
import com.yasliks.business.vpn.VpnConnection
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
            ImportDeepLinkParser.parse(link = intent.dataString)?.let { request ->
                importViewModel.onEvent(event = ImportEvent.Open(request = request))
            }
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

}
