package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TradeHistoryDao {

    @Query("SELECT * FROM trade_history ORDER BY exitTime DESC")
    fun getAllTrades(): Flow<List<TradeHistoryEntity>>

    @Query("SELECT * FROM trade_history WHERE isWin = 1 ORDER BY exitTime DESC")
    fun getWinningTrades(): Flow<List<TradeHistoryEntity>>

    @Query("SELECT * FROM trade_history WHERE isWin = 0 ORDER BY exitTime DESC")
    fun getLosingTrades(): Flow<List<TradeHistoryEntity>>

    @Query("SELECT * FROM trade_history WHERE pair LIKE '%' || :pair || '%' ORDER BY exitTime DESC")
    fun getTradesByPair(pair: String): Flow<List<TradeHistoryEntity>>

    @Query("SELECT * FROM trade_history WHERE symbol = :symbol ORDER BY exitTime DESC")
    fun getTradesBySymbol(symbol: String): Flow<List<TradeHistoryEntity>>

    @Query("SELECT * FROM trade_history WHERE exitTime >= :sinceTimestamp ORDER BY exitTime DESC")
    fun getTradesSince(sinceTimestamp: Long): Flow<List<TradeHistoryEntity>>

    @Query("SELECT COUNT(*) FROM trade_history")
    fun getTradeCount(): Flow<Int>

    @Query("SELECT SUM(profitLoss) FROM trade_history")
    fun getTotalProfitLoss(): Flow<Double?>

    @Query("SELECT SUM(feesIncurred) FROM trade_history")
    fun getTotalFeesIncurred(): Flow<Double?>

    @Query("SELECT SUM(slippage) FROM trade_history")
    fun getTotalSlippageIncurred(): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrade(trade: TradeHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trades: List<TradeHistoryEntity>)

    @Update
    suspend fun updateTrade(trade: TradeHistoryEntity)

    @Delete
    suspend fun deleteTrade(trade: TradeHistoryEntity)

    @Query("DELETE FROM trade_history WHERE id = :id")
    suspend fun deleteTradeById(id: String)

    @Query("DELETE FROM trade_history")
    suspend fun clearAllTrades()
}
