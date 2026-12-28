package com.yas.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_16_17 = object : Migration(
    startVersion = 16,
    endVersion = 17,
) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE subscription ADD COLUMN wifiSwitch TEXT NOT NULL DEFAULT 'DISABLED'")
    }
}
