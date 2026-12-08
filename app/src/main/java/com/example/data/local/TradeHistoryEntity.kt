package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Room Database Entity to store CEX-to-CEX and cross-exchange arbitrage trade logs.
 * Foundation for the trade history journal functionality.
 */
@Entity(tableName = "trade_history")
data class TradeHistoryEntity(
    @PrimaryKey
    val id: String = "CEX-TRD-" + UUID.randomUUID().toString().take(8).uppercase(),
    val exchangeNames: String, // e.g. "MEXC -> Binance"
    val buyExchange: String,   // e.g. "MEXC Spot"
    val sellExchange: String,  // e.g. "Binance Spot"
    val pair: String,          // e.g. "BTC/USDT"
    val symbol: String,        // e.g. "BTC"
    val entryTime: Long,       // Entry timestamp in milliseconds
    val exitTime: Long,        // Exit timestamp in milliseconds
    val entryPrice: Double,    // Buy execution price
    val exitPrice: Double,     // Sell execution price
    val feesIncurred: Double,  // Total fees (taker fees, exchange fees, rebalance costs) in USD
    val slippage: Double,      // Slippage cost in USD
    val slippagePct: Double = 0.0, // Slippage percentage
    val profitLoss: Double,    // Net Profit/Loss in USD
    val profitLossPct: Double = 0.0, // Net Profit/Loss percentage
    val tradeSizeUsd: Double = 0.0,  // Order size in USD
    val quantity: Double = 0.0,      // Asset quantity traded
    val grossSpreadPct: Double = 0.0,// Gross price spread percentage before fees
    val isWin: Boolean = profitLoss > 0.0,
    val environment: String = "DEMO",// "DEMO" or "LIVE"
    val executionLatencyMs: Long = 20L,
    val orderHash: String = "",
    val notes: String = ""
)
