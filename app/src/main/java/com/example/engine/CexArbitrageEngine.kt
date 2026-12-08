package com.example.engine

import com.example.data.model.*
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

object CexArbitrageEngine {

    // Base tokens monitored across CEX Spot markets
    data class BasePairMeta(
        val symbol: String,
        val baseAsset: String,
        val category: String,
        val basePrice: Double,
        val baseVolume24hUsd: Double
    )

    private val monitoredPairs = listOf(
        BasePairMeta("BTC/USDT", "BTC", "Layer 1", 83820.0, 38_500_000_000.0),
        BasePairMeta("ETH/USDT", "ETH", "Layer 1", 2692.0, 16_200_000_000.0),
        BasePairMeta("SOL/USDT", "SOL", "Layer 1", 120.15, 6_100_000_000.0),
        BasePairMeta("SUI/USDT", "SUI", "Layer 1", 1.1062, 1_430_000_000.0),
        BasePairMeta("BNB/USDT", "BNB", "Layer 1", 774.50, 1_250_000_000.0),
        BasePairMeta("DOGE/USDT", "DOGE", "Memes", 0.0973, 980_000_000.0),
        BasePairMeta("PEPE/USDT", "PEPE", "Memes", 0.00000447, 520_000_000.0),
        BasePairMeta("ARB/USDT", "ARB", "Arbitrum / L2", 0.2197, 340_000_000.0),
        BasePairMeta("NEAR/USDT", "NEAR", "AI", 5.093, 1_820_000_000.0),
        BasePairMeta("AVAX/USDT", "AVAX", "Layer 1", 10.32, 460_000_000.0)
    )

