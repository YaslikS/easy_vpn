package com.yas.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_15_16 = object : Migration(
    startVersion = 15,
    endVersion = 16,
) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE subscription ADD COLUMN pingOnOpen INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE subscription ADD COLUMN autoConnect TEXT NOT NULL DEFAULT 'DISABLED'")
        db.execSQL("ALTER TABLE subscription ADD COLUMN allowCollapse INTEGER NOT NULL DEFAULT 1")
    }
}
