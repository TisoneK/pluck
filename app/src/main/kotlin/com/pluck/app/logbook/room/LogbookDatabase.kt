package com.pluck.app.logbook.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SessionEntity::class, RoundEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class LogbookDatabase : RoomDatabase() {

    abstract fun logbookDao(): LogbookDao

    companion object {
        @Volatile
        private var instance: LogbookDatabase? = null

        /**
         * v1 → v2 (ADR-3): add the nullable `revealedBoard` column to `rounds`.
         * A plain additive migration keeps every existing round row — no data is
         * dropped (destructive fallback would lose the user's history).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rounds ADD COLUMN revealedBoard TEXT")
            }
        }

        fun get(context: Context): LogbookDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LogbookDatabase::class.java,
                    "pluck-logbook.db",
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
