package com.yasliks.business.subscriptions.domain

data class SubscriptionRequestOptions(
    val sendDeviceInfo: Boolean = true,
    val sendHwidCookie: Boolean = false,
    val timeoutSeconds: Int = 10,
    val userAgent: String? = null,
) {
    init {
        require(timeoutSeconds in 5..15)
        require(userAgent == null || (
            userAgent.length <= 512 &&
                userAgent.all { it.code in 32..126 }
            ))
    }
}
