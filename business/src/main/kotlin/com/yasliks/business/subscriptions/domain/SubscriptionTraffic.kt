package com.yasliks.business.subscriptions.domain

data class SubscriptionTraffic(
    val uploadBytes: Long,
    val downloadBytes: Long,
    val totalBytes: Long?,
) {
    val usedBytes: Long get() = if (Long.MAX_VALUE - uploadBytes < downloadBytes) {
        Long.MAX_VALUE
    } else {
        uploadBytes + downloadBytes
    }

    val progress: Float?
        get() = totalBytes?.takeIf { it > 0 }?.let {
            (usedBytes.toDouble() / it.toDouble()).coerceIn(0.0, 1.0).toFloat()
        }
}
