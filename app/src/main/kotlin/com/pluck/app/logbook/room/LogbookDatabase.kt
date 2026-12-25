package com.pluck.app.logbook.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SessionEntity::class, RoundEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LogbookDatabase : RoomDatabase() {

    abstract fun logbookDao(): LogbookDao

    companion object {
        @Volatile
        private var instance: LogbookDatabase? = null

        fun get(context: Context): LogbookDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LogbookDatabase::class.java,
                    "pluck-logbook.db",
                ).build().also { instance = it }
            }
    }
}
