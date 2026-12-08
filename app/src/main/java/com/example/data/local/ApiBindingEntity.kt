package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "api_bindings")
data class ApiBindingEntity(
    @PrimaryKey
    val id: String, // e.g., "nansen", "arkham", "jev", "alchemy", "wallet_evm", "wallet_sol", "database_sync", "etherscan"
    val serviceName: String,
    val serviceCategory: String, // "AI_ANALYTICS", "ENGINE", "RPC_NODE", "WALLET", "DATABASE", "SCANNER"
    val apiKeyOrEndpoint: String,
    val secondaryConfig: String = "", // e.g. Network, Chain ID, or Webhook Secret
    val isBound: Boolean = false,
    val connectionStatus: String = "UNBOUND", // "CONNECTED", "UNBOUND", "TESTING", "FAILED"
    val latencyMs: Long = 0,
    val lastCheckedTimestamp: Long = 0,
    val notes: String = "",
    val docsUrl: String = ""
)
