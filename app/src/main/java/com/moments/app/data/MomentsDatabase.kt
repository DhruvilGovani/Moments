package com.moments.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AlbumEntity::class, MomentEntity::class],
    version = 4,
    exportSchema = false
)
abstract class MomentsDatabase : RoomDatabase() {
    abstract fun momentDao(): MomentDao

    companion object {
        @Volatile
        private var INSTANCE: MomentsDatabase? = null

        fun getInstance(context: Context): MomentsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MomentsDatabase::class.java,
                    "moments_creeper.db"
                ).fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
