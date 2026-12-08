package com.sitecheck.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        InspectionEntity::class,
        AnswerEntity::class,
        PhotoEntity::class,
        FindingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun inspectionDao(): InspectionDao
    abstract fun answerDao(): AnswerDao
    abstract fun photoDao(): PhotoDao
    abstract fun findingDao(): FindingDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        // Une seule base pour toute l'application
        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sitecheck.db"
                ).build().also { instance = it }
            }
        }
    }
}