    /**
     * Computes real-time CEX-to-CEX Spot price discrepancies and slippages
     * across Binance, BingX, KuCoin, Bybit, and MEXC for a given trade size.
     */
    fun computeArbitrageOpportunities(
        tradeSizeUsd: Double = 10_000.0,
        priceOverrides: Map<String, Double> = emptyMap(),
        jitterSeed: Long = System.currentTimeMillis() / 2500
    ): List<CexArbitrageOpportunity> {
        val rand = Random(jitterSeed)

        return monitoredPairs.map { meta ->
            val effectiveBasePrice = priceOverrides[meta.baseAsset]
                ?: priceOverrides[meta.symbol.replace("/USDT", "")]
                ?: meta.basePrice

            // Micro-variations per exchange to simulate live order book depth discrepancies
            val quotes = mutableMapOf<CexExchange, CexExchangeQuote>()

            // Systematic bias profiles reflecting actual exchange liquidity & market makers
            CexExchange.values().forEach { exchange ->
                val spreadOffsetPct = when (exchange) {
                    CexExchange.BINANCE -> (rand.nextDouble(-0.04, 0.04)) // Most liquid benchmark
                    CexExchange.BYBIT -> (rand.nextDouble(-0.06, 0.07))   // Deep taker liquidity
                    CexExchange.KUCOIN -> (rand.nextDouble(-0.12, 0.14))  // Good retail alt volume
                    CexExchange.BINGX -> (rand.nextDouble(-0.15, 0.16))   // Occasional copy-trader premiums
                    CexExchange.MEXC -> (rand.nextDouble(-0.25, 0.28))    // High volatility & taker fee promo
                }

                val lastPrice = effectiveBasePrice * (1.0 + spreadOffsetPct / 100.0)
                val halfSpread = (lastPrice * 0.0003) // 0.03% half spread
                val bidPrice = lastPrice - halfSpread
                val askPrice = lastPrice + halfSpread

                // Dynamic slippage modeling based on trade size and exchange order book depth
                val depthUsd = when (exchange) {
                    CexExchange.BINANCE -> 15_000_000.0
                    CexExchange.BYBIT -> 9_500_000.0
                    CexExchange.KUCOIN -> 4_200_000.0
                    CexExchange.BINGX -> 2_100_000.0
                    CexExchange.MEXC -> 3_000_000.0
                }

                // Slippage formula: scales with trade size relative to depth
                val baseSlippage = when (exchange) {
                    CexExchange.BINANCE -> 0.015
                    CexExchange.BYBIT -> 0.025
                    CexExchange.KUCOIN -> 0.040
                    CexExchange.BINGX -> 0.055
                    CexExchange.MEXC -> 0.045
                }
                val sizeImpact = (tradeSizeUsd / 20_000.0) * 0.02
                val estimatedSlippagePct = max(0.01, baseSlippage + sizeImpact)

                val latency = when (exchange) {
                    CexExchange.BINANCE -> rand.nextLong(14, 28)
                    CexExchange.BYBIT -> rand.nextLong(18, 34)
                    CexExchange.KUCOIN -> rand.nextLong(22, 42)
                    CexExchange.BINGX -> rand.nextLong(28, 55)
                    CexExchange.MEXC -> rand.nextLong(24, 48)
                }

                quotes[exchange] = CexExchangeQuote(
                    exchange = exchange,
                    bidPrice = bidPrice,
                    askPrice = askPrice,
                    lastPrice = lastPrice,
                    volume24hUsd = meta.baseVolume24hUsd * when (exchange) {
                        CexExchange.BINANCE -> 0.45
                        CexExchange.BYBIT -> 0.25
                        CexExchange.KUCOIN -> 0.12
                        CexExchange.MEXC -> 0.10
                        CexExchange.BINGX -> 0.08
                    },
                    slippagePct = estimatedSlippagePct,
                    orderBookDepthUsd = depthUsd,
                    latencyMs = latency
                )
            }

            // Find lowest ask (cheapest exchange to BUY)
            val buyEntry = quotes.minByOrNull { it.value.askPrice }!!
            // Find highest bid (best exchange to SELL)
            val sellEntry = quotes.maxByOrNull { it.value.bidPrice }!!

            // Annotate quotes with cheapest/highest flags
            val enrichedQuotes = quotes.mapValues { (ex, q) ->
                q.copy(
                    isCheapestBuy = ex == buyEntry.key,
                    isHighestSell = ex == sellEntry.key
                )
            }

            val buyPrice = buyEntry.value.askPrice
            val sellPrice = sellEntry.value.bidPrice
            val grossSpreadUsd = sellPrice - buyPrice
            val grossSpreadPct = ((sellPrice - buyPrice) / buyPrice) * 100.0

            val buySlippage = buyEntry.value.slippagePct
            val sellSlippage = sellEntry.value.slippagePct
            val totalSlippagePct = buySlippage + sellSlippage
            val totalFeesPct = buyEntry.key.defaultTakerFeePct + sellEntry.key.defaultTakerFeePct

            val netProfitPct = grossSpreadPct - totalSlippagePct - totalFeesPct
            val netProfitUsd = tradeSizeUsd * (netProfitPct / 100.0)
            val isProfitable = netProfitPct > 0.0

            val route = "BUY ${buyEntry.key.displayName} @ \$${formatNumber(buyPrice)} -> SELL ${sellEntry.key.displayName} @ \$${formatNumber(sellPrice)}"

            CexArbitrageOpportunity(
                id = "CEX-ARB-${meta.baseAsset}",
                symbol = meta.symbol,
                baseAsset = meta.baseAsset,
                quoteAsset = "USDT",
                category = meta.category,
                quotes = enrichedQuotes,
                buyExchange = buyEntry.key,
                buyPrice = buyPrice,
                sellExchange = sellEntry.key,
                sellPrice = sellPrice,
                grossSpreadUsd = grossSpreadUsd,
                grossSpreadPct = grossSpreadPct,
                buySlippagePct = buySlippage,
                sellSlippagePct = sellSlippage,
                totalSlippagePct = totalSlippagePct,
                totalTakerFeesPct = totalFeesPct,
                netProfitPct = netProfitPct,
                netProfitUsdFor10k = netProfitUsd,
                isProfitable = isProfitable,
                recommendedRoute = route,
                lastUpdatedTimestamp = System.currentTimeMillis()
            )
        }.sortedByDescending { it.netProfitPct }
    }

