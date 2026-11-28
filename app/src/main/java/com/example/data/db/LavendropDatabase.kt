package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HomeItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LavendropDatabase : RoomDatabase() {
    abstract fun homeItemDao(): HomeItemDao

    companion object {
        private const val DB_NAME = "lavendrop_launcher.db"

        fun create(context: Context): LavendropDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                LavendropDatabase::class.java,
                DB_NAME
            ).build()
        }
    }
}
