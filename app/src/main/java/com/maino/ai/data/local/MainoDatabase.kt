package com.maino.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AgentTaskEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class MainoDatabase : RoomDatabase() {
    abstract fun agentTaskDao(): AgentTaskDao

    companion object {
        private const val DATABASE_NAME = "maino-ai.db"

        @Volatile
        private var instance: MainoDatabase? = null

        fun getInstance(context: Context): MainoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room
                    .databaseBuilder(
                        context.applicationContext,
                        MainoDatabase::class.java,
                        DATABASE_NAME,
                    ).build()
                    .also { instance = it }
            }
    }
}
