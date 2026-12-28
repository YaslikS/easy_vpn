package com.yas.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_14_15 = object : Migration(
    startVersion = 14,
    endVersion = 15,
) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE subscription ADD COLUMN hideServerSettings INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE subscription ADD COLUMN notifyOnRefresh INTEGER NOT NULL DEFAULT 0")
    }
}
