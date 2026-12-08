package com.example.data.api

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface CryptoMarketApiService {

    @GET("api/v3/ticker/24hr")
    suspend fun get24hrTickers(
        @Query("symbols") symbols: String
    ): Response<List<BinanceTicker24hrDto>>

    @GET("api/v3/ticker/24hr")
    suspend fun getSingle24hrTicker(
        @Query("symbol") symbol: String
    ): Response<BinanceTicker24hrDto>

    companion object {
        const val BINANCE_VISION_BASE_URL = "https://data-api.binance.vision/"
        const val BINANCE_PRIMARY_BASE_URL = "https://api.binance.com/"

        fun create(baseUrl: String = BINANCE_VISION_BASE_URL): CryptoMarketApiService {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.NONE
            }

            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor(loggingInterceptor)
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .writeTimeout(8, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()

            return retrofit.create(CryptoMarketApiService::class.java)
        }
    }
}

interface CoinGeckoApiService {
    @GET("api/v3/simple/price")
    suspend fun getSimplePrices(
        @Query("ids") ids: String,
        @Query("vs_currencies") vsCurrencies: String = "usd",
        @Query("include_24hr_change") include24hrChange: Boolean = true,
        @Query("include_24hr_vol") include24hrVol: Boolean = true
    ): Response<Map<String, Map<String, Double>>>

    companion object {
        const val COINGECKO_BASE_URL = "https://api.coingecko.com/"

        fun create(): CoinGeckoApiService {
            val okHttpClient = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(COINGECKO_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(CoinGeckoApiService::class.java)
        }
    }
}