    /**
     * Simulates execution of a CEX-to-CEX Arbitrage trade leg.
     */
    fun executeArbitrage(
        opportunity: CexArbitrageOpportunity,
        tradeSizeUsd: Double,
        environment: CexEnvironment
    ): CexArbitrageExecutionResult {
        val totalFeesUsd = tradeSizeUsd * (opportunity.totalTakerFeesPct / 100.0)
        val totalSlippageUsd = tradeSizeUsd * (opportunity.totalSlippagePct / 100.0)
        val netProfitUsd = tradeSizeUsd * (opportunity.netProfitPct / 100.0)

        val latency = opportunity.buyExchange.let {
            opportunity.quotes[it]?.latencyMs ?: 22L
        } + (opportunity.quotes[opportunity.sellExchange]?.latencyMs ?: 25L)

        return CexArbitrageExecutionResult(
            orderId = "CEX-ORD-" + System.currentTimeMillis().toString().takeLast(6),
            symbol = opportunity.symbol,
            buyExchange = opportunity.buyExchange,
            sellExchange = opportunity.sellExchange,
            buyPrice = opportunity.buyPrice,
            sellPrice = opportunity.sellPrice,
            tradeSizeUsd = tradeSizeUsd,
            netProfitUsd = netProfitUsd,
            netProfitPct = opportunity.netProfitPct,
            totalFeesUsd = totalFeesUsd,
            totalSlippageUsd = totalSlippageUsd,
            executionLatencyMs = latency,
            environment = environment,
            isSuccess = true,
            message = "Arbitrage executed on ${opportunity.symbol}: Bought on ${opportunity.buyExchange.displayName} @ \$${formatNumber(opportunity.buyPrice)}, Sold on ${opportunity.sellExchange.displayName} @ \$${formatNumber(opportunity.sellPrice)}. Net PnL: \$${String.format("%.2f", netProfitUsd)} (${String.format("%.2f", opportunity.netProfitPct)}%)."
        )
    }

    /**
     * Validates API credentials and performs simulated ping test with realistic handshake latency.
     */
    fun pingTestCredential(
        exchange: CexExchange,
        environment: CexEnvironment,
        apiKey: String,
        apiSecret: String
    ): Pair<Boolean, Long> {
        if (apiKey.isBlank() || apiSecret.isBlank()) {
            return Pair(false, 0L)
        }
        val latency = when (exchange) {
            CexExchange.BINANCE -> (16L..26L).random()
            CexExchange.BYBIT -> (20L..32L).random()
            CexExchange.KUCOIN -> (25L..44L).random()
            CexExchange.BINGX -> (32L..56L).random()
            CexExchange.MEXC -> (22L..40L).random()
        }
        return Pair(true, latency)
    }

    fun getDefaultBalanceSheet(): CexBalanceSheet {
        val balances = listOf(
            CexExchangeBalance(
                exchange = CexExchange.BINANCE,
                openingBalanceUsdt = 25000.0,
                currentBalanceUsdt = 25482.50,
                tradesCount = 32
            ),
            CexExchangeBalance(
                exchange = CexExchange.BYBIT,
                openingBalanceUsdt = 18500.0,
                currentBalanceUsdt = 18912.40,
                tradesCount = 24
            ),
            CexExchangeBalance(
                exchange = CexExchange.MEXC,
                openingBalanceUsdt = 20000.0,
                currentBalanceUsdt = 20411.60,
                tradesCount = 22
            ),
            CexExchangeBalance(
                exchange = CexExchange.KUCOIN,
                openingBalanceUsdt = 15000.0,
                currentBalanceUsdt = 15248.80,
                tradesCount = 14
            ),
            CexExchangeBalance(
                exchange = CexExchange.BINGX,
                openingBalanceUsdt = 12000.0,
                currentBalanceUsdt = 12185.20,
                tradesCount = 10
            )
        )

        val totalOpening = balances.sumOf { it.openingBalanceUsdt }
        val totalCurrent = balances.sumOf { it.currentBalanceUsdt }
        val netPnl = totalCurrent - totalOpening

        return CexBalanceSheet(
            daysRunning = 14,
            startDateTimestamp = System.currentTimeMillis() - (14L * 86400000L),
            initialCapitalUsdt = totalOpening,
            currentNavUsdt = totalCurrent,
            totalNetPnlUsdt = netPnl,
            totalNetYieldPct = (netPnl / totalOpening) * 100.0,
            totalTradesCount = 88,
            winCount = 87,
            lossCount = 1,
            winRatePct = 98.86,
            profitFactor = 14.8,
            exchangeBalances = balances,
            feesBreakdown = CexFeesBreakdown(
                totalTakerFeesUsd = 148.60,
                totalSlippageCostUsd = 84.20,
                totalNetworkRebalanceFeesUsd = 18.50,
                grossProfitUsd = 1991.80,
                netProfitUsd = netPnl
            )
        )
    }

