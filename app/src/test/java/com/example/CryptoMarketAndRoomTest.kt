package com.example

import com.example.data.api.CryptoAssetPrice
import com.example.data.local.JevDecisionLogEntity
import com.example.data.local.TradingSignalEntity
import com.example.data.model.ActiveTradingAgent
import com.example.data.model.AgentOperationalState
import org.junit.Assert.*
import org.junit.Test

class CryptoMarketAndRoomTest {

    @Test
    fun testCryptoAssetPriceModel() {
        val asset = CryptoAssetPrice(
            id = "bitcoin",
            symbol = "BTC",
            name = "Bitcoin",
            priceUsd = 65420.50,
            change24hPct = 3.25,
            volume24hUsd = 28_000_000_000.0,
            marketCapUsd = 1_280_000_000_000.0,
            high24hUsd = 66100.0,
            low24hUsd = 63800.0,
            category = "Layer 1",
            isLiveApiSource = true
        )

        assertEquals("BTC", asset.symbol)
        assertTrue(asset.priceUsd > 60000.0)
        assertTrue(asset.change24hPct > 0)
        assertEquals("Layer 1", asset.category)
    }

    @Test
    fun testTradingSignalEntityPersistenceModel() {
        val entity = TradingSignalEntity(
            id = "SIG-12345",
            tokenSymbol = "ARB",
            statePrompt = "High DEX accumulation detected by Wintermute",
            isInsiderPumpProb = 0.94,
            marketRegime = "accumulation",
            marketRegimeConfidence = 0.88,
            riskRating = 1.8,
            gateDecision = "AUTO_EXECUTE_SWAP",
            latencyMs = 26,
            dexPlatform = "Uniswap V3",
            executionAmountUsd = 10000.0,
            simulatedPnlPct = 3.2,
            txHash = "0xabc123"
        )

        assertEquals("SIG-12345", entity.id)
        assertEquals("ARB", entity.tokenSymbol)
        assertEquals("AUTO_EXECUTE_SWAP", entity.gateDecision)
        assertTrue(entity.latencyMs < 50)
    }

    @Test
    fun testJevDecisionLogEntityModel() {
        val log = JevDecisionLogEntity(
            id = 1L,
            category = "TOOL_GATE",
            model = "jev-latest",
            stateContext = "rm -rf /var/log/nginx",
            questionKey = "is_destructive",
            questionType = "NOUL",
            instructions = "Is this action destructive?",
            decisionOutcome = "true (98.5%)",
            confidenceScore = 0.985,
            isHaltedOrBlocked = true,
            latencyMs = 22,
            tokenCostMicros = 0.0028
        )

        assertEquals("TOOL_GATE", log.category)
        assertTrue(log.isHaltedOrBlocked)
        assertEquals("NOUL", log.questionType)
        assertEquals(22L, log.latencyMs)
    }

    @Test
    fun testActiveTradingAgentStatus() {
        val agent = ActiveTradingAgent(
            id = "agent_flash_arb",
            name = "Aave V3 Flash Arbitrageur",
            codeIdentifier = "ARB-FL-01",
            chainNetwork = "Arbitrum One",
            primaryStrategy = "Cross-DEX Arbitrage with Jev Pre-Execution Revert Gating",
            state = AgentOperationalState.ACTIVE_SCANNING,
            targetPairOrAsset = "WETH / USDC",
            currentActionDescription = "Scanning mempool for spread > 0.40%",
            jevGateLatencyMs = 28,
            lastJevVerdict = "APPROVED_EXECUTE",
            totalTrades24h = 42,
            winRatePct = 97.6,
            profitOrSavingsUsd = 142.50
        )

        assertEquals(AgentOperationalState.ACTIVE_SCANNING, agent.state)
        assertTrue(agent.profitOrSavingsUsd > 100)
        assertEquals("Arbitrum One", agent.chainNetwork)
    }

