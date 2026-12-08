package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trade_journals")
data class TradeJournalEntity(
    @PrimaryKey
    val id: String,
    val symbol: String, // e.g. "BTC/USDT", "ETH/USDT", "SOL/USDC", "ARB/USDC"
    val side: String, // "LONG", "SHORT", "BUY", "SELL"
    val orderStatus: String, // "OPEN", "CLOSED", "TAKE_PROFIT", "STOPPED_OUT"
    val entryPrice: Double,
    val exitPrice: Double = 0.0,
    val quantity: Double,
    val leverage: Int = 1,
    val pnlUsd: Double = 0.0,
    val pnlPct: Double = 0.0,
    val feeUsd: Double = 0.0,
    val strategyTag: String = "Arkham Smart Money", // e.g. "Smart Money Follow", "Flash Arb", "Breakout", "MEV Snipe", "DCA Rebalance"
    val emotionTag: String = "Disciplined", // "Disciplined", "FOMO", "Revenge", "Patient", "Calculated Risk"
    val journalNotes: String = "",
    val dexOrExchange: String = "Uniswap V3", // "Uniswap V3", "Binance", "Raydium", "Hyperliquid", "Aave V3"
    val openTimestamp: Long = System.currentTimeMillis(),
    val closeTimestamp: Long? = null,
    val txHash: String? = null
)
