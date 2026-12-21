package com.yasliks.easy_hiddify_vpn.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.yasliks.business.vpn.VpnConnection
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class VpnLargeWidgetProvider : AppWidgetProvider() {
    @Inject
    lateinit var vpn: VpnConnection

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val traffic = if (vpn.currentStatus().connected) vpn.currentTraffic() else null
        VpnWidgetViews.updateLarge(
            context = context,
            manager = appWidgetManager,
            ids = appWidgetIds,
            speeds = traffic?.let { it.downloadSpeed to it.uploadSpeed },
        )
    }
}
