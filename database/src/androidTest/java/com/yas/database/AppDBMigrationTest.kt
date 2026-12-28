package com.yas.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import com.yas.database.data.ServerDTO
import com.yas.database.data.SubscriptionDTO
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDBMigrationTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun updatingSubscriptionPreservesUserTitleAndSort() = runBlocking {
        val name = "subscription-update-preserves-settings.db"
        context.deleteDatabase(name)
        val db = AppDB.buildDatabase(context = context, name = name)
        try {
            val dao = db.serverDao()
            val url = "https://example.test/subscription"
            dao.saveImport(
                items = listOf(ServerDTO(name = "First", config = "first")),
                subscription = SubscriptionDTO(url = url, title = "Original"),
            )
            dao.updateSubscriptionTitle(url = url, title = "Custom")
            dao.updateSubscriptionSort(url = url, sortOrder = "LATENCY")
            dao.updateSubscriptionRefreshOnOpen(url = url, enabled = true)
            dao.updateAutoRefreshHours(url = url, hours = 12)
            dao.updateHideServerSettings(url = url, enabled = true)
            dao.updateNotifyOnRefresh(url = url, enabled = true)
            dao.updateWifiDelay(url = url, minutes = 20)
            dao.updateRoutingProfile(url = url, profile = "BLOCK example.test")
            dao.updateOpeningBehavior(
                url = url,
                ping = true,
                connect = "LOWEST_DELAY",
                collapse = false,
            )
            dao.updatePendingPreview(url = url, preview = "pending")
            dao.saveImport(
                items = listOf(ServerDTO(name = "Updated", config = "second")),
                subscription = SubscriptionDTO(url = url, title = "New server title", uploadBytes = 10, downloadBytes = 20),
            )
            val result = dao.subscriptions().first().single()
            assertEquals("Custom", result.customTitle)
            assertEquals("LATENCY", result.sortOrder)
            assertEquals(true, result.refreshOnOpen)
            assertEquals(12, result.autoRefreshHours)
            assertEquals(true, result.hideServerSettings)
            assertEquals(true, result.notifyOnRefresh)
            assertEquals(20, result.wifiDelayMinutes)
            assertEquals("BLOCK example.test", result.routingProfile)
            assertEquals(true, result.pingOnOpen)
            assertEquals("LOWEST_DELAY", result.autoConnect)
            assertFalse(result.allowCollapse)
            assertEquals("pending", result.pendingPreview)
            assertEquals("New server title", result.title)
            assertEquals(10L, result.uploadBytes)
            assertEquals(20L, result.downloadBytes)
            assertEquals("Updated", dao.getBySource(subscriptionUrl = url).single().name)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun savingConfirmedPreviewClearsOnlyMatchingPendingPreview() = runBlocking {
        val name = "subscription-pending-confirmation.db"
        context.deleteDatabase(name)
        val db = AppDB.buildDatabase(context = context, name = name)
        try {
            val dao = db.serverDao()
            val url = "https://example.test/subscription"
            dao.saveImport(
                items = listOf(ServerDTO(name = "First", config = "first")),
                subscription = SubscriptionDTO(url = url),
            )
            dao.updatePendingPreview(url = url, preview = "newer")
            dao.saveImport(
                items = listOf(ServerDTO(name = "Second", config = "second")),
                subscription = SubscriptionDTO(url = url, pendingPreview = "older"),
            )
            assertEquals("newer", dao.getSubscription(url = url)?.pendingPreview)
            dao.saveImport(
                items = listOf(ServerDTO(name = "Third", config = "third")),
                subscription = SubscriptionDTO(url = url, pendingPreview = "newer"),
            )
            assertEquals(null, dao.getSubscription(url = url)?.pendingPreview)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun upgradesIntermediateVersionNineSchemasWithoutLosingData() = runBlocking {
        for (columns in 0..5) {
            val name = "intermediate-nine-$columns.db"
            context.deleteDatabase(name)
            try {
                createLegacyDatabase(name = name, version = 7)
                SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                    db.execSQL("DELETE FROM app WHERE id = 2")
                    db.execSQL("CREATE UNIQUE INDEX index_app_packageName ON app (packageName)")
                    val definitions = listOf(
                        "uploadBytes INTEGER",
                        "downloadBytes INTEGER",
                        "totalBytes INTEGER",
                        "customTitle TEXT",
                        "sortOrder TEXT NOT NULL DEFAULT 'ORIGINAL'",
                    )
                    definitions.take(columns).forEach { db.execSQL("ALTER TABLE subscription ADD COLUMN $it") }
                    if (columns >= 1) db.execSQL("UPDATE subscription SET uploadBytes = 17")
                    if (columns >= 4) db.execSQL("UPDATE subscription SET customTitle = 'Custom'")
                    db.version = 9
                }
                val db = AppDB.buildDatabase(context = context, name = name)
                try {
                    val subscription = db.serverDao().subscriptions().first().single()
                    assertEquals("Test subscription", subscription.title)
                    assertEquals(if (columns >= 1) 17L else null, subscription.uploadBytes)
                    assertEquals(if (columns >= 4) "Custom" else null, subscription.customTitle)
                    assertEquals("ORIGINAL", subscription.sortOrder)
                    assertEquals("test-config", db.serverDao().getAll().single().config)
                } finally {
                    db.close()
                }
            } finally {
                context.deleteDatabase(name)
            }
        }
    }

    @Test
    fun upgradesEveryReleasedSchemaAndPreservesSavedData() = runBlocking {
        for (version in 1..7) {
            val name = "migration-from-$version.db"
            context.deleteDatabase(name)
            try {
                createLegacyDatabase(
                    name = name,
                    version = version,
                )
                val db = AppDB.buildDatabase(
                    context = context,
                    name = name,
                )
                try {
                    val app = db.appsDao().getAll().single()
                    assertEquals("Version $version", "example.app", app.packageName)
                    assertFalse("Version $version", app.isSelected)
                    assertEquals("Version $version", 1, app.id)

                    val servers = db.serverDao().getAll()
                    assertEquals("Version $version", if (version >= 2) 1 else 0, servers.size)
                    servers.singleOrNull()?.let { server ->
                        assertEquals("test-config", server.config)
                        assertEquals(if (version == 7 || version == 6) 123L else -1L, server.pingMs)
                        assertEquals(if (version >= 4) "https://example.test/list" else null, server.subscriptionUrl)
                    }

                    val subscriptions = db.serverDao().subscriptions().first()
                    assertEquals("Version $version", if (version >= 4) 1 else 0, subscriptions.size)
                    subscriptions.singleOrNull()?.let { subscription ->
                        assertEquals(if (version >= 5) 123456L else null, subscription.expiresAt)
                        assertEquals(if (version >= 7) "Test subscription" else null, subscription.title)
                    }
                } finally {
                    db.close()
                }
            } finally {
                context.deleteDatabase(name)
            }
        }
    }

    private fun createLegacyDatabase(
        name: String,
        version: Int,
    ) {
        val path = context.getDatabasePath(name)
        path.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(path, null).use { db ->
            db.execSQL(
                """CREATE TABLE app (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    packageName TEXT NOT NULL, name TEXT NOT NULL,
                    isSelected INTEGER NOT NULL, iconPath TEXT
                )""".trimIndent()
            )
            db.execSQL("INSERT INTO app VALUES (1, 'example.app', 'Example', 0, NULL)")
            db.execSQL("INSERT INTO app VALUES (2, 'example.app', 'Example duplicate', 1, NULL)")
            if (version >= 2) {
                db.execSQL(
                    "CREATE TABLE server (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "config TEXT NOT NULL, name TEXT NOT NULL)"
                )
                db.execSQL("INSERT INTO server VALUES (1, 'test-config', 'Test server')")
            }
            if (version >= 3) {
                db.execSQL("ALTER TABLE server ADD COLUMN pingMs INTEGER NOT NULL DEFAULT -1")
                db.execSQL("UPDATE server SET pingMs = 123")
            }
            if (version >= 4) {
                db.execSQL("ALTER TABLE server ADD COLUMN subscriptionUrl TEXT")
                db.execSQL("CREATE TABLE subscription (url TEXT NOT NULL PRIMARY KEY)")
                db.execSQL("INSERT INTO subscription VALUES ('https://example.test/list')")
                db.execSQL("UPDATE server SET subscriptionUrl = 'https://example.test/list'")
            }
            if (version >= 5) {
                db.execSQL("ALTER TABLE subscription ADD COLUMN expiresAt INTEGER")
                db.execSQL("UPDATE subscription SET expiresAt = 123456")
            }
            if (version >= 7) {
                db.execSQL("ALTER TABLE subscription ADD COLUMN title TEXT")
                db.execSQL("UPDATE subscription SET title = 'Test subscription'")
            }
            db.version = version
        }
    }
}
