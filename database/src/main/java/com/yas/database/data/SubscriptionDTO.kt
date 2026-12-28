package com.yas.database.data

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

@Entity(tableName = "subscription")
data class SubscriptionDTO(
    @PrimaryKey val url: String,
    val expiresAt: Long? = null,
    val title: String? = null,
    val uploadBytes: Long? = null,
    val downloadBytes: Long? = null,
    val totalBytes: Long? = null,
    val customTitle: String? = null,
    @androidx.room.ColumnInfo(defaultValue = "'ORIGINAL'") val sortOrder: String = "ORIGINAL",
    @androidx.room.ColumnInfo(defaultValue = "0") val refreshOnOpen: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "1") val sendDeviceInfo: Boolean = true,
    @androidx.room.ColumnInfo(defaultValue = "10") val requestTimeoutSeconds: Int = 10,
    val requestUserAgent: String? = null,
    @androidx.room.ColumnInfo(defaultValue = "0") val sendHwidCookie: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "0") val autoRefreshHours: Int = 0,
    val pendingPreview: String? = null,
    @androidx.room.ColumnInfo(defaultValue = "0") val hideServerSettings: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "0") val notifyOnRefresh: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "0") val pingOnOpen: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "'DISABLED'") val autoConnect: String = "DISABLED",
    @androidx.room.ColumnInfo(defaultValue = "1") val allowCollapse: Boolean = true,
    @androidx.room.ColumnInfo(defaultValue = "'DISABLED'") val wifiSwitch: String = "DISABLED",
    @androidx.room.ColumnInfo(defaultValue = "1") val wifiDelayMinutes: Int = 1,
    @androidx.room.ColumnInfo(defaultValue = "''") val routingProfile: String = "",
) {
    @get:Ignore
    val titleNotNull: String get() = title.orEmpty()

    @get:Ignore
    val expiresAtNotNull: Long get() = expiresAt ?: 0L
}
