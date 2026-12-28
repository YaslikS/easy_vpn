package com.yas.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_13_14 = object : Migration(
    startVersion = 13,
    endVersion = 14,
) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE subscription ADD COLUMN autoRefreshHours INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE subscription ADD COLUMN pendingPreview TEXT")
    }
}
