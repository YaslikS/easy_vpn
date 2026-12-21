package com.yasliks.business.subscriptions

import com.yasliks.business.subscriptions.data.SubscriptionDevice
import java.net.URI

fun interface SubscriptionDeviceProvider {
    fun forSubscription(source: URI): SubscriptionDevice?
}
