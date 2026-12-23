package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WorldSlotEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CreatorDatabase : RoomDatabase() {
    abstract fun worldSlotDao(): WorldSlotDao

    companion object {
        @Volatile
        private var INSTANCE: CreatorDatabase? = null

        fun getInstance(context: Context): CreatorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CreatorDatabase::class.java,
                    "the_creator_worlds.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
