package com.yas.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val columns = mutableSetOf<String>()
        db.query("PRAGMA table_info(subscription)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                columns.add(cursor.getString(nameIndex))
            }
        }
        if ("uploadBytes" !in columns) db.execSQL("ALTER TABLE subscription ADD COLUMN uploadBytes INTEGER")
        if ("downloadBytes" !in columns) db.execSQL("ALTER TABLE subscription ADD COLUMN downloadBytes INTEGER")
        if ("totalBytes" !in columns) db.execSQL("ALTER TABLE subscription ADD COLUMN totalBytes INTEGER")
        if ("customTitle" !in columns) db.execSQL("ALTER TABLE subscription ADD COLUMN customTitle TEXT")
        if ("sortOrder" !in columns) {
            db.execSQL("ALTER TABLE subscription ADD COLUMN sortOrder TEXT NOT NULL DEFAULT 'ORIGINAL'")
        }
    }
}
