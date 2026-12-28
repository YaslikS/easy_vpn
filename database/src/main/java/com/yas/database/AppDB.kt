package com.yas.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.yas.database.dao.AppsDao
import com.yas.database.dao.ServerDao
import com.yas.database.data.AppDTO
import com.yas.database.data.ServerDTO
import com.yas.database.data.SubscriptionDTO
import com.yas.database.migrations.MIGRATION_1_2
import com.yas.database.migrations.MIGRATION_2_3
import com.yas.database.migrations.MIGRATION_3_4
import com.yas.database.migrations.MIGRATION_4_5
import com.yas.database.migrations.MIGRATION_5_6
import com.yas.database.migrations.MIGRATION_6_7
import com.yas.database.migrations.MIGRATION_7_8
import com.yas.database.migrations.MIGRATION_8_9
import com.yas.database.migrations.MIGRATION_9_10
import com.yas.database.migrations.MIGRATION_10_11
import com.yas.database.migrations.MIGRATION_11_12
import com.yas.database.migrations.MIGRATION_12_13
import com.yas.database.migrations.MIGRATION_13_14
import com.yas.database.migrations.MIGRATION_14_15
import com.yas.database.migrations.MIGRATION_15_16
import com.yas.database.migrations.MIGRATION_16_17
import com.yas.database.migrations.MIGRATION_17_18


@Database(
    entities = [
        AppDTO::class,
        ServerDTO::class,
        SubscriptionDTO::class,
    ],
    version = 18,
    exportSchema = true,
)
internal abstract class AppDB : RoomDatabase() {

    companion object {

        private val lock = Any()

        @Volatile
        private var INSTANCE: AppDB? = null

        @Synchronized
        fun getDatabase(context: Context): AppDB {
            return INSTANCE ?: synchronized(lock) {
                buildDatabase(
                    context = context,
                    name = "easy_hiddify_app.db",
                ).also { INSTANCE = it }
            }
        }

        internal fun buildDatabase(
            context: Context,
            name: String,
        ): AppDB = Room.databaseBuilder(
            context = context,
            klass = AppDB::class.java,
            name = name,
        ).addMigrations(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
            MIGRATION_17_18,
        ).build()
    }

    abstract fun appsDao(): AppsDao
    abstract fun serverDao(): ServerDao
}
