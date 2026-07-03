package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [UserProfile::class, Transaction::class], version = 1, exportSchema = false)
abstract class PokerDatabase : RoomDatabase() {
    abstract fun pokerDao(): PokerDao

    companion object {
        @Volatile
        private var INSTANCE: PokerDatabase? = null

        fun getDatabase(context: Context): PokerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PokerDatabase::class.java,
                    "poker_master_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
