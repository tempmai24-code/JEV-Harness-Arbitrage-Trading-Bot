package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TradeJournalDao {
    @Query("SELECT * FROM trade_journals ORDER BY openTimestamp DESC")
    fun getAllTrades(): Flow<List<TradeJournalEntity>>

    @Query("SELECT * FROM trade_journals WHERE orderStatus = 'OPEN' ORDER BY openTimestamp DESC")
    fun getOpenTrades(): Flow<List<TradeJournalEntity>>

    @Query("SELECT * FROM trade_journals WHERE id = :id LIMIT 1")
    suspend fun getTradeById(id: String): TradeJournalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrade(trade: TradeJournalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trades: List<TradeJournalEntity>)

    @Update
    suspend fun updateTrade(trade: TradeJournalEntity)

    @Query("DELETE FROM trade_journals WHERE id = :id")
    suspend fun deleteTrade(id: String)

    @Query("DELETE FROM trade_journals")
    suspend fun clearAllTrades()
}
