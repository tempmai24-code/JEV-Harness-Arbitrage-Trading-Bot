package com.example.data.model

enum class AgentOperationalState {
    ACTIVE_SCANNING,     // Actively reading DEX mempool & orderbooks
    EXECUTING_SWAP,      // Executing approved trade through Jev Gate
    GUARDRAIL_HALTED,    // Intercepted threat: trade halted by Jev System One
    STANDBY_REGIME,      // Waiting for optimal market regime
    USER_PAUSED          // Manually paused by human operator override
}

data class ActiveTradingAgent(
    val id: String,
    val name: String,
    val codeIdentifier: String,
    val chainNetwork: String,
    val primaryStrategy: String,
    val state: AgentOperationalState,
    val targetPairOrAsset: String,
    val currentActionDescription: String,
    val jevGateLatencyMs: Long,
    val lastJevVerdict: String,
    val totalTrades24h: Int,
    val winRatePct: Double,
    val profitOrSavingsUsd: Double,
    val isAutoExecutionEnabled: Boolean = true,
    val lastHeartbeatMs: Long = System.currentTimeMillis()
)
