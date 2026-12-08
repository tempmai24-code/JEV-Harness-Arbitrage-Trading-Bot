package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TradingSignalDao {

    @Query("SELECT * FROM trading_signals ORDER BY timestamp DESC")
    fun getAllTradingSignals(): Flow<List<TradingSignalEntity>>

    @Query("SELECT * FROM trading_signals WHERE gateDecision = :decision ORDER BY timestamp DESC")
    fun getSignalsByDecision(decision: String): Flow<List<TradingSignalEntity>>

    @Query("SELECT * FROM trading_signals WHERE tokenSymbol = :tokenSymbol ORDER BY timestamp DESC")
    fun getSignalsForToken(tokenSymbol: String): Flow<List<TradingSignalEntity>>

    @Query("SELECT * FROM trading_signals ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentSignals(limit: Int = 30): Flow<List<TradingSignalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSignal(signal: TradingSignalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSignals(signals: List<TradingSignalEntity>)

    @Query("DELETE FROM trading_signals WHERE id = :id")
    suspend fun deleteSignal(id: String)

    @Query("DELETE FROM trading_signals")
    suspend fun clearAllSignals()

    @Query("SELECT COUNT(*) FROM trading_signals")
    suspend fun getSignalsCount(): Int
}
