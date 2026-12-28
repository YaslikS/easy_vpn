package com.yasliks.business.subscriptions.domain

data class Subscription(
    val url: String,
    val expiresAt: Long? = null,
    val title: String? = null,
    val traffic: SubscriptionTraffic? = null,
    val customTitle: String? = null,
    val sort: SubscriptionSort = SubscriptionSort.LATENCY,
    val refreshOnOpen: Boolean = false,
    val requestOptions: SubscriptionRequestOptions = SubscriptionRequestOptions(),
    val autoRefreshHours: Int = 0,
    val hasPendingPreview: Boolean = false,
    val hideServerSettings: Boolean = false,
    val notifyOnRefresh: Boolean = false,
    val pingOnOpen: Boolean = false,
    val autoConnect: SubscriptionAutoConnect = SubscriptionAutoConnect.DISABLED,
    val allowCollapse: Boolean = true,
    val wifiSwitch: SubscriptionWifiSwitch = SubscriptionWifiSwitch.DISABLED,
    val wifiDelayMinutes: Int = 1,
    val routingProfile: String = "",
) {
    val expiresAtNotNull: Long get() = expiresAt ?: 0L
    val titleNotNull: String get() = title.orEmpty()
    val displayTitle: String get() = customTitle?.takeIf { it.isNotBlank() } ?: titleNotNull
}
