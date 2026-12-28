package com.yas.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_17_18 = object : Migration(
    startVersion = 17,
    endVersion = 18,
) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE subscription ADD COLUMN wifiDelayMinutes INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE subscription ADD COLUMN routingProfile TEXT NOT NULL DEFAULT ''")
    }
}