    @Test
    fun testCexArbitrageEngineOpportunities() {
        val opportunities = com.example.engine.CexArbitrageEngine.computeArbitrageOpportunities(tradeSizeUsd = 10000.0)
        assertTrue(opportunities.isNotEmpty())

        val btcOpp = opportunities.find { it.baseAsset == "BTC" }
        assertNotNull(btcOpp)
        assertEquals(5, btcOpp!!.quotes.size)

        // Verify all 5 required CEXs are present: Binance, BingX, KuCoin, Bybit, MEXC
        assertTrue(btcOpp.quotes.containsKey(com.example.data.model.CexExchange.BINANCE))
        assertTrue(btcOpp.quotes.containsKey(com.example.data.model.CexExchange.BINGX))
        assertTrue(btcOpp.quotes.containsKey(com.example.data.model.CexExchange.KUCOIN))
        assertTrue(btcOpp.quotes.containsKey(com.example.data.model.CexExchange.BYBIT))
        assertTrue(btcOpp.quotes.containsKey(com.example.data.model.CexExchange.MEXC))

        // Check slippages and prices
        btcOpp.quotes.values.forEach { quote ->
            assertTrue(quote.bidPrice > 0)
            assertTrue(quote.askPrice > 0)
            assertTrue(quote.slippagePct > 0)
            assertTrue(quote.orderBookDepthUsd > 0)
        }

        // Verify net profit calculation formula
        val expectedNet = btcOpp.grossSpreadPct - btcOpp.totalSlippagePct - btcOpp.totalTakerFeesPct
        assertEquals(expectedNet, btcOpp.netProfitPct, 0.0001)
    }

    @Test
    fun testCexCredentialPingAndExecution() {
        val (success, latency) = com.example.engine.CexArbitrageEngine.pingTestCredential(
            exchange = com.example.data.model.CexExchange.BINANCE,
            environment = com.example.data.model.CexEnvironment.LIVE,
            apiKey = "bin_live_key_9941",
            apiSecret = "sec_test_live"
        )
        assertTrue(success)
        assertTrue(latency in 10..60)

        val opportunities = com.example.engine.CexArbitrageEngine.computeArbitrageOpportunities(tradeSizeUsd = 5000.0)
        val opp = opportunities.first()
        val execResult = com.example.engine.CexArbitrageEngine.executeArbitrage(
            opportunity = opp,
            tradeSizeUsd = 5000.0,
            environment = com.example.data.model.CexEnvironment.DEMO
        )
        assertTrue(execResult.isSuccess)
        assertEquals(5000.0, execResult.tradeSizeUsd, 0.001)
        assertTrue(execResult.executionLatencyMs > 0)
    }

    @Test
    fun testCexBalanceSheetAndHistory() {
        val sheet = com.example.engine.CexArbitrageEngine.getDefaultBalanceSheet()
        assertEquals(14, sheet.daysRunning)
        assertEquals(5, sheet.exchangeBalances.size)
        assertTrue(sheet.initialCapitalUsdt >= 90000.0)
        assertTrue(sheet.currentNavUsdt > sheet.initialCapitalUsdt)
        assertTrue(sheet.totalNetPnlUsdt > 0.0)
        assertTrue(sheet.winRatePct > 95.0)

        // Verify fees breakdown
        val fees = sheet.feesBreakdown
        assertTrue(fees.totalTakerFeesUsd > 0)
        assertTrue(fees.totalSlippageCostUsd > 0)
        assertTrue(fees.totalNetworkRebalanceFeesUsd > 0)
        assertTrue(fees.grossProfitUsd > fees.netProfitUsd)

        // Verify trade history
        val history = com.example.engine.CexArbitrageEngine.getDefaultCexTradeHistory()
        assertTrue(history.isNotEmpty())
        assertTrue(history.any { it.isWin })
        assertTrue(history.any { !it.isWin }) // Has at least one loss from slippage drag
        assertTrue(history.any { it.symbol == "BTC/USDT" })
        assertTrue(history.any { it.symbol == "SOL/USDT" })
    }
}
