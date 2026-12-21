package com.yasliks.easy_hiddify_vpn.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.base.MainActivity
import com.yasliks.easy_hiddify_vpn.prefs.AppPrefs

internal object VpnWidgetViews {
    fun updateSmall(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        connected: Boolean,
    ) {
        if (ids.isEmpty()) return
        val views = create(
            context = context,
            layout = R.layout.widget_vpn_small,
            status = if (connected) R.string.widget_connected else R.string.widget_disconnected,
            connected = connected,
        )
        manager.updateAppWidget(ids, views)
    }

    fun updateLarge(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        speeds: Pair<String, String>?,
    ) {
        if (ids.isEmpty()) return
        val views = create(
            context = context,
            layout = R.layout.widget_vpn_large,
            status = if (speeds != null) R.string.widget_secure else R.string.widget_ready,
            connected = speeds != null,
        )
        views.setTextViewText(R.id.widget_tv_down, speeds?.first ?: context.getString(R.string.widget_zero_speed))
        views.setTextViewText(R.id.widget_tv_up, speeds?.second ?: context.getString(R.string.widget_zero_speed))
        manager.updateAppWidget(ids, views)
    }

    private fun create(
        context: Context,
        layout: Int,
        status: Int,
        connected: Boolean,
    ): RemoteViews = RemoteViews(context.packageName, layout).apply {
        setTextViewText(R.id.widget_tv_status, context.getString(status))
        setImageViewResource(
            R.id.widget_btn_icon,
            if (connected) R.drawable.widget_icon_active else R.drawable.widget_icon_inactive,
        )
        val openApp = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val toggle = Intent(context, WidgetActionReceiver::class.java).apply {
            action = AppPrefs.RECEIVER_TOGGLE_VPN
        }
        setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(
                context,
                0,
                openApp,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        setOnClickPendingIntent(
            R.id.widget_btn_icon,
            PendingIntent.getBroadcast(
                context,
                1,
                toggle,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
    }
}
