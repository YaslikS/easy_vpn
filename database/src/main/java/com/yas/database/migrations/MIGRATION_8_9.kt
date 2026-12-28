package com.yas.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE subscription ADD COLUMN uploadBytes INTEGER")
        db.execSQL("ALTER TABLE subscription ADD COLUMN downloadBytes INTEGER")
        db.execSQL("ALTER TABLE subscription ADD COLUMN totalBytes INTEGER")
        db.execSQL("ALTER TABLE subscription ADD COLUMN customTitle TEXT")
        db.execSQL("ALTER TABLE subscription ADD COLUMN sortOrder TEXT NOT NULL DEFAULT 'ORIGINAL'")
    }
}
