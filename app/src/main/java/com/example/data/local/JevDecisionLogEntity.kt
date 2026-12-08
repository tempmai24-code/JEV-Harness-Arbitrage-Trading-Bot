package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "jev_decision_logs")
data class JevDecisionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String, // "MARKET_MAKER_ACCUMULATION", "TOOL_CALL_GATING", "FLASH_LOAN_ARBITRAGE", "PLAYGROUND_TEST"
    val model: String = "jev-latest",
    val stateContext: String,
    val questionKey: String,
    val questionType: String, // "NOUL", "CHOICE", "SCORE"
    val instructions: String,
    val decisionOutcome: String,
    val confidenceScore: Double,
    val isHaltedOrBlocked: Boolean,
    val latencyMs: Long,
    val tokenCostMicros: Double,
    val timestamp: Long = System.currentTimeMillis()
)
