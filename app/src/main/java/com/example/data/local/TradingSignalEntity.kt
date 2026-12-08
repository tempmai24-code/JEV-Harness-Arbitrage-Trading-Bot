package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trading_signals")
data class TradingSignalEntity(
    @PrimaryKey
    val id: String,
    val tokenSymbol: String,
    val statePrompt: String,
    val isInsiderPumpProb: Double,
    val marketRegime: String,
    val marketRegimeConfidence: Double,
    val riskRating: Double,
    val gateDecision: String, // "AUTO_EXECUTE_SWAP", "RISK_HALTED_GUARDRAIL", "NEUTRAL_NO_ACTION"
    val latencyMs: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val dexPlatform: String? = null,
    val executionAmountUsd: Double? = null,
    val simulatedPnlPct: Double? = null,
    val txHash: String? = null
)
