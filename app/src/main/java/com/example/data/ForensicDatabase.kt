package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [EvidenceEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ForensicDatabase : RoomDatabase() {
    abstract fun evidenceDao(): EvidenceDao

    companion object {
        @Volatile
        private var INSTANCE: ForensicDatabase? = null

        fun getInstance(context: Context): ForensicDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ForensicDatabase::class.java,
                    "lelesoftware_delil_kasasi.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
