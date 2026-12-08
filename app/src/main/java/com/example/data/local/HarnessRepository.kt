package com.example.data.local

import kotlinx.coroutines.flow.Flow

class HarnessRepository(
    private val dao: HarnessDao,
    private val tradingSignalDao: TradingSignalDao,
    private val jevDecisionLogDao: JevDecisionLogDao,
    private val apiBindingDao: ApiBindingDao,
    private val tradeJournalDao: TradeJournalDao,
    private val userProfileDao: UserProfileDao,
    private val tradeHistoryDao: TradeHistoryDao
) {
    // Audit logs & Rules
    val allAuditLogs: Flow<List<HarnessAuditLog>> = dao.getAllAuditLogs()
    val allRules: Flow<List<HarnessRule>> = dao.getAllRules()

    fun getLogsByCategory(category: String): Flow<List<HarnessAuditLog>> = dao.getAuditLogsByCategory(category)

    suspend fun logExecution(log: HarnessAuditLog): Long = dao.insertAuditLog(log)

    suspend fun clearLogs() = dao.clearAllAuditLogs()

    suspend fun deleteLog(id: Int) = dao.deleteAuditLog(id)

    suspend fun insertRule(rule: HarnessRule): Long = dao.insertRule(rule)

    suspend fun updateRule(rule: HarnessRule) = dao.updateRule(rule)

    suspend fun deleteRule(id: Int) = dao.deleteRule(id)

    // JEV Trading Signals Persistence (Room DB)
    val allTradingSignals: Flow<List<TradingSignalEntity>> = tradingSignalDao.getAllTradingSignals()

    fun getSignalsByDecision(decision: String): Flow<List<TradingSignalEntity>> =
        tradingSignalDao.getSignalsByDecision(decision)

    suspend fun persistTradingSignal(signal: TradingSignalEntity): Long =
        tradingSignalDao.insertSignal(signal)

    suspend fun clearTradingSignals() =
        tradingSignalDao.clearAllSignals()

    // JEV Historical Decision Logs Persistence (Room DB)
    val allDecisionLogs: Flow<List<JevDecisionLogEntity>> = jevDecisionLogDao.getAllDecisionLogs()

    val haltedThreatLogs: Flow<List<JevDecisionLogEntity>> = jevDecisionLogDao.getHaltedThreatLogs()

    fun getDecisionLogsByCategory(category: String): Flow<List<JevDecisionLogEntity>> =
        jevDecisionLogDao.getDecisionLogsByCategory(category)

    suspend fun persistDecisionLog(log: JevDecisionLogEntity): Long =
        jevDecisionLogDao.insertDecisionLog(log)

    suspend fun clearDecisionLogs() =
        jevDecisionLogDao.clearAllDecisionLogs()

    // --- API Bindings (Nansen, Arkham, JEV, Wallets, Alchemy, Database, etc.) ---
    val allApiBindings: Flow<List<ApiBindingEntity>> = apiBindingDao.getAllBindings()
    val boundCount: Flow<Int> = apiBindingDao.getBoundCount()

    suspend fun saveApiBinding(binding: ApiBindingEntity) = apiBindingDao.insertBinding(binding)
    suspend fun deleteApiBinding(id: String) = apiBindingDao.deleteBinding(id)
    suspend fun getBindingById(id: String): ApiBindingEntity? = apiBindingDao.getBindingById(id)

    suspend fun seedDefaultBindingsIfEmpty() {
        val initialBindings = listOf(
            ApiBindingEntity(
                id = "jev",
                serviceName = "JEV Reasoning Core Engine",
                serviceCategory = "ENGINE",
                apiKeyOrEndpoint = "https://api.jev.ai/v1/subsecond-engine",
                secondaryConfig = "Model: jev-latest (SLA: <50ms)",
                isBound = true,
                connectionStatus = "CONNECTED",
                latencyMs = 24,
                lastCheckedTimestamp = System.currentTimeMillis(),
                notes = "Primary ultra-low latency heuristic and safety gating cluster.",
                docsUrl = "https://docs.jev.ai"
            ),
            ApiBindingEntity(
                id = "nansen",
                serviceName = "Nansen Smart Money & Token God",
                serviceCategory = "AI_ANALYTICS",
                apiKeyOrEndpoint = "nan_live_sec_8849b20f3",
                secondaryConfig = "Endpoint: https://api.nansen.ai/v2/smart-money",
                isBound = true,
                connectionStatus = "CONNECTED",
                latencyMs = 62,
                lastCheckedTimestamp = System.currentTimeMillis(),
                notes = "Real-time wallet entity classification and DEX smart money net-flow tracking.",
                docsUrl = "https://docs.nansen.ai"
            ),
            ApiBindingEntity(
                id = "arkham",
                serviceName = "Arkham Intelligence Entity Intel",
                serviceCategory = "AI_ANALYTICS",
                apiKeyOrEndpoint = "ark_live_9941a87b",
                secondaryConfig = "Stream: /api/v1/alerts/wintermute-jump-whales",
                isBound = true,
                connectionStatus = "CONNECTED",
                latencyMs = 45,
                lastCheckedTimestamp = System.currentTimeMillis(),
                notes = "On-chain deanonymization, market-maker accumulation alarms and CEX-to-DEX fund flows.",
                docsUrl = "https://intel.arkhamintelligence.com"
            ),
            ApiBindingEntity(
                id = "alchemy",
                serviceName = "Alchemy Supernode RPC",
                serviceCategory = "RPC_NODE",
                apiKeyOrEndpoint = "https://arb-mainnet.g.alchemy.com/v2/alc_demo_arb_982",
                secondaryConfig = "Chains: Arbitrum One, Base, Ethereum Mainnet",
                isBound = true,
                connectionStatus = "CONNECTED",
                latencyMs = 18,
                lastCheckedTimestamp = System.currentTimeMillis(),
                notes = "Sub-block gas price estimator and high-throughput mempool inspection node.",
                docsUrl = "https://www.alchemy.com"
            ),
            ApiBindingEntity(
                id = "wallet_evm",
                serviceName = "Web3 EVM Wallet (Arbitrum / Base / Eth)",
                serviceCategory = "WALLET",
                apiKeyOrEndpoint = "0x71C8364426b3C5239eFf4F60706F0b72B70e392B",
                secondaryConfig = "Custody: Non-Custodial Multi-Sig / Hardware Bound",
                isBound = true,
                connectionStatus = "CONNECTED",
                latencyMs = 12,
                lastCheckedTimestamp = System.currentTimeMillis(),
                notes = "Active execution vault for Flash Loans and DEX arbitrage swaps.",
                docsUrl = "https://arbitrum.io"
            ),
            ApiBindingEntity(
                id = "wallet_sol",
                serviceName = "Solana DeFi Wallet (Raydium / Jupiter)",
                serviceCategory = "WALLET",
                apiKeyOrEndpoint = "7XwK1P5q9G6Zt7Ym4B3c2D1e0F8a9B7c6D5e4F3a2B1c",
                secondaryConfig = "Cluster: Solana Mainnet-Beta via Jito MEV",
                isBound = true,
                connectionStatus = "CONNECTED",
                latencyMs = 31,
                lastCheckedTimestamp = System.currentTimeMillis(),
                notes = "Dedicated high-speed swap account with Jito tip protection.",
                docsUrl = "https://jito.wtf"
            ),
            ApiBindingEntity(
                id = "database_sync",
                serviceName = "Database (Local Room + Remote Sync)",
                serviceCategory = "DATABASE",
                apiKeyOrEndpoint = "postgresql://quant:vault_key@db.jev.internal:5432/trader_db",
                secondaryConfig = "Local Engine: SQLite Room v3 (Active) | Cloud Sync: 60s",
                isBound = true,
                connectionStatus = "CONNECTED",
                latencyMs = 15,
                lastCheckedTimestamp = System.currentTimeMillis(),
                notes = "Transactional audit log persistence, journal backup, and real-time state sync.",
                docsUrl = "https://developer.android.com/training/data-storage/room"
            ),
            ApiBindingEntity(
                id = "etherscan",
                serviceName = "Etherscan / Arbiscan Explorer API",
                serviceCategory = "SCANNER",
                apiKeyOrEndpoint = "ETHERSCAN_API_PRO_9241",
                secondaryConfig = "Verified Contract ABI & Bytecode Verification",
                isBound = true,
                connectionStatus = "CONNECTED",
                latencyMs = 54,
                lastCheckedTimestamp = System.currentTimeMillis(),
                notes = "Automated contract bytecode verification and honeypot drain inspection.",
                docsUrl = "https://etherscan.io/apis"
            )
        )
        apiBindingDao.insertAll(initialBindings)
    }

    // --- Trade History & Trading Journals ---
    val allTradeJournals: Flow<List<TradeJournalEntity>> = tradeJournalDao.getAllTrades()
    val openTradeJournals: Flow<List<TradeJournalEntity>> = tradeJournalDao.getOpenTrades()

    suspend fun saveTrade(trade: TradeJournalEntity) = tradeJournalDao.insertTrade(trade)
    suspend fun updateTrade(trade: TradeJournalEntity) = tradeJournalDao.updateTrade(trade)
    suspend fun deleteTrade(id: String) = tradeJournalDao.deleteTrade(id)
    suspend fun clearAllTrades() = tradeJournalDao.clearAllTrades()

    suspend fun seedDefaultTradesIfEmpty() {
        val now = System.currentTimeMillis()
        val defaultTrades = listOf(
            TradeJournalEntity(
                id = "TRD-8841",
                symbol = "BTC/USDT",
                side = "LONG",
                orderStatus = "CLOSED",
                entryPrice = 82450.0,
                exitPrice = 84120.0,
                quantity = 1.25,
                leverage = 3,
                pnlUsd = 2087.50,
                pnlPct = 6.07,
                feeUsd = 14.20,
                strategyTag = "Arkham Smart Money Inflow",
                emotionTag = "Disciplined",
                journalNotes = "Wintermute & Galaxy Digital wallet clustering showed continuous 500+ BTC withdrawals from Binance to cold storage. Opened 3x long on 15m breakout; hit Take-Profit 2 cleanly.",
                dexOrExchange = "Hyperliquid",
                openTimestamp = now - 86400000L * 2,
                closeTimestamp = now - 86400000L,
                txHash = "0x89f4b3...c91a"
            ),
            TradeJournalEntity(
                id = "TRD-8842",
                symbol = "SOL/USDC",
                side = "LONG",
                orderStatus = "CLOSED",
                entryPrice = 114.20,
                exitPrice = 121.80,
                quantity = 85.0,
                leverage = 5,
                pnlUsd = 646.00,
                pnlPct = 33.27,
                feeUsd = 6.80,
                strategyTag = "Breakout Momentum",
                emotionTag = "Calculated Risk",
                journalNotes = "Raydium DEX fee volume spiked 3x; Jev regime classifier indicated Accumulation with 92% confidence. Followed momentum swing.",
                dexOrExchange = "Raydium",
                openTimestamp = now - 86400000L,
                closeTimestamp = now - 3600000L * 5,
                txHash = "5Kq...J9z1"
            ),
            TradeJournalEntity(
                id = "TRD-8843",
                symbol = "ARB/USDC",
                side = "LONG",
                orderStatus = "CLOSED",
                entryPrice = 0.582,
                exitPrice = 0.571,
                quantity = 8000.0,
                leverage = 2,
                pnlUsd = -88.00,
                pnlPct = -3.78,
                feeUsd = 3.10,
                strategyTag = "Flash Arbitrage",
                emotionTag = "Disciplined",
                journalNotes = "Cut loss promptly when Arbitrum sequencer latency jumped during high volatility. Hard stop-loss protected capital as designed.",
                dexOrExchange = "Uniswap V3",
                openTimestamp = now - 3600000L * 18,
                closeTimestamp = now - 3600000L * 15,
                txHash = "0x44d1...88b2"
            ),
            TradeJournalEntity(
                id = "TRD-8844",
                symbol = "ETH/USDT",
                side = "LONG",
                orderStatus = "OPEN",
                entryPrice = 2670.0,
                exitPrice = 2690.0,
                quantity = 3.5,
                leverage = 4,
                pnlUsd = 70.00,
                pnlPct = 2.99,
                feeUsd = 8.50,
                strategyTag = "Aave Flash Loan Arb",
                emotionTag = "Patient",
                journalNotes = "Aave V3 borrow spread opened on Arbitrum vs Uniswap. Currently holding open leg with trailing stop set at entry +0.8%.",
                dexOrExchange = "Aave V3",
                openTimestamp = now - 3600000L * 2,
                closeTimestamp = null,
                txHash = "0x77c2...11d0"
            )
        )
        tradeJournalDao.insertAll(defaultTrades)
    }

    // --- User Profile & Authentication ---
    val userProfile: Flow<UserProfileEntity?> = userProfileDao.getUserProfile()

    suspend fun saveUserProfile(profile: UserProfileEntity) = userProfileDao.insertOrUpdateProfile(profile)
    suspend fun logoutUser() = userProfileDao.logoutUser()

    suspend fun seedDefaultProfileIfEmpty() {
        val initialProfile = UserProfileEntity(
            id = "primary_trader",
            username = "Satoshi_Quant",
            email = "quant.trader@jev.network",
            accountTier = "Pro Trader",
            riskTolerance = "Moderate",
            targetMonthlyReturnPct = 25.0,
            preferredCurrency = "USD",
            boundEvmAddress = "0x71C8364426b3C5239eFf4F60706F0b72B70e392B",
            boundSolanaAddress = "7XwK1P5q9G6Zt7Ym4B3c2D1e0F8a9B7c6D5e4F3a2B1c",
            isLoggedIn = true,
            sessionToken = "sess_jev_alpha_9942",
            lastLoginTimestamp = System.currentTimeMillis(),
            maxDrawdownLimitPct = 5.0,
            isTwoFactorEnabled = true
        )
        userProfileDao.insertOrUpdateProfile(initialProfile)
    }

    // --- Room Database: Trade History (Arbitrage Trade Logs & Journal) ---
    val allTradeHistories: Flow<List<TradeHistoryEntity>> = tradeHistoryDao.getAllTrades()
    val winningTradeHistories: Flow<List<TradeHistoryEntity>> = tradeHistoryDao.getWinningTrades()
    val losingTradeHistories: Flow<List<TradeHistoryEntity>> = tradeHistoryDao.getLosingTrades()
    val tradeHistoryCount: Flow<Int> = tradeHistoryDao.getTradeCount()
    val totalTradeProfitLoss: Flow<Double?> = tradeHistoryDao.getTotalProfitLoss()

    suspend fun saveTradeHistory(trade: TradeHistoryEntity) = tradeHistoryDao.insertTrade(trade)
    suspend fun deleteTradeHistory(id: String) = tradeHistoryDao.deleteTradeById(id)
    suspend fun clearTradeHistories() = tradeHistoryDao.clearAllTrades()

    suspend fun seedDefaultTradeHistoriesIfEmpty() {
        val now = System.currentTimeMillis()
        val oneHour = 3600000L
        val oneDay = 86400000L

        val initialHistories = listOf(
            TradeHistoryEntity(
                id = "CEX-TRD-9041",
                exchangeNames = "MEXC Spot -> Binance Spot",
                buyExchange = "MEXC Spot",
                sellExchange = "Binance Spot",
                pair = "BTC/USDT",
                symbol = "BTC",
                entryTime = now - (oneHour * 2),
                exitTime = now - (oneHour * 2) + 21,
                entryPrice = 83640.0,
                exitPrice = 83980.0,
                feesIncurred = 14.05,
                slippage = 5.20,
                slippagePct = 0.05,
                profitLoss = 21.55,
                profitLossPct = 0.215,
                tradeSizeUsd = 10036.80,
                quantity = 0.12,
                grossSpreadPct = 0.406,
                isWin = true,
                environment = "LIVE",
                executionLatencyMs = 21,
                orderHash = "0x8fa1...9bc4",
                notes = "Simultaneous Spot execution: MEXC lowest ask vs Binance deep bid. Slipped 0.05%."
            ),
            TradeHistoryEntity(
                id = "CEX-TRD-9040",
                exchangeNames = "KuCoin Spot -> Bybit Spot",
                buyExchange = "KuCoin Spot",
                sellExchange = "Bybit Spot",
                pair = "ETH/USDT",
                symbol = "ETH",
                entryTime = now - (oneHour * 5),
                exitTime = now - (oneHour * 5) + 24,
                entryPrice = 2682.40,
                exitPrice = 2694.10,
                feesIncurred = 15.47,
                slippage = 6.40,
                slippagePct = 0.06,
                profitLoss = 21.65,
                profitLossPct = 0.217,
                tradeSizeUsd = 9978.50,
                quantity = 3.72,
                grossSpreadPct = 0.436,
                isWin = true,
                environment = "LIVE",
                executionLatencyMs = 24,
                orderHash = "0x44c2...120a",
                notes = "Bybit taker liquidity swept into KuCoin retail sell wall."
            ),
            TradeHistoryEntity(
                id = "CEX-TRD-9039",
                exchangeNames = "BingX Spot -> Binance Spot",
                buyExchange = "BingX Spot",
                sellExchange = "Binance Spot",
                pair = "SOL/USDT",
                symbol = "SOL",
                entryTime = now - (oneHour * 11),
                exitTime = now - (oneHour * 11) + 28,
                entryPrice = 119.40,
                exitPrice = 120.25,
                feesIncurred = 19.45,
                slippage = 9.80,
                slippagePct = 0.10,
                profitLoss = 41.74,
                profitLossPct = 0.419,
                tradeSizeUsd = 9969.90,
                quantity = 83.5,
                grossSpreadPct = 0.712,
                isWin = true,
                environment = "DEMO",
                executionLatencyMs = 28,
                orderHash = "0x77e1...99bb",
                notes = "BingX spot lag captured. Net +0.42% clean arb."
            ),
            TradeHistoryEntity(
                id = "CEX-TRD-9038",
                exchangeNames = "MEXC Spot -> Bybit Spot",
                buyExchange = "MEXC Spot",
                sellExchange = "Bybit Spot",
                pair = "SUI/USDT",
                symbol = "SUI",
                entryTime = now - (oneDay * 1),
                exitTime = now - (oneDay * 1) + 19,
                entryPrice = 1.092,
                exitPrice = 1.099,
                feesIncurred = 12.19,
                slippage = 7.50,
                slippagePct = 0.08,
                profitLoss = 44.36,
                profitLossPct = 0.444,
                tradeSizeUsd = 9991.80,
                quantity = 9150.0,
                grossSpreadPct = 0.641,
                isWin = true,
                environment = "LIVE",
                executionLatencyMs = 19,
                orderHash = "0xaa81...1109",
                notes = "Sui Foundation network surge created wide order book gap."
            ),
            TradeHistoryEntity(
                id = "CEX-TRD-9036",
                exchangeNames = "BingX Spot -> MEXC Spot",
                buyExchange = "BingX Spot",
                sellExchange = "MEXC Spot",
                pair = "PEPE/USDT",
                symbol = "PEPE",
                entryTime = now - (oneDay * 3),
                exitTime = now - (oneDay * 3) + 39,
                entryPrice = 0.00000441,
                exitPrice = 0.00000442,
                feesIncurred = 16.50,
                slippage = 12.50,
                slippagePct = 0.125,
                profitLoss = -6.30,
                profitLossPct = -0.063,
                tradeSizeUsd = 10000.00,
                quantity = 2267573696.0,
                grossSpreadPct = 0.227,
                isWin = false,
                environment = "DEMO",
                executionLatencyMs = 39,
                orderHash = "0xcc99...7710",
                notes = "Loss: Volatility shifted mid-flight; taker slippage exceeded thin gross spread. Stopped out safely."
            )
        )
        tradeHistoryDao.insertAll(initialHistories)
    }
}