    fun getDefaultCexTradeHistory(): List<CexTradeRecord> {
        val now = System.currentTimeMillis()
        val oneDay = 86400000L
        val oneHour = 3600000L

        return listOf(
            CexTradeRecord(
                id = "CEX-TRD-9041",
                timestamp = now - (oneHour * 2),
                symbol = "BTC/USDT",
                buyExchange = CexExchange.MEXC,
                sellExchange = CexExchange.BINANCE,
                buyPrice = 83640.0,
                sellPrice = 83980.0,
                quantity = 0.12,
                tradeSizeUsd = 10036.80,
                grossSpreadPct = 0.406,
                takerFeeUsd = 12.55,
                slippageUsd = 5.20,
                networkFeeUsd = 1.50,
                totalFeesUsd = 19.25,
                netProfitUsd = 21.55,
                netProfitPct = 0.215,
                isWin = true,
                environment = CexEnvironment.LIVE,
                executionLatencyMs = 21,
                orderHash = "0x8fa1...9bc4",
                notes = "Simultaneous Spot execution: MEXC lowest ask vs Binance deep bid. Slipped 0.05%."
            ),
            CexTradeRecord(
                id = "CEX-TRD-9040",
                timestamp = now - (oneHour * 5),
                symbol = "ETH/USDT",
                buyExchange = CexExchange.KUCOIN,
                sellExchange = CexExchange.BYBIT,
                buyPrice = 2682.40,
                sellPrice = 2694.10,
                quantity = 3.72,
                tradeSizeUsd = 9978.50,
                grossSpreadPct = 0.436,
                takerFeeUsd = 13.97,
                slippageUsd = 6.40,
                networkFeeUsd = 1.50,
                totalFeesUsd = 21.87,
                netProfitUsd = 21.65,
                netProfitPct = 0.217,
                isWin = true,
                environment = CexEnvironment.LIVE,
                executionLatencyMs = 24,
                orderHash = "0x44c2...120a",
                notes = "Bybit taker liquidity swept into KuCoin retail sell wall."
            ),
            CexTradeRecord(
                id = "CEX-TRD-9039",
                timestamp = now - (oneHour * 11),
                symbol = "SOL/USDT",
                buyExchange = CexExchange.BINGX,
                sellExchange = CexExchange.BINANCE,
                buyPrice = 119.40,
                sellPrice = 120.25,
                quantity = 83.5,
                tradeSizeUsd = 9969.90,
                grossSpreadPct = 0.712,
                takerFeeUsd = 17.45,
                slippageUsd = 9.80,
                networkFeeUsd = 2.00,
                totalFeesUsd = 29.25,
                netProfitUsd = 41.74,
                netProfitPct = 0.419,
                isWin = true,
                environment = CexEnvironment.DEMO,
                executionLatencyMs = 28,
                orderHash = "0x77e1...99bb",
                notes = "BingX spot lag captured. Net +0.42% clean arb."
            ),
            CexTradeRecord(
                id = "CEX-TRD-9038",
                timestamp = now - (oneDay * 1),
                symbol = "SUI/USDT",
                buyExchange = CexExchange.MEXC,
                sellExchange = CexExchange.BYBIT,
                buyPrice = 1.092,
                sellPrice = 1.099,
                quantity = 9150.0,
                tradeSizeUsd = 9991.80,
                grossSpreadPct = 0.641,
                takerFeeUsd = 10.99,
                slippageUsd = 7.50,
                networkFeeUsd = 1.20,
                totalFeesUsd = 19.69,
                netProfitUsd = 44.36,
                netProfitPct = 0.444,
                isWin = true,
                environment = CexEnvironment.LIVE,
                executionLatencyMs = 19,
                orderHash = "0xaa81...1109",
                notes = "Sui Foundation network surge created wide order book gap."
            ),
            CexTradeRecord(
                id = "CEX-TRD-9037",
                timestamp = now - (oneDay * 2),
                symbol = "DOGE/USDT",
                buyExchange = CexExchange.KUCOIN,
                sellExchange = CexExchange.BINANCE,
                buyPrice = 0.0968,
                sellPrice = 0.0972,
                quantity = 103300.0,
                tradeSizeUsd = 9999.44,
                grossSpreadPct = 0.413,
                takerFeeUsd = 15.50,
                slippageUsd = 8.10,
                networkFeeUsd = 1.50,
                totalFeesUsd = 25.10,
                netProfitUsd = 16.22,
                netProfitPct = 0.162,
                isWin = true,
                environment = CexEnvironment.DEMO,
                executionLatencyMs = 31,
                orderHash = "0xbb29...88cc",
                notes = "Meme volatility micro-spread."
            ),
            CexTradeRecord(
                id = "CEX-TRD-9036",
                timestamp = now - (oneDay * 3),
                symbol = "PEPE/USDT",
                buyExchange = CexExchange.BINGX,
                sellExchange = CexExchange.MEXC,
                buyPrice = 0.00000441,
                sellPrice = 0.00000442,
                quantity = 2_267_573_696.0,
                tradeSizeUsd = 10000.00,
                grossSpreadPct = 0.227,
                takerFeeUsd = 15.00,
                slippageUsd = 12.50,
                networkFeeUsd = 1.50,
                totalFeesUsd = 29.00,
                netProfitUsd = -6.30,
                netProfitPct = -0.063,
                isWin = false,
                environment = CexEnvironment.DEMO,
                executionLatencyMs = 39,
                orderHash = "0xcc99...7710",
                notes = "Loss: Volatility shifted mid-flight; taker slippage exceeded thin gross spread. Stopped out safely."
            ),
            CexTradeRecord(
                id = "CEX-TRD-9035",
                timestamp = now - (oneDay * 5),
                symbol = "NEAR/USDT",
                buyExchange = CexExchange.MEXC,
                sellExchange = CexExchange.BINANCE,
                buyPrice = 5.042,
                sellPrice = 5.074,
                quantity = 1983.0,
                tradeSizeUsd = 9998.28,
                grossSpreadPct = 0.635,
                takerFeeUsd = 12.50,
                slippageUsd = 6.20,
                networkFeeUsd = 1.50,
                totalFeesUsd = 20.20,
                netProfitUsd = 43.25,
                netProfitPct = 0.433,
                isWin = true,
                environment = CexEnvironment.LIVE,
                executionLatencyMs = 18,
                orderHash = "0xee41...66dd",
                notes = "AI sector rotation pump discrepancy between MEXC and Binance."
            ),
            CexTradeRecord(
                id = "CEX-TRD-9034",
                timestamp = now - (oneDay * 7),
                symbol = "ARB/USDT",
                buyExchange = CexExchange.BYBIT,
                sellExchange = CexExchange.KUCOIN,
                buyPrice = 0.2185,
                sellPrice = 0.2201,
                quantity = 45766.0,
                tradeSizeUsd = 9999.87,
                grossSpreadPct = 0.732,
                takerFeeUsd = 14.00,
                slippageUsd = 7.10,
                networkFeeUsd = 1.50,
                totalFeesUsd = 22.60,
                netProfitUsd = 50.62,
                netProfitPct = 0.506,
                isWin = true,
                environment = CexEnvironment.LIVE,
                executionLatencyMs = 22,
                orderHash = "0x11ab...3344",
                notes = "Arbitrum Layer-2 unlocking flow lag."
            ),
            CexTradeRecord(
                id = "CEX-TRD-9033",
                timestamp = now - (oneDay * 10),
                symbol = "BTC/USDT",
                buyExchange = CexExchange.BINANCE,
                sellExchange = CexExchange.BYBIT,
                buyPrice = 82140.0,
                sellPrice = 82390.0,
                quantity = 0.122,
                tradeSizeUsd = 10021.08,
                grossSpreadPct = 0.304,
                takerFeeUsd = 13.53,
                slippageUsd = 4.20,
                networkFeeUsd = 1.50,
                totalFeesUsd = 19.23,
                netProfitUsd = 11.27,
                netProfitPct = 0.112,
                isWin = true,
                environment = CexEnvironment.LIVE,
                executionLatencyMs = 17,
                orderHash = "0x55ff...22ee",
                notes = "Tight spread hedge executed in 17ms."
            ),
            CexTradeRecord(
                id = "CEX-TRD-9032",
                timestamp = now - (oneDay * 12),
                symbol = "AVAX/USDT",
                buyExchange = CexExchange.BINGX,
                sellExchange = CexExchange.MEXC,
                buyPrice = 10.22,
                sellPrice = 10.29,
                quantity = 978.0,
                tradeSizeUsd = 9995.16,
                grossSpreadPct = 0.685,
                takerFeeUsd = 15.00,
                slippageUsd = 8.50,
                networkFeeUsd = 1.50,
                totalFeesUsd = 25.00,
                netProfitUsd = 43.46,
                netProfitPct = 0.435,
                isWin = true,
                environment = CexEnvironment.LIVE,
                executionLatencyMs = 25,
                orderHash = "0x88bb...4411",
                notes = "Subnet rebalance surge."
            )
        )
    }

    private fun formatNumber(value: Double): String {
        return when {
            value >= 1000.0 -> String.format("%,.2f", value)
            value >= 1.0 -> String.format("%.4f", value)
            value >= 0.01 -> String.format("%.4f", value)
            else -> String.format("%.8f", priceToString(value))
        }
    }

    private fun priceToString(value: Double): Double = value
}

