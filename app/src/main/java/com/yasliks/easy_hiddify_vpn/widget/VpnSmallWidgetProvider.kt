package com.yasliks.easy_hiddify_vpn.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.yasliks.business.vpn.VpnConnection
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class VpnSmallWidgetProvider : AppWidgetProvider() {
    @Inject
    lateinit var vpn: VpnConnection

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        VpnWidgetViews.updateSmall(
            context = context,
            manager = appWidgetManager,
            ids = appWidgetIds,
            connected = vpn.currentStatus().connected,
        )
    }
}
