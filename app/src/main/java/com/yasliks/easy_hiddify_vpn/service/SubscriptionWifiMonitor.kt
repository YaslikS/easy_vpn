package com.yasliks.easy_hiddify_vpn.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.core.app.NotificationCompat
import com.yasliks.business.servers.ServerRepository
import com.yasliks.business.servers.declaresInsecureTls
import com.yasliks.business.subscriptions.SubscriptionRepository
import com.yasliks.business.subscriptions.domain.SubscriptionWifiSwitch
import com.yasliks.business.vpn.StartVpnResult
import com.yasliks.business.vpn.VpnConnection
import com.yasliks.easy_hiddify_vpn.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch

internal class SubscriptionWifiMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val vpn: VpnConnection,
    private val servers: ServerRepository,
    private val subscriptions: SubscriptionRepository,
    private val preferences: com.yasliks.business.servers.ServerPreferences,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun start() {
        val wifi = MutableStateFlow(false)
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        connectivity.registerNetworkCallback(
            NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build(),
            object : ConnectivityManager.NetworkCallback() {
                private val validated = mutableSetOf<Network>()

                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                        validated.add(network)
                    } else {
                        validated.remove(network)
                    }
                    wifi.value = validated.isNotEmpty()
                }

                override fun onLost(network: Network) {
                    validated.remove(network)
                    wifi.value = validated.isNotEmpty()
                }
            },
        )
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            combine(wifi, vpn.status, servers.servers, subscriptions.observeSubscriptions(), preferences.selection) { connected, status, saved, entries, selection ->
                val active = saved.firstOrNull {
                    connected && status.connected && it.id == status.activeServerId &&
                        it.name.contains("only Mobile", ignoreCase = true)
                }
                val entry = entries.firstOrNull {
                    it.url == active?.subscriptionUrl && it.wifiSwitch != SubscriptionWifiSwitch.DISABLED
                }
                val mode = if (active?.subscriptionUrlNotNull == "") selection.manualSettings.wifiSwitch
                    else entry?.wifiSwitch ?: SubscriptionWifiSwitch.DISABLED
                if (active == null || mode == SubscriptionWifiSwitch.DISABLED) null
                else Triple(active.id, mode, entry?.wifiDelayMinutes ?: 1)
            }.distinctUntilChanged().transformLatest { match ->
                if (match != null) {
                    delay(timeMillis = match.third * 60_000L)
                    emit(match)
                }
            }.collect { (activeId, mode) ->
                val active = servers.getServer(id = activeId) ?: return@collect
                val status = vpn.currentStatus()
                if (!wifi.value || !status.connected || status.activeServerId != activeId) return@collect
                val next = servers.getAll().firstOrNull {
                    it.subscriptionUrlNotNull == active.subscriptionUrlNotNull &&
                        !it.name.contains("only Mobile", ignoreCase = true) &&
                        !declaresInsecureTls(config = it.config)
                } ?: return@collect
                if (mode == SubscriptionWifiSwitch.NOTIFY) {
                    notify(message = R.string.subscription_wifi_suggestion)
                } else {
                    val result = vpn.switchActiveServer(
                        previousId = activeId,
                        server = next,
                        disconnectText = context.getString(R.string.push_button_text),
                    )
                    if (result == StartVpnResult.Requested && mode == SubscriptionWifiSwitch.SWITCH_AND_NOTIFY) {
                        notify(message = R.string.subscription_wifi_switch_requested)
                    }
                }
            }
        }
    }

    private fun notify(message: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        val channel = "subscription-wifi"
        manager.createNotificationChannel(
            NotificationChannel(
                channel,
                context.getString(R.string.subscription_wifi_switch),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        try {
            manager.notify(
                channel,
                0,
                NotificationCompat.Builder(context, channel)
                    .setSmallIcon(android.R.drawable.stat_notify_sync)
                    .setContentTitle(context.getString(R.string.subscription_wifi_switch))
                    .setContentText(context.getString(message))
                    .setAutoCancel(true)
                    .build(),
            )
        } catch (_: SecurityException) {
            // Notification permission may have been revoked.
        }
    }
}
