package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class CexExchange(
    val id: String,
    val displayName: String,
    val shortName: String,
    val defaultTakerFeePct: Double,
    val defaultMakerFeePct: Double,
    val apiBaseUrl: String,
    val brandColorHex: Long
) {
    BINANCE(
        id = "binance",
        displayName = "Binance Spot",
        shortName = "Binance",
        defaultTakerFeePct = 0.075,
        defaultMakerFeePct = 0.020,
        apiBaseUrl = "https://api.binance.com/api/v3",
        brandColorHex = 0xFFF3BA2F
    ),
    BINGX(
        id = "bingx",
        displayName = "BingX Spot",
        shortName = "BingX",
        defaultTakerFeePct = 0.100,
        defaultMakerFeePct = 0.045,
        apiBaseUrl = "https://open-api.bingx.com/openApi/spot/v1",
        brandColorHex = 0xFF2A60F2
    ),
    KUCOIN(
        id = "kucoin",
        displayName = "KuCoin Spot",
        shortName = "KuCoin",
        defaultTakerFeePct = 0.080,
        defaultMakerFeePct = 0.050,
        apiBaseUrl = "https://api.kucoin.com/api/v1",
        brandColorHex = 0xFF0093DD
    ),
    BYBIT(
        id = "bybit",
        displayName = "Bybit Spot",
        shortName = "Bybit",
        defaultTakerFeePct = 0.060,
        defaultMakerFeePct = 0.020,
        apiBaseUrl = "https://api.bybit.com/v5/market",
        brandColorHex = 0xFFF7A600
    ),
    MEXC(
        id = "mexc",
        displayName = "MEXC Spot",
        shortName = "MEXC",
        defaultTakerFeePct = 0.050,
        defaultMakerFeePct = 0.000,
        apiBaseUrl = "https://api.mexc.com/api/v3",
        brandColorHex = 0xFF00B897
    )
}

enum class CexEnvironment(val label: String, val badgeColor: Color) {
    DEMO("Demo / Testnet", Color(0xFFFFB703)),
    LIVE("Live / Production", Color(0xFF10B981))
}

data class CexCredential(
    val exchange: CexExchange,
    val environment: CexEnvironment,
    val apiKey: String,
    val apiSecret: String,
    val passphrase: String = "",
    val isConnected: Boolean = true,
    val latencyMs: Long = 24,
    val usdtBalance: Double = 10000.0,
    val lastSyncedTimestamp: Long = System.currentTimeMillis(),
    val hasSpotTradingPermission: Boolean = true,
    val isIpWhitelisted: Boolean = true
)

data class CexExchangeQuote(
    val exchange: CexExchange,
    val bidPrice: Double,
    val askPrice: Double,
    val lastPrice: Double,
    val volume24hUsd: Double,
    val slippagePct: Double, // Estimated slippage based on trade size
    val orderBookDepthUsd: Double,
    val latencyMs: Long,
    val isCheapestBuy: Boolean = false,
    val isHighestSell: Boolean = false
)

data class CexArbitrageOpportunity(
    val id: String,
    val symbol: String, // e.g. "BTC/USDT", "ETH/USDT", "SOL/USDT"
    val baseAsset: String,
    val quoteAsset: String = "USDT",
    val category: String = "Layer 1", // "Layer 1", "DeFi", "Memes", "AI"
    val quotes: Map<CexExchange, CexExchangeQuote>,
    val buyExchange: CexExchange,
    val buyPrice: Double, // Lowest ask price
    val sellExchange: CexExchange,
    val sellPrice: Double, // Highest bid price
    val grossSpreadUsd: Double,
    val grossSpreadPct: Double,
    val buySlippagePct: Double,
    val sellSlippagePct: Double,
    val totalSlippagePct: Double,
    val totalTakerFeesPct: Double,
    val netProfitPct: Double,
    val netProfitUsdFor10k: Double,
    val isProfitable: Boolean,
    val recommendedRoute: String,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)

data class CexArbitrageExecutionResult(
    val orderId: String,
    val symbol: String,
    val buyExchange: CexExchange,
    val sellExchange: CexExchange,
    val buyPrice: Double,
    val sellPrice: Double,
    val tradeSizeUsd: Double,
    val netProfitUsd: Double,
    val netProfitPct: Double,
    val totalFeesUsd: Double,
    val totalSlippageUsd: Double,
    val executionLatencyMs: Long,
    val environment: CexEnvironment,
    val isSuccess: Boolean,
    val message: String
)

data class CexExchangeBalance(
    val exchange: CexExchange,
    val openingBalanceUsdt: Double,
    val currentBalanceUsdt: Double,
    val pnlUsdt: Double = currentBalanceUsdt - openingBalanceUsdt,
    val pnlPct: Double = if (openingBalanceUsdt > 0) ((currentBalanceUsdt - openingBalanceUsdt) / openingBalanceUsdt) * 100.0 else 0.0,
    val takerFeeRatePct: Double = exchange.defaultTakerFeePct,
    val makerFeeRatePct: Double = exchange.defaultMakerFeePct,
    val tradesCount: Int = 0
)

data class CexFeesBreakdown(
    val totalTakerFeesUsd: Double,
    val totalSlippageCostUsd: Double,
    val totalNetworkRebalanceFeesUsd: Double,
    val grossProfitUsd: Double,
    val netProfitUsd: Double,
    val totalFeesAndCostsUsd: Double = totalTakerFeesUsd + totalSlippageCostUsd + totalNetworkRebalanceFeesUsd
)

data class CexTradeRecord(
    val id: String,
    val timestamp: Long,
    val symbol: String,
    val buyExchange: CexExchange,
    val sellExchange: CexExchange,
    val buyPrice: Double,
    val sellPrice: Double,
    val quantity: Double,
    val tradeSizeUsd: Double,
    val grossSpreadPct: Double,
    val takerFeeUsd: Double,
    val slippageUsd: Double,
    val networkFeeUsd: Double,
    val totalFeesUsd: Double,
    val netProfitUsd: Double,
    val netProfitPct: Double,
    val isWin: Boolean = netProfitUsd > 0.0,
    val environment: CexEnvironment = CexEnvironment.DEMO,
    val executionLatencyMs: Long = 22L,
    val orderHash: String = "",
    val notes: String = ""
)

data class CexBalanceSheet(
    val daysRunning: Int = 14,
    val startDateTimestamp: Long = System.currentTimeMillis() - (14L * 86400000L),
    val initialCapitalUsdt: Double = 90500.0,
    val currentNavUsdt: Double = 92240.50,
    val totalNetPnlUsdt: Double = 1740.50,
    val totalNetYieldPct: Double = 1.92,
    val totalTradesCount: Int = 88,
    val winCount: Int = 87,
    val lossCount: Int = 1,
    val winRatePct: Double = 98.86,
    val profitFactor: Double = 14.8,
    val exchangeBalances: List<CexExchangeBalance> = emptyList(),
    val feesBreakdown: CexFeesBreakdown = CexFeesBreakdown(
        totalTakerFeesUsd = 148.60,
        totalSlippageCostUsd = 84.20,
        totalNetworkRebalanceFeesUsd = 18.50,
        grossProfitUsd = 1991.80,
        netProfitUsd = 1740.50
    )
)

