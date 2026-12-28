package com.yasliks.business.servers

import com.yasliks.business.subscriptions.domain.SubscriptionSort
import com.yasliks.business.subscriptions.domain.SubscriptionWifiSwitch

data class ManualServerSettings(
    val sort: SubscriptionSort = SubscriptionSort.LATENCY,
    val allowCollapse: Boolean = true,
    val pingOnOpen: Boolean = false,
    val wifiSwitch: SubscriptionWifiSwitch = SubscriptionWifiSwitch.DISABLED,
)
