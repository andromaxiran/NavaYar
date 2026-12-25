package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CompositionEntity::class], version = 1, exportSchema = false)
abstract class NavayarDatabase : RoomDatabase() {
    abstract fun compositionDao(): CompositionDao

    companion object {
        @Volatile
        private var INSTANCE: NavayarDatabase? = null

        fun getInstance(context: Context): NavayarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NavayarDatabase::class.java,
                    "navayar_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
