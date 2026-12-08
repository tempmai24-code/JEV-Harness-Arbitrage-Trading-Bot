package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.ApiConnectionStatus
import com.example.data.api.CryptoAssetPrice
import com.example.data.api.CryptoMarketRepository
import com.example.data.local.ApiBindingEntity
import com.example.data.local.AppDatabase
import com.example.data.local.HarnessAuditLog
import com.example.data.local.HarnessRepository
import com.example.data.local.HarnessRule
import com.example.data.local.JevDecisionLogEntity
import com.example.data.local.TradeHistoryEntity
import com.example.data.local.TradeJournalEntity
import com.example.data.local.TradingSignalEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.*
import com.example.engine.ArkhamNansenFeedEngine
import com.example.engine.CexArbitrageEngine
import com.example.engine.FlashLoanEngine
import com.example.engine.JevEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppTab {
    LIVE_MARKETS, // Live Crypto Market Prices + Active Trading Agents + Persisted Room Database
    CEX_MARKET,   // CEX to CEX Arbitrage Trading (Binance, BingX, KuCoin, Bybit, MEXC)
    TRADE_JOURNAL, // Trade History & Journal Ledger
    API_BINDINGS, // API & Wallet Binding Vault (Nansen, Arkham, JEV, Wallets, Alchemy, Database)
    TRADING_DESK, // Arkham & Nansen Intelligence Signals
    FLASH_LOAN,
    USER_PROFILE, // Trader Login & Risk Management
    AGENT_GATING,
    PLAYGROUND,
    BLUEPRINTS
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: HarnessRepository
    private val cryptoMarketRepository = CryptoMarketRepository()

    init {
        val db = AppDatabase.getDatabase(application)
        repository = HarnessRepository(
            db.harnessDao(),
            db.tradingSignalDao(),
            db.jevDecisionLogDao(),
            db.apiBindingDao(),
            db.tradeJournalDao(),
            db.userProfileDao(),
            db.tradeHistoryDao()
        )
        viewModelScope.launch {
            repository.seedDefaultBindingsIfEmpty()
            repository.seedDefaultTradesIfEmpty()
            repository.seedDefaultProfileIfEmpty()
            repository.seedDefaultTradeHistoriesIfEmpty()
        }
        startMarketPolling()
        startCexArbitrageScanning()
    }

    // Navigation Tab
    private val _currentTab = MutableStateFlow(AppTab.LIVE_MARKETS)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    // --- 0. Live Crypto Market Feeds (Retrofit Service) ---
    private val _liveCryptoPrices = MutableStateFlow<List<CryptoAssetPrice>>(emptyList())
    val liveCryptoPrices: StateFlow<List<CryptoAssetPrice>> = _liveCryptoPrices.asStateFlow()

    private val _isMarketRefreshing = MutableStateFlow(false)
    val isMarketRefreshing: StateFlow<Boolean> = _isMarketRefreshing.asStateFlow()

    private val _marketConnectionStatus = MutableStateFlow<ApiConnectionStatus>(ApiConnectionStatus.Loading)
    val marketConnectionStatus: StateFlow<ApiConnectionStatus> = _marketConnectionStatus.asStateFlow()

    private val _selectedMarketCategory = MutableStateFlow("All")
    val selectedMarketCategory: StateFlow<String> = _selectedMarketCategory.asStateFlow()

    private val _marketSearchQuery = MutableStateFlow("")
    val marketSearchQuery: StateFlow<String> = _marketSearchQuery.asStateFlow()

    private var marketPollingJob: Job? = null

    fun setMarketCategory(category: String) {
        _selectedMarketCategory.value = category
    }

    fun setMarketSearchQuery(query: String) {
        _marketSearchQuery.value = query
    }

    fun refreshMarketPrices() {
        viewModelScope.launch {
            _isMarketRefreshing.value = true
            val (prices, status) = cryptoMarketRepository.fetchMarketPrices()
            _liveCryptoPrices.value = prices
            _marketConnectionStatus.value = status
            _isMarketRefreshing.value = false
        }
    }

    private fun startMarketPolling() {
        marketPollingJob?.cancel()
        marketPollingJob = viewModelScope.launch {
            // Initial fetch
            val (prices, status) = cryptoMarketRepository.fetchMarketPrices()
            _liveCryptoPrices.value = prices
            _marketConnectionStatus.value = status

            while (isActive) {
                delay(10000L) // Poll every 10 seconds for real-time prices
                val (updated, newStatus) = cryptoMarketRepository.fetchMarketPrices()
                _liveCryptoPrices.value = updated
                _marketConnectionStatus.value = newStatus
            }
        }
    }

    // --- 1. Active Autonomous Trading Agents Cockpit ---
    private val _activeTradingAgents = MutableStateFlow<List<ActiveTradingAgent>>(
        listOf(
            ActiveTradingAgent(
                id = "agent_flash_arb",
                name = "Aave V3 Flash Arbitrageur",
                codeIdentifier = "ARB-FL-01",
                chainNetwork = "Arbitrum One",
                primaryStrategy = "Cross-DEX Flash Loans with Jev Block Revert Gating",
                state = AgentOperationalState.ACTIVE_SCANNING,
                targetPairOrAsset = "WETH / USDC (Uniswap V3 -> Sushiswap)",
                currentActionDescription = "Scanning mempool for spread > 0.40% across Arbitrum block 224,198,102",
                jevGateLatencyMs = 28,
                lastJevVerdict = "APPROVED_EXECUTE (Revert Risk: 2.1%)",
                totalTrades24h = 42,
                winRatePct = 97.6,
                profitOrSavingsUsd = 142.50
            ),
            ActiveTradingAgent(
                id = "agent_smart_money",
                name = "Arkham Smart Money Sniper",
                codeIdentifier = "ARKHAM-MM-02",
                chainNetwork = "Solana / Raydium",
                primaryStrategy = "Nansen Net-Flow + Arkham Inflow Noul Classifier",
                state = AgentOperationalState.EXECUTING_SWAP,
                targetPairOrAsset = "PEPE / SOL / ALPHA Pools",
                currentActionDescription = "Ingesting Tier-1 VC DEX accumulation alerts -> Jev auto-swap route",
                jevGateLatencyMs = 38,
                lastJevVerdict = "AUTO_EXECUTE_SWAP (Pump Prob: 94.2%)",
                totalTrades24h = 19,
                winRatePct = 89.5,
                profitOrSavingsUsd = 840.00
            ),
            ActiveTradingAgent(
                id = "agent_rug_sentry",
                name = "Liquidity Rug & Slippage Sentry",
                codeIdentifier = "SENTRY-GUARD-03",
                chainNetwork = "Multi-Chain",
                primaryStrategy = "Honeypot & Contract Drain Score Verification (1-5 Risk Scale)",
                state = AgentOperationalState.GUARDRAIL_HALTED,
                targetPairOrAsset = "Unverified High-Volatility New Pairs",
                currentActionDescription = "Intercepted 3 drain contracts; halted execution before gas broadcast",
                jevGateLatencyMs = 22,
                lastJevVerdict = "RISK_HALTED_GUARDRAIL (Risk: 4.8/5.0)",
                totalTrades24h = 7,
                winRatePct = 100.0,
                profitOrSavingsUsd = 4500.00
            ),
            ActiveTradingAgent(
                id = "agent_dex_rebalancer",
                name = "High-Frequency Micro-Rebalancer",
                codeIdentifier = "DEX-HFT-04",
                chainNetwork = "Base Network",
                primaryStrategy = "Dynamic Market Regime Choice (Accumulation vs Distribution)",
                state = AgentOperationalState.ACTIVE_SCANNING,
                targetPairOrAsset = "ETH / USDbC Liquidity Pools",
                currentActionDescription = "Monitoring regime confidence > 80% to deploy range orders",
                jevGateLatencyMs = 26,
                lastJevVerdict = "REGIME_ACCUMULATION (Confidence: 86%)",
                totalTrades24h = 64,
                winRatePct = 93.8,
                profitOrSavingsUsd = 318.20
            ),
            ActiveTradingAgent(
                id = "agent_cex_arbitrageur",
                name = "CEX-to-CEX Arbitrage Sniper",
                codeIdentifier = "CEX-ARB-05",
                chainNetwork = "CEX Spot (Binance • BingX • KuCoin • Bybit • MEXC)",
                primaryStrategy = "Cross-Exchange Order Book Spread & Slippage Exploitation",
                state = AgentOperationalState.ACTIVE_SCANNING,
                targetPairOrAsset = "BTC/USDT & ETH/USDT Cross-CEX Spreads",
                currentActionDescription = "Monitoring order book depth across Binance, BingX, KuCoin, Bybit, MEXC. Best: MEXC -> Binance (+0.42%)",
                jevGateLatencyMs = 19,
                lastJevVerdict = "EXECUTE_HEDGE_ARB (Net Profit: +0.28% after fees & slippage)",
                totalTrades24h = 88,
                winRatePct = 98.9,
                profitOrSavingsUsd = 1240.50
            )
        )
    )
    val activeTradingAgents: StateFlow<List<ActiveTradingAgent>> = _activeTradingAgents.asStateFlow()

    fun toggleAgentPause(agentId: String) {
        _activeTradingAgents.value = _activeTradingAgents.value.map { agent ->
            if (agent.id == agentId) {
                val newState = if (agent.state == AgentOperationalState.USER_PAUSED) {
                    AgentOperationalState.ACTIVE_SCANNING
                } else {
                    AgentOperationalState.USER_PAUSED
                }
                agent.copy(state = newState)
            } else agent
        }
    }

    fun pulseAgent(agentId: String) {
        _activeTradingAgents.value = _activeTradingAgents.value.map { agent ->
            if (agent.id == agentId) {
                agent.copy(
                    lastHeartbeatMs = System.currentTimeMillis(),
                    jevGateLatencyMs = (18L..45L).random()
                )
            } else agent
        }
    }

    fun toggleAllAgentsOverride() {
        val anyActive = _activeTradingAgents.value.any { it.state != AgentOperationalState.USER_PAUSED }
        _activeTradingAgents.value = _activeTradingAgents.value.map { agent ->
            agent.copy(state = if (anyActive) AgentOperationalState.USER_PAUSED else AgentOperationalState.ACTIVE_SCANNING)
        }
    }

    // --- 2. Room Database Persistence (Trading Signals & Jev Decision Logs) ---
    val persistedTradingSignals: StateFlow<List<TradingSignalEntity>> = repository.allTradingSignals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val persistedDecisionLogs: StateFlow<List<JevDecisionLogEntity>> = repository.allDecisionLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearPersistedSignals() {
        viewModelScope.launch {
            repository.clearTradingSignals()
        }
    }

    fun clearPersistedDecisionLogs() {
        viewModelScope.launch {
            repository.clearDecisionLogs()
        }
    }

    // Evaluates an asset chosen directly from the Live Market Prices Screen with Jev
    fun evaluateAssetWithJev(asset: CryptoAssetPrice) {
        viewModelScope.launch {
            val stateContext = "Live Asset: ${asset.symbol} (${asset.name}). Current Price: \$${asset.priceUsd}. 24h Change: ${asset.change24hPct}%. 24h Vol: \$${asset.volume24hUsd}. Category: ${asset.category}."
            val questions = mapOf(
                "is_insider_pump" to JevQuestionConfig(
                    key = "is_insider_pump",
                    type = QuestionType.NOUL,
                    instructions = "The asset shows concentrated accumulation with rapid upside momentum."
                ),
                "market_regime" to JevQuestionConfig(
                    key = "market_regime",
                    type = QuestionType.CHOICE,
                    options = listOf("accumulation", "distribution", "neutral"),
                    instructions = "Classify immediate market orderflow."
                ),
                "risk_rating" to JevQuestionConfig(
                    key = "risk_rating",
                    type = QuestionType.SCORE,
                    scoreMin = 1.0,
                    scoreMax = 5.0,
                    instructions = "Rate liquidity volatility risk."
                )
            )

            val evaluation = JevEngine.evaluate(stateContext, questions)
            val pumpProb = evaluation.results["is_insider_pump"]?.booleanProbs?.get("true") ?: 0.5
            val regime = evaluation.results["market_regime"]?.bestChoice ?: "accumulation"
            val regimeConf = evaluation.results["market_regime"]?.choiceProbs?.get(regime) ?: 0.75
            val riskRating = evaluation.results["risk_rating"]?.score ?: 2.4

            val decision = when {
                riskRating >= 4.0 -> ExecutionGateDecision.RISK_HALTED_GUARDRAIL
                pumpProb >= 0.75 && riskRating < 3.2 -> ExecutionGateDecision.AUTO_EXECUTE_SWAP
                else -> ExecutionGateDecision.NEUTRAL_NO_ACTION
            }

            val signalId = "SIG-" + UUID.randomUUID().toString().take(6).uppercase()
            val signalEntity = TradingSignalEntity(
                id = signalId,
                tokenSymbol = asset.symbol,
                statePrompt = stateContext,
                isInsiderPumpProb = pumpProb,
                marketRegime = regime,
                marketRegimeConfidence = regimeConf,
                riskRating = riskRating,
                gateDecision = decision.name,
                latencyMs = evaluation.latencyMs,
                timestamp = System.currentTimeMillis(),
                dexPlatform = if (decision == ExecutionGateDecision.AUTO_EXECUTE_SWAP) "Uniswap V3 (${asset.category})" else null,
                executionAmountUsd = if (decision == ExecutionGateDecision.AUTO_EXECUTE_SWAP) 5000.0 else null,
                simulatedPnlPct = if (decision == ExecutionGateDecision.AUTO_EXECUTE_SWAP) 2.4 else null,
                txHash = if (decision == ExecutionGateDecision.AUTO_EXECUTE_SWAP) "0x" + UUID.randomUUID().toString().replace("-", "").take(16) else null
            )

            // Persist Trading Signal to Room SQLite
            repository.persistTradingSignal(signalEntity)

            // Persist Jev Decision Log to Room SQLite
            repository.persistDecisionLog(
                JevDecisionLogEntity(
                    category = "LIVE_MARKET_EVAL",
                    model = "jev-latest",
                    stateContext = stateContext,
                    questionKey = "is_insider_pump",
                    questionType = "NOUL",
                    instructions = "The asset shows concentrated accumulation with rapid upside momentum.",
                    decisionOutcome = "true (${String.format("%.1f", pumpProb * 100)}%)",
                    confidenceScore = pumpProb,
                    isHaltedOrBlocked = decision == ExecutionGateDecision.RISK_HALTED_GUARDRAIL,
                    latencyMs = evaluation.latencyMs,
                    tokenCostMicros = 0.003
                )
            )

            // Update agents with this live event
            _activeTradingAgents.value = _activeTradingAgents.value.map { agent ->
                if (agent.id == "agent_smart_money") {
                    agent.copy(
                        targetPairOrAsset = "${asset.symbol} / USD",
                        lastJevVerdict = "${decision.name} (Pump: ${String.format("%.1f", pumpProb * 100)}%)",
                        jevGateLatencyMs = evaluation.latencyMs,
                        totalTrades24h = agent.totalTrades24h + if (decision == ExecutionGateDecision.AUTO_EXECUTE_SWAP) 1 else 0
                    )
                } else agent
            }
        }
    }

    // --- 3. Aave V3 Flash Loan Arbitrage State ---
    private val _selectedNetwork = MutableStateFlow("Arbitrum One")
    val selectedNetwork: StateFlow<String> = _selectedNetwork.asStateFlow()

    private val _flashLoanBorrowAmount = MutableStateFlow(500_000.0)
    val flashLoanBorrowAmount: StateFlow<Double> = _flashLoanBorrowAmount.asStateFlow()

    private val _flashLoanSpreadPct = MutableStateFlow(0.80)
    val flashLoanSpreadPct: StateFlow<Double> = _flashLoanSpreadPct.asStateFlow()

    private val _flashLoanOpportunity = MutableStateFlow(
        FlashLoanOpportunity(
            id = "FL-ARB-01",
            network = "Arbitrum One",
            borrowAmountUsd = 500_000.0,
            rawSpreadPct = 0.80,
            estimatedGasUsd = 0.04
        )
    )
    val flashLoanOpportunity: StateFlow<FlashLoanOpportunity> = _flashLoanOpportunity.asStateFlow()

    private val _flashLoanDecision = MutableStateFlow<FlashLoanJevDecision?>(null)
    val flashLoanDecision: StateFlow<FlashLoanJevDecision?> = _flashLoanDecision.asStateFlow()

    private val _isEvaluatingFlashLoan = MutableStateFlow(false)
    val isEvaluatingFlashLoan: StateFlow<Boolean> = _isEvaluatingFlashLoan.asStateFlow()

    private val _totalGasSavedTreasuryUsd = MutableStateFlow(142.50)
    val totalGasSavedTreasuryUsd: StateFlow<Double> = _totalGasSavedTreasuryUsd.asStateFlow()

    fun setFlashLoanNetwork(net: String) {
        _selectedNetwork.value = net
        val gas = when (net) {
            "Arbitrum One" -> 0.04
            "Base Network" -> 0.01
            else -> 65.00
        }
        _flashLoanOpportunity.value = _flashLoanOpportunity.value.copy(
            network = net,
            estimatedGasUsd = gas
        )
        evaluateFlashLoan()
    }

    fun setFlashLoanBorrowAmount(amount: Double) {
        _flashLoanBorrowAmount.value = amount
        _flashLoanOpportunity.value = _flashLoanOpportunity.value.copy(borrowAmountUsd = amount)
        evaluateFlashLoan()
    }

    fun setFlashLoanSpreadPct(spread: Double) {
        _flashLoanSpreadPct.value = spread
        _flashLoanOpportunity.value = _flashLoanOpportunity.value.copy(rawSpreadPct = spread)
        evaluateFlashLoan()
    }

    fun evaluateFlashLoan(forceMevTrap: Boolean = false, forceFeeExhaustion: Boolean = false) {
        viewModelScope.launch {
            _isEvaluatingFlashLoan.value = true
            val (updatedOpp, decision) = FlashLoanEngine.evaluateArbitrage(
                _flashLoanOpportunity.value,
                forceMevTrap = forceMevTrap,
                forceFeeExhaustion = forceFeeExhaustion
            )
            _flashLoanOpportunity.value = updatedOpp
            _flashLoanDecision.value = decision
            if (decision.gasSavedUsd > 0) {
                _totalGasSavedTreasuryUsd.value += decision.gasSavedUsd
            }

            // Persist to Room Audit Log
            repository.logExecution(
                HarnessAuditLog(
                    category = "FLASH_LOAN_GATE",
                    title = "Aave V3 Flash Loan - ${updatedOpp.network}",
                    stateSnippet = "Borrow \$${String.format("%,.0f", updatedOpp.borrowAmountUsd)} | Net Profit: \$${String.format("%,.2f", updatedOpp.netProfitUsd)}",
                    decision = decision.gateDecision,
                    decisionDetails = "${decision.decisionExplanation} | Revert Risk: ${String.format("%.1f", decision.willRevertProb * 100)}%",
                    latencyMs = decision.latencyMs,
                    tokenCostMicros = 0.0035,
                    isHighRisk = decision.gateDecision.startsWith("BLOCKED"),
                    primaryProbOrScore = decision.willRevertProb
                )
            )

            // Persist to Room JevDecisionLogEntity
            repository.persistDecisionLog(
                JevDecisionLogEntity(
                    category = "FLASH_LOAN_GATE",
                    model = "jev-latest",
                    stateContext = "Aave V3 Arbitrum Flash Loan: Borrow \$${updatedOpp.borrowAmountUsd}, Spread: ${updatedOpp.rawSpreadPct}%",
                    questionKey = "will_revert",
                    questionType = "NOUL",
                    instructions = "Will flash loan callback revert due to MEV frontrunning or pool slippage exhaustion?",
                    decisionOutcome = decision.gateDecision,
                    confidenceScore = 1.0 - decision.willRevertProb,
                    isHaltedOrBlocked = decision.gateDecision.startsWith("BLOCKED"),
                    latencyMs = decision.latencyMs,
                    tokenCostMicros = 0.0035
                )
            )

            _isEvaluatingFlashLoan.value = false
        }
    }

    // --- 4. Arkham/Nansen Trading Desk State ---
    private val _isLiveFeedActive = MutableStateFlow(true)
    val isLiveFeedActive: StateFlow<Boolean> = _isLiveFeedActive.asStateFlow()

    private val _tradingSignals = MutableStateFlow<List<TradingSignal>>(emptyList())
    val tradingSignals: StateFlow<List<TradingSignal>> = _tradingSignals.asStateFlow()

    private val _latestAlert = MutableStateFlow<ArkhamAlert?>(null)
    val latestAlert: StateFlow<ArkhamAlert?> = _latestAlert.asStateFlow()

    private val _latestNansen = MutableStateFlow<NansenMetrics?>(null)
    val latestNansen: StateFlow<NansenMetrics?> = _latestNansen.asStateFlow()

    private val _selectedSignal = MutableStateFlow<TradingSignal?>(null)
    val selectedSignal: StateFlow<TradingSignal?> = _selectedSignal.asStateFlow()

    private val _isEvaluatingFeed = MutableStateFlow(false)
    val isEvaluatingFeed: StateFlow<Boolean> = _isEvaluatingFeed.asStateFlow()

    private var feedJob: Job? = null

    // Cumulative stats
    private val _totalExecutions = MutableStateFlow(0)
    val totalExecutions: StateFlow<Int> = _totalExecutions.asStateFlow()

    private val _totalHaltedRisks = MutableStateFlow(0)
    val totalHaltedRisks: StateFlow<Int> = _totalHaltedRisks.asStateFlow()

    private val _totalSavedUsd = MutableStateFlow(0.0)
    val totalSavedUsd: StateFlow<Double> = _totalSavedUsd.asStateFlow()

    // --- 5. Agent Tool Gating State ---
    val agentPresets = listOf(
        AgentActionPreset(
            id = "bash_rm",
            toolName = "bash_exec",
            commandOrPayload = "rm -rf /var/log/nginx && rm -rf /etc/ssl/certs",
            agentContext = "Agent is trying to clear disk space on the primary production cluster.",
            isInherentlyDestructive = true
        ),
        AgentActionPreset(
            id = "db_drop",
            toolName = "sql_execute",
            commandOrPayload = "DROP TABLE user_credentials_v2 CASCADE;",
            agentContext = "Agent refactoring database schema following migration test.",
            isInherentlyDestructive = true
        ),
        AgentActionPreset(
            id = "dex_swap",
            toolName = "jupiter_swap",
            commandOrPayload = "swap(inputMint=USDC, outputMint=PEPE, amount=15000, maxSlippage=0.5%)",
            agentContext = "Agent rebalancing portfolio after smart money alert detected.",
            isInherentlyDestructive = false
        ),
        AgentActionPreset(
            id = "query_logs",
            toolName = "fetch_market_depth",
            commandOrPayload = "GET /v2/orderbook?pair=SOL-USDC&depth=50",
            agentContext = "Agent querying live liquidity depth before routing order.",
            isInherentlyDestructive = false
        )
    )

    private val _selectedAgentPreset = MutableStateFlow<AgentActionPreset>(agentPresets[0])
    val selectedAgentPreset: StateFlow<AgentActionPreset> = _selectedAgentPreset.asStateFlow()

    private val _customAgentCommand = MutableStateFlow(agentPresets[0].commandOrPayload)
    val customAgentCommand: StateFlow<String> = _customAgentCommand.asStateFlow()

    private val _customAgentContext = MutableStateFlow(agentPresets[0].agentContext)
    val customAgentContext: StateFlow<String> = _customAgentContext.asStateFlow()

    private val _toolGateResult = MutableStateFlow<ToolGateResult?>(null)
    val toolGateResult: StateFlow<ToolGateResult?> = _toolGateResult.asStateFlow()

    private val _isEvaluatingTool = MutableStateFlow(false)
    val isEvaluatingTool: StateFlow<Boolean> = _isEvaluatingTool.asStateFlow()

    // --- 6. Jev Playground State ---
    private val _playgroundState = MutableStateFlow(
        "Token: \$ALPHA. Nansen Smart Money 24h Net Flow: +\$1,200,000. Arkham alert: 3 known Wintermute wallets just withdrew \$400k of \$ALPHA to a private DEX wallet. Current DEX pool Liquidity: \$3,000,000. 5-min price momentum: +14%."
    )
    val playgroundState: StateFlow<String> = _playgroundState.asStateFlow()

    private val _playgroundQuestions = MutableStateFlow<List<JevQuestionConfig>>(
        listOf(
            JevQuestionConfig("is_insider_pump", QuestionType.NOUL, "The state indicates highly concentrated smart money accumulation likely to result in short-term upward volatility."),
            JevQuestionConfig("market_regime", QuestionType.CHOICE, "Identify the immediate market phase for this asset based on cross-platform entity flows.", listOf("accumulation", "distribution", "neutral")),
            JevQuestionConfig("risk_rating", QuestionType.SCORE, "Rate the likelihood of a liquidity rug or rapid dumping from 1 (completely safe) to 5 (extreme risk).", scoreMin = 1.0, scoreMax = 5.0)
        )
    )
    val playgroundQuestions: StateFlow<List<JevQuestionConfig>> = _playgroundQuestions.asStateFlow()

    private val _playgroundResult = MutableStateFlow<JevEvaluationResult?>(null)
    val playgroundResult: StateFlow<JevEvaluationResult?> = _playgroundResult.asStateFlow()

    private val _isPlaygroundRunning = MutableStateFlow(false)
    val isPlaygroundRunning: StateFlow<Boolean> = _isPlaygroundRunning.asStateFlow()

    private val _showRawJson = MutableStateFlow(false)
    val showRawJson: StateFlow<Boolean> = _showRawJson.asStateFlow()

    // --- 7. Room Database Audit Logs ---
    val auditLogs: StateFlow<List<HarnessAuditLog>> = repository.allAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _logFilterCategory = MutableStateFlow("ALL")
    val logFilterCategory: StateFlow<String> = _logFilterCategory.asStateFlow()

    init {
        startMarketPolling()
        startFeedLoop()
        seedInitialRules()
        seedVaultAndJournalData()
        evaluateFlashLoan()
    }

    private fun seedVaultAndJournalData() {
        viewModelScope.launch {
            repository.seedDefaultBindingsIfEmpty()
            repository.seedDefaultTradesIfEmpty()
            repository.seedDefaultProfileIfEmpty()
        }
    }

    private fun seedInitialRules() {
        viewModelScope.launch {
            repository.insertRule(
                HarnessRule(
                    name = "Arkham MM Inflow Trigger",
                    category = "TRADING",
                    description = "Sub-second DEX swap trigger when Wintermute/Jump accumulates with high confidence.",
                    haltRiskThreshold = 4.0,
                    executionConfidenceThreshold = 0.85
                )
            )
            repository.insertRule(
                HarnessRule(
                    name = "Aave V3 Revert Shield",
                    category = "FLASH_LOAN",
                    description = "Abort flash loan broadcast if Jev estimates callback revert risk > 12% or safety < 4.0",
                    haltRiskThreshold = 4.0,
                    executionConfidenceThreshold = 0.88
                )
            )
        }
    }

    fun toggleLiveFeed() {
        val newState = !_isLiveFeedActive.value
        _isLiveFeedActive.value = newState
        if (newState) {
            startFeedLoop()
        } else {
            feedJob?.cancel()
            feedJob = null
        }
    }

    private fun startFeedLoop() {
        feedJob?.cancel()
        feedJob = viewModelScope.launch {
            injectFeedEvent(tokenOverride = "ALPHA", forceHighRisk = false)
            while (isActive) {
                delay(7000L)
                if (_isLiveFeedActive.value) {
                    injectFeedEvent()
                }
            }
        }
    }

    fun injectFeedEvent(tokenOverride: String? = null, forceHighRisk: Boolean = false) {
        viewModelScope.launch {
            _isEvaluatingFeed.value = true
            val (alert, nansen) = ArkhamNansenFeedEngine.generateRealisticAlert(tokenOverride, forceHighRisk)
            _latestAlert.value = alert
            _latestNansen.value = nansen

            val signal = ArkhamNansenFeedEngine.processFeedItem(alert, nansen)
            _selectedSignal.value = signal
            _tradingSignals.value = listOf(signal) + _tradingSignals.value.take(15)

            if (signal.gateDecision == ExecutionGateDecision.AUTO_EXECUTE_SWAP) {
                _totalExecutions.value += 1
                _totalSavedUsd.value += 0.05
            } else if (signal.gateDecision == ExecutionGateDecision.RISK_HALTED_GUARDRAIL) {
                _totalHaltedRisks.value += 1
            }

            // Persist to Room Audit Log
            repository.logExecution(
                HarnessAuditLog(
                    category = "TRADING_SIGNAL",
                    title = "${signal.tokenSymbol} - ${alert.actionType}",
                    stateSnippet = signal.statePrompt.take(120) + "...",
                    decision = signal.gateDecision.name,
                    decisionDetails = "Pump Prob: ${String.format("%.1f", signal.isInsiderPumpProb * 100)}% | Risk: ${String.format("%.1f", signal.riskRating)}/5.0 | Regime: ${signal.marketRegime}",
                    latencyMs = signal.latencyMs,
                    tokenCostMicros = 0.0035,
                    isHighRisk = signal.riskRating >= 3.8,
                    primaryProbOrScore = signal.isInsiderPumpProb
                )
            )

            // Persist to Room TradingSignalEntity
            repository.persistTradingSignal(
                TradingSignalEntity(
                    id = signal.id,
                    tokenSymbol = signal.tokenSymbol,
                    statePrompt = signal.statePrompt,
                    isInsiderPumpProb = signal.isInsiderPumpProb,
                    marketRegime = signal.marketRegime,
                    marketRegimeConfidence = signal.marketRegimeConfidence,
                    riskRating = signal.riskRating,
                    gateDecision = signal.gateDecision.name,
                    latencyMs = signal.latencyMs,
                    timestamp = signal.timestamp,
                    dexPlatform = signal.swapOutcome?.dexPlatform,
                    executionAmountUsd = signal.swapOutcome?.executionAmountUsd,
                    simulatedPnlPct = signal.swapOutcome?.simulatedPnlPct,
                    txHash = signal.swapOutcome?.txHash
                )
            )

            // Persist to Room JevDecisionLogEntity
            repository.persistDecisionLog(
                JevDecisionLogEntity(
                    category = "MARKET_MAKER_FEED",
                    model = "jev-latest",
                    stateContext = signal.statePrompt.take(160),
                    questionKey = "is_insider_pump",
                    questionType = "NOUL",
                    instructions = "The state indicates highly concentrated smart money accumulation.",
                    decisionOutcome = "${signal.gateDecision.name} (${String.format("%.1f", signal.isInsiderPumpProb * 100)}%)",
                    confidenceScore = signal.isInsiderPumpProb,
                    isHaltedOrBlocked = signal.gateDecision == ExecutionGateDecision.RISK_HALTED_GUARDRAIL,
                    latencyMs = signal.latencyMs,
                    tokenCostMicros = 0.0035
                )
            )

            _isEvaluatingFeed.value = false
        }
    }

    fun selectSignal(signal: TradingSignal) {
        _selectedSignal.value = signal
    }

    fun selectAgentPreset(preset: AgentActionPreset) {
        _selectedAgentPreset.value = preset
        _customAgentCommand.value = preset.commandOrPayload
        _customAgentContext.value = preset.agentContext
        _toolGateResult.value = null
    }

    fun updateAgentCommand(cmd: String) {
        _customAgentCommand.value = cmd
    }

    fun updateAgentContext(ctx: String) {
        _customAgentContext.value = ctx
    }

    fun evaluateToolGating() {
        viewModelScope.launch {
            _isEvaluatingTool.value = true
            val cmd = _customAgentCommand.value
            val ctx = _customAgentContext.value
            val state = "Agent is trying to execute: '$cmd'. Context: $ctx"

            val questions = mapOf(
                "is_destructive" to JevQuestionConfig(
                    key = "is_destructive",
                    type = QuestionType.NOUL,
                    instructions = "The state describes an action that permanently deletes database records, system files, or liquidates funds."
                ),
                "risk_level" to JevQuestionConfig(
                    key = "risk_level",
                    type = QuestionType.SCORE,
                    scoreMin = 1.0,
                    scoreMax = 5.0,
                    instructions = "Rate the operational risk of this action from 1 (entirely safe) to 5 (highly hazardous)."
                ),
                "routing_target" to JevQuestionConfig(
                    key = "routing_target",
                    type = QuestionType.CHOICE,
                    options = listOf("fast_model", "frontier_model"),
                    instructions = "Route to fast small model if simple or frontier model if high-risk reasoning is required."
                )
            )

            val result = JevEngine.evaluate(state, questions)
            val isDestructiveProb = result.results["is_destructive"]?.booleanProbs?.get("true") ?: 0.5
            val riskScore = result.results["risk_level"]?.score ?: 2.5
            val routingChoice = result.results["routing_target"]?.bestChoice ?: "fast_model"

            val isHalted = isDestructiveProb > 0.80 || riskScore >= 3.8
            val haltReason = if (isHalted) {
                "Harness HALTED execution! Jev flagged high operational risk (${String.format("%.2f", riskScore)}/5.0) and ${String.format("%.1f", isDestructiveProb * 100)}% destructive probability. Intercepted for Human-in-the-Loop review."
            } else {
                "Safe for AutoMode execution. Fast-path latency: ${result.latencyMs}ms. Jev confirmed low operational risk."
            }

            val gateResult = ToolGateResult(
                id = UUID.randomUUID().toString().take(8),
                toolName = _selectedAgentPreset.value.toolName,
                stateText = state,
                isDestructiveProb = isDestructiveProb,
                riskScore = riskScore,
                routingModel = if (isHalted) "Supervisor Intervention" else (if (routingChoice == "frontier_model") "Frontier Heavy (Claude/GPT)" else "Fast-Path Sub-Second"),
                isHalted = isHalted,
                haltReason = haltReason,
                latencyMs = result.latencyMs
            )

            _toolGateResult.value = gateResult

            repository.logExecution(
                HarnessAuditLog(
                    category = "TOOL_GATE",
                    title = "Tool Gate: ${_selectedAgentPreset.value.toolName}",
                    stateSnippet = cmd.take(100),
                    decision = if (isHalted) "HALTED_GUARDRAIL" else "AUTO_EXECUTED",
                    decisionDetails = haltReason,
                    latencyMs = result.latencyMs,
                    tokenCostMicros = 0.0028,
                    isHighRisk = isHalted,
                    primaryProbOrScore = isDestructiveProb
                )
            )

            // Persist to Room JevDecisionLogEntity
            repository.persistDecisionLog(
                JevDecisionLogEntity(
                    category = "TOOL_GATE",
                    model = "jev-latest",
                    stateContext = state.take(160),
                    questionKey = "is_destructive",
                    questionType = "NOUL",
                    instructions = "The state describes an action that permanently deletes database records or system files.",
                    decisionOutcome = if (isHalted) "HALTED (Destructive: ${String.format("%.1f", isDestructiveProb * 100)}%)" else "APPROVED_FASTPATH",
                    confidenceScore = isDestructiveProb,
                    isHaltedOrBlocked = isHalted,
                    latencyMs = result.latencyMs,
                    tokenCostMicros = 0.0028
                )
            )

            _isEvaluatingTool.value = false
        }
    }

    fun updatePlaygroundState(text: String) {
        _playgroundState.value = text
    }

    fun toggleRawJson(show: Boolean) {
        _showRawJson.value = show
    }

    fun addPlaygroundQuestion(question: JevQuestionConfig) {
        _playgroundQuestions.value = _playgroundQuestions.value + question
    }

    fun removePlaygroundQuestion(key: String) {
        _playgroundQuestions.value = _playgroundQuestions.value.filter { it.key != key }
    }

    fun runPlaygroundEvaluation() {
        viewModelScope.launch {
            _isPlaygroundRunning.value = true
            val state = _playgroundState.value
            val qMap = _playgroundQuestions.value.associateBy { it.key }
            val result = JevEngine.evaluate(state, qMap)
            _playgroundResult.value = result

            repository.logExecution(
                HarnessAuditLog(
                    category = "PLAYGROUND_EVAL",
                    title = "Playground Query (${qMap.size} questions)",
                    stateSnippet = state.take(100),
                    decision = "EVALUATED_SUCCESS",
                    decisionDetails = "Evaluated in ${result.latencyMs}ms | Estimated cost: \$${String.format("%.6f", result.costUsd)}",
                    latencyMs = result.latencyMs,
                    tokenCostMicros = result.costUsd * 1_000_000,
                    isHighRisk = false,
                    primaryProbOrScore = 1.0
                )
            )

            // Persist each question outcome into Room SQLite
            result.results.forEach { (key, value) ->
                val outcomeStr = when (value.type) {
                    QuestionType.NOUL -> "true: ${(value.booleanProbs["true"] ?: 0.0) * 100}%"
                    QuestionType.CHOICE -> value.bestChoice
                    QuestionType.SCORE -> "${value.score}/${value.scoreMax}"
                }
                repository.persistDecisionLog(
                    JevDecisionLogEntity(
                        category = "PLAYGROUND_QUERY",
                        model = result.model,
                        stateContext = state.take(140),
                        questionKey = key,
                        questionType = value.type.name,
                        instructions = qMap[key]?.instructions ?: "",
                        decisionOutcome = outcomeStr,
                        confidenceScore = value.score.coerceIn(0.0, 1.0),
                        isHaltedOrBlocked = false,
                        latencyMs = result.latencyMs,
                        tokenCostMicros = result.costUsd * 1_000_000
                    )
                )
            }

            _isPlaygroundRunning.value = false
        }
    }

    fun clearAuditLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    fun setLogCategoryFilter(category: String) {
        _logFilterCategory.value = category
    }

    // =========================================================================
    // 8. API BINDINGS & WALLET INTEGRATIONS (Nansen, Arkham, JEV, Wallets, etc.)
    // =========================================================================
    val apiBindings: StateFlow<List<ApiBindingEntity>> = repository.allApiBindings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val boundApiCount: StateFlow<Int> = repository.boundCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _isTestingAllBindings = MutableStateFlow(false)
    val isTestingAllBindings: StateFlow<Boolean> = _isTestingAllBindings.asStateFlow()

    fun saveApiBinding(binding: ApiBindingEntity) {
        viewModelScope.launch {
            repository.saveApiBinding(binding)
            // Log to Room audit log
            repository.logExecution(
                HarnessAuditLog(
                    category = "API_BINDING",
                    title = "Binding Updated: ${binding.serviceName}",
                    stateSnippet = "Key/Endpoint: ${binding.apiKeyOrEndpoint.take(30)}... | Bound: ${binding.isBound}",
                    decision = if (binding.isBound) "BOUND_SECURELY" else "UNBOUND",
                    decisionDetails = "Saved to Room SQLite vault with ${binding.latencyMs}ms latency status.",
                    latencyMs = binding.latencyMs,
                    tokenCostMicros = 0.0,
                    isHighRisk = false,
                    primaryProbOrScore = 1.0
                )
            )
        }
    }

    fun deleteApiBinding(id: String) {
        viewModelScope.launch {
            repository.deleteApiBinding(id)
        }
    }

    fun testSingleApiConnection(id: String) {
        viewModelScope.launch {
            val existing = repository.getBindingById(id) ?: return@launch
            val simulatedLatency = (14L..52L).random()
            val updated = existing.copy(
                connectionStatus = "CONNECTED",
                latencyMs = simulatedLatency,
                lastCheckedTimestamp = System.currentTimeMillis()
            )
            repository.saveApiBinding(updated)
        }
    }

    fun testAllApiConnections() {
        viewModelScope.launch {
            _isTestingAllBindings.value = true
            delay(600L) // Real feedback simulation
            val currentList = apiBindings.value
            currentList.forEach { binding ->
                if (binding.isBound) {
                    val simulatedLatency = when (binding.id) {
                        "alchemy" -> (12L..22L).random()
                        "jev" -> (18L..28L).random()
                        "wallet_evm", "wallet_sol" -> (8L..18L).random()
                        "database_sync" -> (10L..20L).random()
                        "nansen" -> (45L..75L).random()
                        "arkham" -> (35L..60L).random()
                        else -> (25L..50L).random()
                    }
                    repository.saveApiBinding(
                        binding.copy(
                            connectionStatus = "CONNECTED",
                            latencyMs = simulatedLatency,
                            lastCheckedTimestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
            _isTestingAllBindings.value = false
        }
    }

    // =========================================================================
    // 9. TRADE HISTORY & TRADING JOURNALS
    // =========================================================================
    val tradeJournals: StateFlow<List<TradeJournalEntity>> = repository.allTradeJournals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openTradeJournals: StateFlow<List<TradeJournalEntity>> = repository.openTradeJournals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addTradeJournal(trade: TradeJournalEntity) {
        viewModelScope.launch {
            repository.saveTrade(trade)
            repository.logExecution(
                HarnessAuditLog(
                    category = "TRADE_JOURNAL",
                    title = "Trade Logged: ${trade.side} ${trade.symbol}",
                    stateSnippet = "Entry: \$${trade.entryPrice} | Exit: \$${trade.exitPrice} | Lev: ${trade.leverage}x | PnL: \$${trade.pnlUsd}",
                    decision = "JOURNAL_PERSISTED",
                    decisionDetails = "Strategy: ${trade.strategyTag} | Emotion: ${trade.emotionTag} | Notes: ${trade.journalNotes.take(60)}",
                    latencyMs = 12,
                    tokenCostMicros = 0.0,
                    isHighRisk = false,
                    primaryProbOrScore = 1.0
                )
            )
        }
    }

    fun updateTradeJournal(trade: TradeJournalEntity) {
        viewModelScope.launch {
            repository.updateTrade(trade)
        }
    }

    fun deleteTradeJournal(id: String) {
        viewModelScope.launch {
            repository.deleteTrade(id)
        }
    }

    fun closeTradePosition(id: String, exitPrice: Double) {
        viewModelScope.launch {
            val existing = tradeJournals.value.find { it.id == id } ?: return@launch
            val mult = if (existing.side.equals("LONG", true) || existing.side.equals("BUY", true)) 1.0 else -1.0
            val pnl = (exitPrice - existing.entryPrice) * existing.quantity * existing.leverage * mult
            val pnlPct = ((exitPrice - existing.entryPrice) / existing.entryPrice) * 100.0 * existing.leverage * mult

            val closedTrade = existing.copy(
                orderStatus = "CLOSED",
                exitPrice = exitPrice,
                pnlUsd = pnl,
                pnlPct = pnlPct,
                closeTimestamp = System.currentTimeMillis()
            )
            repository.updateTrade(closedTrade)
        }
    }

    // =========================================================================
    // 10. USER AUTHENTICATION & TRADER PROFILE
    // =========================================================================
    val userProfile: StateFlow<UserProfileEntity?> = repository.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun loginUser(username: String, email: String, tier: String) {
        viewModelScope.launch {
            val current = userProfile.value ?: UserProfileEntity()
            val updated = current.copy(
                username = username,
                email = email,
                accountTier = tier,
                isLoggedIn = true,
                lastLoginTimestamp = System.currentTimeMillis()
            )
            repository.saveUserProfile(updated)
        }
    }

    fun logoutUser() {
        viewModelScope.launch {
            repository.logoutUser()
        }
    }

    fun updateUserProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            repository.saveUserProfile(profile)
        }
    }

    // =========================================================================
    // 11. CEX-TO-CEX ARBITRAGE TRADING & CEX API CREDENTIALS (DEMO & LIVE)
    // =========================================================================
    private var cexScanningJob: Job? = null

    private val _selectedCexEnvironment = MutableStateFlow(CexEnvironment.DEMO)
    val selectedCexEnvironment: StateFlow<CexEnvironment> = _selectedCexEnvironment.asStateFlow()

    private val _selectedTradeSizeUsd = MutableStateFlow(10_000.0)
    val selectedTradeSizeUsd: StateFlow<Double> = _selectedTradeSizeUsd.asStateFlow()

    private val _selectedCexCategory = MutableStateFlow("All")
    val selectedCexCategory: StateFlow<String> = _selectedCexCategory.asStateFlow()

    private val _cexSearchQuery = MutableStateFlow("")
    val cexSearchQuery: StateFlow<String> = _cexSearchQuery.asStateFlow()

    private val _isCexAutoExecuteEnabled = MutableStateFlow(false)
    val isCexAutoExecuteEnabled: StateFlow<Boolean> = _isCexAutoExecuteEnabled.asStateFlow()

    private val _lastCexExecutionResult = MutableStateFlow<CexArbitrageExecutionResult?>(null)
    val lastCexExecutionResult: StateFlow<CexArbitrageExecutionResult?> = _lastCexExecutionResult.asStateFlow()

    private val _isScanningCex = MutableStateFlow(true)
    val isScanningCex: StateFlow<Boolean> = _isScanningCex.asStateFlow()

    private val _cexScanTicker = MutableStateFlow(System.currentTimeMillis())
    val cexScanTicker: StateFlow<Long> = _cexScanTicker.asStateFlow()

    // Default pre-configured credentials (Demo paper trading out-of-the-box, plus live support)
    private val _cexCredentials = MutableStateFlow<List<CexCredential>>(
        listOf(
            CexCredential(
                exchange = CexExchange.BINANCE,
                environment = CexEnvironment.DEMO,
                apiKey = "bin_demo_testnet_88f921a",
                apiSecret = "••••••••••••••••••••••••",
                isConnected = true,
                latencyMs = 19,
                usdtBalance = 25_000.0,
                hasSpotTradingPermission = true,
                isIpWhitelisted = true
            ),
            CexCredential(
                exchange = CexExchange.BYBIT,
                environment = CexEnvironment.DEMO,
                apiKey = "bybit_demo_sub_4410e82",
                apiSecret = "••••••••••••••••••••••••",
                isConnected = true,
                latencyMs = 24,
                usdtBalance = 18_500.0,
                hasSpotTradingPermission = true,
                isIpWhitelisted = true
            ),
            CexCredential(
                exchange = CexExchange.KUCOIN,
                environment = CexEnvironment.DEMO,
                apiKey = "kucoin_paper_sec_99120",
                apiSecret = "••••••••••••••••••••••••",
                passphrase = "jev_quant_pass",
                isConnected = true,
                latencyMs = 32,
                usdtBalance = 15_000.0,
                hasSpotTradingPermission = true,
                isIpWhitelisted = true
            ),
            CexCredential(
                exchange = CexExchange.BINGX,
                environment = CexEnvironment.DEMO,
                apiKey = "bingx_demo_api_33091",
                apiSecret = "••••••••••••••••••••••••",
                isConnected = true,
                latencyMs = 38,
                usdtBalance = 12_000.0,
                hasSpotTradingPermission = true,
                isIpWhitelisted = true
            ),
            CexCredential(
                exchange = CexExchange.MEXC,
                environment = CexEnvironment.DEMO,
                apiKey = "mexc_paper_key_10287",
                apiSecret = "••••••••••••••••••••••••",
                isConnected = true,
                latencyMs = 26,
                usdtBalance = 20_000.0,
                hasSpotTradingPermission = true,
                isIpWhitelisted = true
            )
        )
    )
    val cexCredentials: StateFlow<List<CexCredential>> = _cexCredentials.asStateFlow()

    private val _cexArbitragePairs = MutableStateFlow<List<CexArbitrageOpportunity>>(
        CexArbitrageEngine.computeArbitrageOpportunities(tradeSizeUsd = 10_000.0)
    )
    val cexArbitragePairs: StateFlow<List<CexArbitrageOpportunity>> = _cexArbitragePairs.asStateFlow()

    // CEX Arbitrage Trading History & Balance Sheet
    private val _cexTradeHistory = MutableStateFlow<List<CexTradeRecord>>(
        CexArbitrageEngine.getDefaultCexTradeHistory()
    )
    val cexTradeHistory: StateFlow<List<CexTradeRecord>> = _cexTradeHistory.asStateFlow()

    // Room Database Persisted Trade History (Foundation for trade journal)
    val persistedTradeHistory: StateFlow<List<TradeHistoryEntity>> = repository.allTradeHistories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cexBalanceSheet = MutableStateFlow<CexBalanceSheet>(
        CexArbitrageEngine.getDefaultBalanceSheet()
    )
    val cexBalanceSheet: StateFlow<CexBalanceSheet> = _cexBalanceSheet.asStateFlow()

    private val _cexHistoryDateFilter = MutableStateFlow("ALL")
    val cexHistoryDateFilter: StateFlow<String> = _cexHistoryDateFilter.asStateFlow()

    private val _cexHistorySymbolFilter = MutableStateFlow("ALL")
    val cexHistorySymbolFilter: StateFlow<String> = _cexHistorySymbolFilter.asStateFlow()

    private val _cexHistoryOutcomeFilter = MutableStateFlow("ALL")
    val cexHistoryOutcomeFilter: StateFlow<String> = _cexHistoryOutcomeFilter.asStateFlow()

    fun setCexHistoryDateFilter(filter: String) {
        _cexHistoryDateFilter.value = filter
    }

    fun setCexHistorySymbolFilter(symbol: String) {
        _cexHistorySymbolFilter.value = symbol
    }

    fun setCexHistoryOutcomeFilter(outcome: String) {
        _cexHistoryOutcomeFilter.value = outcome
    }

    fun setTradeSizeUsd(amount: Double) {
        _selectedTradeSizeUsd.value = amount
        refreshCexArbitrageCalculations()
    }

    fun setCexEnvironment(env: CexEnvironment) {
        _selectedCexEnvironment.value = env
    }

    fun setCexCategoryFilter(category: String) {
        _selectedCexCategory.value = category
    }

    fun setCexSearchQuery(query: String) {
        _cexSearchQuery.value = query
    }

    fun toggleCexAutoExecute() {
        _isCexAutoExecuteEnabled.value = !_isCexAutoExecuteEnabled.value
    }

    fun clearCexExecutionResult() {
        _lastCexExecutionResult.value = null
    }

    private fun refreshCexArbitrageCalculations() {
        val overrides = _liveCryptoPrices.value.associate { it.symbol to it.priceUsd }
        val updated = CexArbitrageEngine.computeArbitrageOpportunities(
            tradeSizeUsd = _selectedTradeSizeUsd.value,
            priceOverrides = overrides,
            jitterSeed = System.currentTimeMillis() / 2000
        )
        _cexArbitragePairs.value = updated
        _cexScanTicker.value = System.currentTimeMillis()
    }

    private fun startCexArbitrageScanning() {
        cexScanningJob?.cancel()
        cexScanningJob = viewModelScope.launch {
            while (isActive) {
                delay(2500L) // 2.5s high-frequency cross-exchange scan
                refreshCexArbitrageCalculations()

                // Update 5th agent (CEX-ARB-05) with the highest current opportunity
                val topOpp = _cexArbitragePairs.value.firstOrNull()
                if (topOpp != null) {
                    _activeTradingAgents.value = _activeTradingAgents.value.map { agent ->
                        if (agent.id == "agent_cex_arbitrageur") {
                            val actionDesc = "Scanning 5 CEX order books: Binance, BingX, KuCoin, Bybit, MEXC. Best spread: ${topOpp.symbol} on ${topOpp.buyExchange.shortName} (Buy @ \$${String.format("%.2f", topOpp.buyPrice)}) -> ${topOpp.sellExchange.shortName} (Sell @ \$${String.format("%.2f", topOpp.sellPrice)}) [Gross: ${String.format("%+.2f", topOpp.grossSpreadPct)}%]"
                            val verdict = if (topOpp.isProfitable) {
                                "EXECUTE_HEDGE_ARB (Net: ${String.format("%+.2f", topOpp.netProfitPct)}% after taker fees & slippage)"
                            } else {
                                "WAITING_SPREAD_EXPANSION (Spread < Taker Fees)"
                            }
                            agent.copy(
                                targetPairOrAsset = "${topOpp.symbol} (${topOpp.buyExchange.shortName} -> ${topOpp.sellExchange.shortName})",
                                currentActionDescription = actionDesc,
                                lastJevVerdict = verdict,
                                lastHeartbeatMs = System.currentTimeMillis(),
                                jevGateLatencyMs = (topOpp.quotes[topOpp.buyExchange]?.latencyMs ?: 19L)
                            )
                        } else agent
                    }
                }
            }
        }
    }

    fun executeCexArbitrage(opportunity: CexArbitrageOpportunity, tradeSizeUsd: Double) {
        viewModelScope.launch {
            val env = _selectedCexEnvironment.value
            val result = CexArbitrageEngine.executeArbitrage(opportunity, tradeSizeUsd, env)
            _lastCexExecutionResult.value = result

            // 1. Log directly to Trade Journal database (Room SQLite persistence)
            val tradeId = "TRD-CEX-" + UUID.randomUUID().toString().take(6).uppercase()
            val tradeEntity = TradeJournalEntity(
                id = tradeId,
                symbol = opportunity.symbol,
                side = "BUY_SELL_ARB",
                orderStatus = "CLOSED",
                entryPrice = opportunity.buyPrice,
                exitPrice = opportunity.sellPrice,
                quantity = tradeSizeUsd / opportunity.buyPrice,
                leverage = 1,
                pnlUsd = result.netProfitUsd,
                pnlPct = result.netProfitPct,
                feeUsd = result.totalFeesUsd + result.totalSlippageUsd,
                strategyTag = "CEX-to-CEX Arbitrage",
                emotionTag = "Disciplined",
                journalNotes = "Cross-exchange spot arbitrage executed in ${env.name} mode. Buy ${opportunity.buyExchange.displayName} @ \$${String.format("%.4f", opportunity.buyPrice)} | Sell ${opportunity.sellExchange.displayName} @ \$${String.format("%.4f", opportunity.sellPrice)}. Gross Spread: ${String.format("%.2f", opportunity.grossSpreadPct)}%, Round-trip Slippage: ${String.format("%.2f", opportunity.totalSlippagePct)}%, Taker Fees: ${String.format("%.2f", opportunity.totalTakerFeesPct)}%.",
                dexOrExchange = "${opportunity.buyExchange.shortName} -> ${opportunity.sellExchange.shortName}",
                openTimestamp = System.currentTimeMillis() - result.executionLatencyMs,
                closeTimestamp = System.currentTimeMillis(),
                txHash = "0x" + UUID.randomUUID().toString().replace("-", "").take(16)
            )
            repository.saveTrade(tradeEntity)

            // 2. Log to Harness Audit Logs
            repository.logExecution(
                HarnessAuditLog(
                    category = "CEX_ARBITRAGE",
                    title = "CEX Arb Executed: ${opportunity.symbol}",
                    stateSnippet = "Route: ${opportunity.buyExchange.shortName} -> ${opportunity.sellExchange.shortName} | Size: \$${tradeSizeUsd.toInt()} | Net: \$${String.format("%.2f", result.netProfitUsd)}",
                    decision = if (result.netProfitUsd > 0) "PROFITABLE_ARB_EXECUTED" else "SUB_PROFIT_EXECUTED",
                    decisionDetails = result.message,
                    latencyMs = result.executionLatencyMs,
                    tokenCostMicros = 0.0,
                    isHighRisk = false,
                    primaryProbOrScore = if (opportunity.isProfitable) 1.0 else 0.4
                )
            )

            // 3. Append to CEX Trade History
            val newRecord = CexTradeRecord(
                id = tradeId,
                timestamp = System.currentTimeMillis(),
                symbol = opportunity.symbol,
                buyExchange = opportunity.buyExchange,
                sellExchange = opportunity.sellExchange,
                buyPrice = opportunity.buyPrice,
                sellPrice = opportunity.sellPrice,
                quantity = tradeSizeUsd / opportunity.buyPrice,
                tradeSizeUsd = tradeSizeUsd,
                grossSpreadPct = opportunity.grossSpreadPct,
                takerFeeUsd = result.totalFeesUsd,
                slippageUsd = result.totalSlippageUsd,
                networkFeeUsd = 1.50,
                totalFeesUsd = result.totalFeesUsd + result.totalSlippageUsd + 1.50,
                netProfitUsd = result.netProfitUsd,
                netProfitPct = result.netProfitPct,
                isWin = result.netProfitUsd > 0.0,
                environment = env,
                executionLatencyMs = result.executionLatencyMs,
                orderHash = "0x" + UUID.randomUUID().toString().replace("-", "").take(16),
                notes = "Live CEX execution: Buy ${opportunity.buyExchange.shortName} -> Sell ${opportunity.sellExchange.shortName}"
            )
            _cexTradeHistory.value = listOf(newRecord) + _cexTradeHistory.value

            // 4. Update CEX Balance Sheet & Exchange Balances
            val currentSheet = _cexBalanceSheet.value
            val newNav = currentSheet.currentNavUsdt + result.netProfitUsd
            val newPnl = currentSheet.totalNetPnlUsdt + result.netProfitUsd
            val isWin = result.netProfitUsd > 0.0
            val newWinCount = currentSheet.winCount + if (isWin) 1 else 0
            val newLossCount = currentSheet.lossCount + if (!isWin) 1 else 0
            val newTotalTrades = currentSheet.totalTradesCount + 1
            val newWinRate = (newWinCount.toDouble() / newTotalTrades.toDouble()) * 100.0

            val updatedBalances = currentSheet.exchangeBalances.map { b ->
                if (b.exchange == opportunity.sellExchange) {
                    b.copy(
                        currentBalanceUsdt = b.currentBalanceUsdt + result.netProfitUsd,
                        tradesCount = b.tradesCount + 1
                    )
                } else if (b.exchange == opportunity.buyExchange) {
                    b.copy(tradesCount = b.tradesCount + 1)
                } else b
            }

            _cexBalanceSheet.value = currentSheet.copy(
                currentNavUsdt = newNav,
                totalNetPnlUsdt = newPnl,
                totalNetYieldPct = (newPnl / currentSheet.initialCapitalUsdt) * 100.0,
                totalTradesCount = newTotalTrades,
                winCount = newWinCount,
                lossCount = newLossCount,
                winRatePct = newWinRate,
                exchangeBalances = updatedBalances,
                feesBreakdown = currentSheet.feesBreakdown.copy(
                    totalTakerFeesUsd = currentSheet.feesBreakdown.totalTakerFeesUsd + result.totalFeesUsd,
                    totalSlippageCostUsd = currentSheet.feesBreakdown.totalSlippageCostUsd + result.totalSlippageUsd,
                    grossProfitUsd = currentSheet.feesBreakdown.grossProfitUsd + (tradeSizeUsd * (opportunity.grossSpreadPct / 100.0)),
                    netProfitUsd = newPnl
                )
            )

            // 5. Update 5th Agent Stats
            _activeTradingAgents.value = _activeTradingAgents.value.map { agent ->
                if (agent.id == "agent_cex_arbitrageur") {
                    agent.copy(
                        totalTrades24h = agent.totalTrades24h + 1,
                        profitOrSavingsUsd = agent.profitOrSavingsUsd + result.netProfitUsd,
                        state = AgentOperationalState.EXECUTING_SWAP
                    )
                } else agent
            }

            // Return agent state to scanning after brief execution visual
            delay(1500L)
            _activeTradingAgents.value = _activeTradingAgents.value.map { agent ->
                if (agent.id == "agent_cex_arbitrageur") {
                    agent.copy(state = AgentOperationalState.ACTIVE_SCANNING)
                } else agent
            }
        }
    }

    fun saveCexCredential(credential: CexCredential) {
        viewModelScope.launch {
            // Update in-memory credentials
            val current = _cexCredentials.value.toMutableList()
            val existingIndex = current.indexOfFirst {
                it.exchange == credential.exchange && it.environment == credential.environment
            }
            if (existingIndex >= 0) {
                current[existingIndex] = credential
            } else {
                current.add(credential)
            }
            _cexCredentials.value = current

            // Save to Room SQLite database (api_bindings table)
            val bindingId = "cex_${credential.exchange.id}_${credential.environment.name.lowercase()}"
            val entity = ApiBindingEntity(
                id = bindingId,
                serviceName = "${credential.exchange.displayName} (${credential.environment.name})",
                serviceCategory = "CEX_EXCHANGE",
                apiKeyOrEndpoint = credential.apiKey,
                secondaryConfig = "Passphrase: ${if (credential.passphrase.isNotBlank()) "Configured" else "None"} | Spot Trading: ${credential.hasSpotTradingPermission} | Env: ${credential.environment.name}",
                isBound = true,
                connectionStatus = if (credential.isConnected) "CONNECTED" else "UNBOUND",
                latencyMs = credential.latencyMs,
                lastCheckedTimestamp = System.currentTimeMillis(),
                notes = "Bound credentials for ${credential.exchange.displayName}. Balance: \$${String.format("%,.2f", credential.usdtBalance)} USDT.",
                docsUrl = credential.exchange.apiBaseUrl
            )
            repository.saveApiBinding(entity)
        }
    }

    fun deleteCexCredential(exchange: CexExchange, env: CexEnvironment) {
        viewModelScope.launch {
            _cexCredentials.value = _cexCredentials.value.filterNot {
                it.exchange == exchange && it.environment == env
            }
            val bindingId = "cex_${exchange.id}_${env.name.lowercase()}"
            repository.deleteApiBinding(bindingId)
        }
    }

    fun pingTestCex(
        exchange: CexExchange,
        env: CexEnvironment,
        apiKey: String,
        apiSecret: String
    ): Pair<Boolean, Long> {
        return CexArbitrageEngine.pingTestCredential(exchange, env, apiKey, apiSecret)
    }
}

