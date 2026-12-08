package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey
    val id: String = "primary_trader",
    val username: String = "Satoshi_Quant",
    val email: String = "quant.trader@jev.network",
    val accountTier: String = "Pro Trader", // "Pro Trader", "Institutional Fund", "DeGen Quant"
    val riskTolerance: String = "Moderate", // "Conservative", "Moderate", "Aggressive"
    val targetMonthlyReturnPct: Double = 25.0,
    val preferredCurrency: String = "USD",
    val boundEvmAddress: String = "0x71C...392B",
    val boundSolanaAddress: String = "7Xw...9KzM",
    val isLoggedIn: Boolean = true,
    val sessionToken: String = "sess_jev_alpha_9942",
    val lastLoginTimestamp: Long = System.currentTimeMillis(),
    val maxDrawdownLimitPct: Double = 5.0,
    val isTwoFactorEnabled: Boolean = true
)
