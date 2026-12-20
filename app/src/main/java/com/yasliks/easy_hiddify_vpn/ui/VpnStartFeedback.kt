package com.yasliks.easy_hiddify_vpn.ui

import android.content.Context
import android.widget.Toast
import com.yasliks.business.vpn.StartVpnResult
import com.yasliks.easy_hiddify_vpn.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun Context.showVpnStartFeedback(result: StartVpnResult?) {
    val message = when (result) {
        StartVpnResult.NoSelectedApps -> R.string.vpn_no_selected_apps
        StartVpnResult.LocalNetworkPermissionRequired -> R.string.settings_lan_permission_required
        StartVpnResult.NoResponsiveServers -> R.string.auto_select_no_response
        StartVpnResult.ProxyModeRequiresServerLink -> R.string.settings_proxy_mode_requires_link
        else -> return
    }
    withContext(context = Dispatchers.Main.immediate) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
    }
}
