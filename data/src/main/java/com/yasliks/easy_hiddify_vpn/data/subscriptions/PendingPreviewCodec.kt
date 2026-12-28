package com.yasliks.easy_hiddify_vpn.data.subscriptions

import com.yasliks.business.subscriptions.domain.ImportPreview
import com.yasliks.business.subscriptions.domain.ImportedServer
import com.yasliks.business.subscriptions.domain.Subscription
import com.yasliks.business.subscriptions.domain.SubscriptionTraffic
import kotlinx.collections.immutable.toImmutableList
import org.json.JSONArray
import org.json.JSONObject

internal object PendingPreviewCodec {
    fun encode(preview: ImportPreview): String {
        val subscription = requireNotNull(preview.subscription)
        val servers = JSONArray()
        preview.servers.forEach { server ->
            servers.put(JSONObject().put("name", server.name).put("config", server.config))
        }
        return JSONObject()
            .put("url", subscription.url)
            .put("title", subscription.title)
            .put("expiresAt", subscription.expiresAt)
            .put("upload", subscription.traffic?.uploadBytes)
            .put("download", subscription.traffic?.downloadBytes)
            .put("total", subscription.traffic?.totalBytes)
            .put("skipped", preview.skipped)
            .put("servers", servers)
            .toString()
    }

    fun decode(encoded: String): ImportPreview {
        val json = JSONObject(encoded)
        val servers = json.getJSONArray("servers")
        val traffic = if (json.has("upload") || json.has("download") || json.has("total")) {
            SubscriptionTraffic(
                uploadBytes = json.optLong("upload", 0),
                downloadBytes = json.optLong("download", 0),
                totalBytes = if (json.has("total")) json.getLong("total") else null,
            )
        } else {
            null
        }
        return ImportPreview(
            servers = (0 until servers.length()).map { index ->
                val server = servers.getJSONObject(index)
                ImportedServer(
                    name = server.getString("name"),
                    config = server.getString("config"),
                )
            }.toImmutableList(),
            skipped = json.getInt("skipped"),
            subscription = Subscription(
                url = json.getString("url"),
                title = if (json.has("title")) json.getString("title") else null,
                expiresAt = if (json.has("expiresAt")) json.getLong("expiresAt") else null,
                traffic = traffic,
            ),
        )
    }
}
