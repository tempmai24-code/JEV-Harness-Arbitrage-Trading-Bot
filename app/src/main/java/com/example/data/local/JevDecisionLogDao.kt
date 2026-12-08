package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface JevDecisionLogDao {

    @Query("SELECT * FROM jev_decision_logs ORDER BY timestamp DESC")
    fun getAllDecisionLogs(): Flow<List<JevDecisionLogEntity>>

    @Query("SELECT * FROM jev_decision_logs WHERE category = :category ORDER BY timestamp DESC")
    fun getDecisionLogsByCategory(category: String): Flow<List<JevDecisionLogEntity>>

    @Query("SELECT * FROM jev_decision_logs WHERE isHaltedOrBlocked = 1 ORDER BY timestamp DESC")
    fun getHaltedThreatLogs(): Flow<List<JevDecisionLogEntity>>

    @Query("SELECT * FROM jev_decision_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentDecisionLogs(limit: Int = 50): Flow<List<JevDecisionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecisionLog(log: JevDecisionLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecisionLogs(logs: List<JevDecisionLogEntity>)

    @Query("DELETE FROM jev_decision_logs WHERE id = :id")
    suspend fun deleteDecisionLog(id: Long)

    @Query("DELETE FROM jev_decision_logs")
    suspend fun clearAllDecisionLogs()

    @Query("SELECT COUNT(*) FROM jev_decision_logs")
    suspend fun getDecisionLogsCount(): Int
}
