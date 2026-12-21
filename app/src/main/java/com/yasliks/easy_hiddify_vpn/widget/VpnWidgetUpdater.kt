package com.yasliks.easy_hiddify_vpn.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.yasliks.business.vpn.VpnConnection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

class VpnWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val vpn: VpnConnection,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun start() {
        val manager = AppWidgetManager.getInstance(context)
        val small = ComponentName(context, VpnSmallWidgetProvider::class.java)
        val large = ComponentName(context, VpnLargeWidgetProvider::class.java)
        val connected = vpn.status.map { it.connected }.distinctUntilChanged()
        scope.launch {
            connected.collect { active ->
                VpnWidgetViews.updateSmall(
                    context = context,
                    manager = manager,
                    ids = manager.getAppWidgetIds(small),
                    connected = active,
                )
            }
        }
        scope.launch {
            combine(connected, vpn.traffic) { active, traffic ->
                if (active) traffic.downloadSpeed to traffic.uploadSpeed else null
            }.distinctUntilChanged().collect { speeds ->
                VpnWidgetViews.updateLarge(
                    context = context,
                    manager = manager,
                    ids = manager.getAppWidgetIds(large),
                    speeds = speeds,
                )
            }
        }
    }
}
