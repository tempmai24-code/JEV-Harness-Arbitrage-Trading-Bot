package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BinanceTicker24hrDto(
    @Json(name = "symbol") val symbol: String = "",
    @Json(name = "priceChangePercent") val priceChangePercent: String? = null,
    @Json(name = "lastPrice") val lastPrice: String = "0.0",
    @Json(name = "highPrice") val highPrice: String? = null,
    @Json(name = "lowPrice") val lowPrice: String? = null,
    @Json(name = "volume") val volume: String? = null,
    @Json(name = "quoteVolume") val quoteVolume: String? = null
)

/**
 * Domain model representing clean, validated real-time crypto market data
 * used across the UI and trading agents.
 */
data class CryptoAssetPrice(
    val id: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val change24hPct: Double,
    val volume24hUsd: Double,
    val marketCapUsd: Double,
    val high24hUsd: Double,
    val low24hUsd: Double,
    val category: String, // "Layer 1", "Arbitrum / L2", "DeFi", "Memes", "AI"
    val lastUpdatedMillis: Long = System.currentTimeMillis(),
    val isLiveApiSource: Boolean = true
)
