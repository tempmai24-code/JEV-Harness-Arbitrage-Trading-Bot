package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HarnessAuditLog::class,
        HarnessRule::class,
        TradingSignalEntity::class,
        JevDecisionLogEntity::class,
        ApiBindingEntity::class,
        TradeJournalEntity::class,
        UserProfileEntity::class,
        TradeHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun harnessDao(): HarnessDao
    abstract fun tradingSignalDao(): TradingSignalDao
    abstract fun jevDecisionLogDao(): JevDecisionLogDao
    abstract fun apiBindingDao(): ApiBindingDao
    abstract fun tradeJournalDao(): TradeJournalDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun tradeHistoryDao(): TradeHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "jev_harness_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
