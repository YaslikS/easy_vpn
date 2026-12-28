package com.yas.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_11_12 = object : Migration(
    startVersion = 11,
    endVersion = 12,
) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE subscription ADD COLUMN sendDeviceInfo INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE subscription ADD COLUMN requestTimeoutSeconds INTEGER NOT NULL DEFAULT 10")
        db.execSQL("ALTER TABLE subscription ADD COLUMN requestUserAgent TEXT")
    }
}
