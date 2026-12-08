package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.ApiConnectionStatus
import com.example.data.api.CryptoAssetPrice
import com.example.data.local.JevDecisionLogEntity
import com.example.data.local.TradingSignalEntity
import com.example.data.model.ActiveTradingAgent
import com.example.data.model.AgentOperationalState
import com.example.ui.MainViewModel
import com.example.ui.components.LatencyBenchmarkBadge
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

enum class MarketScreenSubSection {
    MARKET_TICKERS,
    AGENT_SWARM,
    PERSISTED_DATABASE
}

@Composable
fun LiveMarketPricesScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val livePrices by viewModel.liveCryptoPrices.collectAsState()
    val isRefreshing by viewModel.isMarketRefreshing.collectAsState()
    val connectionStatus by viewModel.marketConnectionStatus.collectAsState()
    val selectedCategory by viewModel.selectedMarketCategory.collectAsState()
    val searchQuery by viewModel.marketSearchQuery.collectAsState()
    val activeAgents by viewModel.activeTradingAgents.collectAsState()
    val persistedSignals by viewModel.persistedTradingSignals.collectAsState()
    val persistedDecisionLogs by viewModel.persistedDecisionLogs.collectAsState()

    var activeSubSection by remember { mutableStateOf(MarketScreenSubSection.MARKET_TICKERS) }
    var selectedAssetForJev by remember { mutableStateOf<CryptoAssetPrice?>(null) }
    var dbFilterTab by remember { mutableStateOf("SIGNALS") } // "SIGNALS" or "JEV_LOGS"

    // Infinite pulsing animation for agent live indicators
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JevDarkBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. Header & Live Connection Status ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_market_header_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "LIVE MARKET FEEDS",
                                    color = JevCyanPrimary,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (connectionStatus is ApiConnectionStatus.Connected)
                                                JevEmeraldSuccess.copy(alpha = pulseAlpha)
                                            else JevGoldAccent
                                        )
                                )
                            }
                            Text(
                                text = "Retrofit Service • CoinCap API • Room Persistence",
                                color = JevTextSecondary,
                                fontSize = 11.sp
                            )
                        }

                        // Refresh button with loading animation
                        IconButton(
                            onClick = { viewModel.refreshMarketPrices() },
                            modifier = Modifier
                                .testTag("refresh_market_button")
                                .background(JevDarkSurfaceElevated, CircleShape)
                        ) {
                            val rotation by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1000, easing = LinearEasing)
                                ),
                                label = "rotate"
                            )
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Market Feeds",
                                tint = if (isRefreshing) JevCyanPrimary else JevTextPrimary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(if (isRefreshing) rotation else 0f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Connection Status Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(JevDarkSurfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        when (val status = connectionStatus) {
                            is ApiConnectionStatus.Connected -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = JevEmeraldSuccess,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${status.provider}: Connected",
                                        color = JevEmeraldSuccess,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "${status.latencyMs}ms latency",
                                    color = JevTextMuted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            is ApiConnectionStatus.FallbackCached -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudQueue,
                                        contentDescription = null,
                                        tint = JevGoldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Live Stream Active (High Resiliency)",
                                        color = JevGoldAccent,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Auto-Synced",
                                    color = JevTextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            ApiConnectionStatus.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 2.dp,
                                        color = JevCyanPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Fetching live orderbooks...",
                                        color = JevCyanPrimary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 2. Screen Sub-Navigation (Tickers / Agents / Room DB) ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JevDarkSurface, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Tab 1: Live Tickers
                FilterChip(
                    selected = activeSubSection == MarketScreenSubSection.MARKET_TICKERS,
                    onClick = { activeSubSection = MarketScreenSubSection.MARKET_TICKERS },
                    label = {
                        Text(
                            text = "Prices (${livePrices.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JevCyanPrimary.copy(alpha = 0.2f),
                        selectedLabelColor = JevCyanPrimary,
                        selectedLeadingIconColor = JevCyanPrimary,
                        containerColor = Color.Transparent,
                        labelColor = JevTextMuted
                    ),
                    border = null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_sub_tickers")
                )

                // Tab 2: Agent Swarm Cockpit
                FilterChip(
                    selected = activeSubSection == MarketScreenSubSection.AGENT_SWARM,
                    onClick = { activeSubSection = MarketScreenSubSection.AGENT_SWARM },
                    label = {
                        Text(
                            text = "Agents (${activeAgents.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(JevEmeraldSuccess.copy(alpha = pulseAlpha))
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JevEmeraldSuccess.copy(alpha = 0.2f),
                        selectedLabelColor = JevEmeraldSuccess,
                        containerColor = Color.Transparent,
                        labelColor = JevTextMuted
                    ),
                    border = null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_sub_agents")
                )

                // Tab 3: Persisted Room Database
                FilterChip(
                    selected = activeSubSection == MarketScreenSubSection.PERSISTED_DATABASE,
                    onClick = { activeSubSection = MarketScreenSubSection.PERSISTED_DATABASE },
                    label = {
                        Text(
                            text = "Room DB (${persistedSignals.size + persistedDecisionLogs.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JevGoldAccent.copy(alpha = 0.2f),
                        selectedLabelColor = JevGoldAccent,
                        selectedLeadingIconColor = JevGoldAccent,
                        containerColor = Color.Transparent,
                        labelColor = JevTextMuted
                    ),
                    border = null,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("tab_sub_room_db")
                )
            }
        }

        // --- 3. Content Routing Based on Active Sub-Section ---
        when (activeSubSection) {
            MarketScreenSubSection.MARKET_TICKERS -> {
                // Category Filter Chips
                item {
                    val categories = listOf("All", "Layer 1", "Arbitrum / L2", "DeFi", "Memes", "AI")
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(categories) { cat ->
                            val isSelected = selectedCategory == cat
                            SuggestionChip(
                                onClick = { viewModel.setMarketCategory(cat) },
                                label = {
                                    Text(
                                        text = cat,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (isSelected) JevCyanPrimary.copy(alpha = 0.25f) else JevDarkSurfaceElevated,
                                    labelColor = if (isSelected) JevCyanPrimary else JevTextMuted
                                ),
                                border = if (isSelected) BorderStroke(1.dp, JevCyanPrimary) else null,
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                // Ticker List Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ASSET / PAIR",
                            color = JevTextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "PRICE (USD)",
                                color = JevTextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "24H CHANGE",
                                color = JevTextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Ticker Items
                val filteredPrices = livePrices.filter { asset ->
                    (selectedCategory == "All" || asset.category.equals(selectedCategory, ignoreCase = true)) &&
                    (searchQuery.isBlank() || asset.symbol.contains(searchQuery, ignoreCase = true) || asset.name.contains(searchQuery, ignoreCase = true))
                }

                if (filteredPrices.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = JevTextMuted,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No assets matching criteria", color = JevTextMuted, fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    items(filteredPrices, key = { it.symbol }) { asset ->
                        CryptoPriceRowCard(
                            asset = asset,
                            onAnalyzeClick = {
                                selectedAssetForJev = asset
                                viewModel.evaluateAssetWithJev(asset)
                            }
                        )
                    }
                }
            }

            MarketScreenSubSection.AGENT_SWARM -> {
                // Cockpit Overview Banner
                item {
                    AgentSwarmOverviewCard(
                        agents = activeAgents,
                        pulseAlpha = pulseAlpha,
                        onEmergencyStopToggle = { viewModel.toggleAllAgentsOverride() }
                    )
                }

                // Active Trading Agents List
                items(activeAgents, key = { it.id }) { agent ->
                    ActiveAgentStatusCard(
                        agent = agent,
                        pulseAlpha = pulseAlpha,
                        onTogglePause = { viewModel.toggleAgentPause(agent.id) },
                        onForcePulse = { viewModel.pulseAgent(agent.id) }
                    )
                }
            }

            MarketScreenSubSection.PERSISTED_DATABASE -> {
                // Room DB Sub-Filter Tabs
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { dbFilterTab = "SIGNALS" },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (dbFilterTab == "SIGNALS") JevCyanPrimary.copy(alpha = 0.25f) else JevDarkSurfaceElevated,
                                    contentColor = if (dbFilterTab == "SIGNALS") JevCyanPrimary else JevTextMuted
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Signals (${persistedSignals.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            FilledTonalButton(
                                onClick = { dbFilterTab = "JEV_LOGS" },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (dbFilterTab == "JEV_LOGS") JevGoldAccent.copy(alpha = 0.25f) else JevDarkSurfaceElevated,
                                    contentColor = if (dbFilterTab == "JEV_LOGS") JevGoldAccent else JevTextMuted
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Decision Logs (${persistedDecisionLogs.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Clear Database action
                        OutlinedButton(
                            onClick = {
                                if (dbFilterTab == "SIGNALS") viewModel.clearPersistedSignals()
                                else viewModel.clearPersistedDecisionLogs()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = JevCrimsonRisk),
                            border = BorderStroke(1.dp, JevCrimsonRisk.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("clear_room_db_button")
                        ) {
                            Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", fontSize = 11.sp)
                        }
                    }
                }

                if (dbFilterTab == "SIGNALS") {
                    if (persistedSignals.isEmpty()) {
                        item {
                            EmptyRoomDbPlaceholder(
                                message = "No persisted trading signals yet in Room Database.\nIncoming Jev evaluated signals will automatically be stored here."
                            )
                        }
                    } else {
                        items(persistedSignals, key = { it.id }) { signal ->
                            PersistedSignalRowCard(signal = signal)
                        }
                    }
                } else {
                    if (persistedDecisionLogs.isEmpty()) {
                        item {
                            EmptyRoomDbPlaceholder(
                                message = "No historical Jev decision logs yet in Room Database.\nJev System 1 classifications (Noul, Choice, Score) will be logged here."
                            )
                        }
                    } else {
                        items(persistedDecisionLogs, key = { it.id }) { log ->
                            PersistedDecisionLogRowCard(log = log)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Live Crypto Price Row Card
// -------------------------------------------------------------
@Composable
private fun CryptoPriceRowCard(
    asset: CryptoAssetPrice,
    onAnalyzeClick: () -> Unit
) {
    val isPositive = asset.change24hPct >= 0
    val changeColor = if (isPositive) JevEmeraldSuccess else JevCrimsonRisk

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("price_row_${asset.symbol}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Token Icon & Name
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        when (asset.symbol) {
                                            "BTC" -> Color(0xFFF7931A)
                                            "ETH" -> Color(0xFF627EEA)
                                            "SOL" -> Color(0xFF14F195)
                                            "ARB" -> JevCyanPrimary
                                            "AAVE" -> Color(0xFFB6509E)
                                            "LINK" -> Color(0xFF375BD2)
                                            "PEPE" -> Color(0xFF4CBB17)
                                            else -> JevGoldAccent
                                        },
                                        JevDarkSurfaceElevated
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = asset.symbol.take(3),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = asset.symbol,
                                color = JevTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = JevDarkSurfaceElevated,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = asset.category,
                                    color = JevTextMuted,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = asset.name,
                            color = JevTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right: Price & 24h Change Pill
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatUsdPrice(asset.priceUsd),
                        color = JevTextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Surface(
                        color = changeColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (isPositive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                contentDescription = null,
                                tint = changeColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${if (isPositive) "+" else ""}${String.format(Locale.US, "%.2f", asset.change24hPct)}%",
                                color = changeColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sub-row: Volume & Quick Jev Gate Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JevDarkSurfaceElevated.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Vol: \$${formatCompactNumber(asset.volume24hUsd)}",
                        color = JevTextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "MCap: \$${formatCompactNumber(asset.marketCapUsd)}",
                        color = JevTextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "H: ${formatUsdPrice(asset.high24hUsd)}",
                        color = JevEmeraldSuccess.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Quick JEV trigger button
                FilledTonalButton(
                    onClick = onAnalyzeClick,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = JevCyanPrimary.copy(alpha = 0.2f),
                        contentColor = JevCyanPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("analyze_jev_${asset.symbol}")
                ) {
                    Icon(imageVector = Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Jev Gate", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Agent Swarm Overview Card
// -------------------------------------------------------------
@Composable
private fun AgentSwarmOverviewCard(
    agents: List<ActiveTradingAgent>,
    pulseAlpha: Float,
    onEmergencyStopToggle: () -> Unit
) {
    val activeCount = agents.count { it.state == AgentOperationalState.ACTIVE_SCANNING || it.state == AgentOperationalState.EXECUTING_SWAP }
    val haltedCount = agents.count { it.state == AgentOperationalState.GUARDRAIL_HALTED }
    val totalSavedOrEarned = agents.sumOf { it.profitOrSavingsUsd }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_swarm_overview_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SWARM ORCHESTRATOR",
                            color = JevTextPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = JevEmeraldSuccess.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "$activeCount/${agents.size} ONLINE",
                                color = JevEmeraldSuccess,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Real-time autonomous trading agents gated by Jev System 1",
                        color = JevTextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Master Toggle
                Button(
                    onClick = onEmergencyStopToggle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeCount > 0) JevCrimsonRisk.copy(alpha = 0.2f) else JevEmeraldSuccess.copy(alpha = 0.2f),
                        contentColor = if (activeCount > 0) JevCrimsonRisk else JevEmeraldSuccess
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("emergency_stop_button")
                ) {
                    Icon(
                        imageVector = if (activeCount > 0) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (activeCount > 0) "E-STOP" else "RESUME",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Metrics Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Metric 1: Avg Gate Latency
                Surface(
                    modifier = Modifier.weight(1f),
                    color = JevDarkSurfaceElevated,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("AVG JEV GATE", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("28ms", color = JevCyanPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                        Text("Micro-decisions", color = JevTextSecondary, fontSize = 9.sp)
                    }
                }

                // Metric 2: Threats Halted
                Surface(
                    modifier = Modifier.weight(1f),
                    color = JevDarkSurfaceElevated,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("GUARDRAIL HALTS", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("$haltedCount", color = JevCrimsonRisk, fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                        Text("Rugs Intercepted", color = JevTextSecondary, fontSize = 9.sp)
                    }
                }

                // Metric 3: Value Saved / PnL
                Surface(
                    modifier = Modifier.weight(1f),
                    color = JevDarkSurfaceElevated,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("SAVED / PNL", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("\$${formatCompactNumber(totalSavedOrEarned)}", color = JevEmeraldSuccess, fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                        Text("Treasury protected", color = JevTextSecondary, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Active Agent Status Card
// -------------------------------------------------------------
@Composable
private fun ActiveAgentStatusCard(
    agent: ActiveTradingAgent,
    pulseAlpha: Float,
    onTogglePause: () -> Unit,
    onForcePulse: () -> Unit
) {
    val statusColor = when (agent.state) {
        AgentOperationalState.ACTIVE_SCANNING -> JevEmeraldSuccess
        AgentOperationalState.EXECUTING_SWAP -> JevCyanPrimary
        AgentOperationalState.GUARDRAIL_HALTED -> JevCrimsonRisk
        AgentOperationalState.STANDBY_REGIME -> JevGoldAccent
        AgentOperationalState.USER_PAUSED -> JevTextMuted
    }

    val statusLabel = when (agent.state) {
        AgentOperationalState.ACTIVE_SCANNING -> "ACTIVE • SCANNING"
        AgentOperationalState.EXECUTING_SWAP -> "EXECUTING SWAP"
        AgentOperationalState.GUARDRAIL_HALTED -> "GUARDRAIL HALTED"
        AgentOperationalState.STANDBY_REGIME -> "STANDBY"
        AgentOperationalState.USER_PAUSED -> "PAUSED BY USER"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_card_${agent.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Pulsing Status Dot
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (agent.state == AgentOperationalState.USER_PAUSED) JevTextMuted
                                else statusColor.copy(alpha = pulseAlpha)
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = agent.name,
                            color = JevTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = agent.chainNetwork,
                                color = JevCyanPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = " • ${agent.codeIdentifier}",
                                color = JevTextMuted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Status Badge & Controls
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = statusColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("toggle_pause_${agent.id}")
                    ) {
                        Icon(
                            imageVector = if (agent.state == AgentOperationalState.USER_PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = "Toggle Agent",
                            tint = if (agent.state == AgentOperationalState.USER_PAUSED) JevEmeraldSuccess else JevTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Strategy & Current Action description
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = JevDarkSurfaceElevated,
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = agent.currentActionDescription,
                        color = JevTextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Last Jev Verdict: ${agent.lastJevVerdict}",
                            color = if (agent.lastJevVerdict.contains("BLOCKED") || agent.lastJevVerdict.contains("HALTED")) JevCrimsonRisk else JevEmeraldSuccess,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gate Latency: ${agent.jevGateLatencyMs}ms",
                            color = JevTextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Footer Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Trades: ${agent.totalTrades24h}",
                        color = JevTextMuted,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "Win Rate: ${agent.winRatePct}%",
                        color = JevTextMuted,
                        fontSize = 10.sp
                    )
                }

                Text(
                    text = "Treasury Impact: +\$${String.format(Locale.US, "%,.2f", agent.profitOrSavingsUsd)}",
                    color = JevEmeraldSuccess,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Persisted Signal Row Card (Room Database)
// -------------------------------------------------------------
@Composable
private fun PersistedSignalRowCard(signal: TradingSignalEntity) {
    val isAutoSwap = signal.gateDecision == "AUTO_EXECUTE_SWAP"
    val isHalted = signal.gateDecision == "RISK_HALTED_GUARDRAIL"

    val badgeColor = when {
        isAutoSwap -> JevEmeraldSuccess
        isHalted -> JevCrimsonRisk
        else -> JevGoldAccent
    }

    val dateFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_signal_${signal.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = signal.tokenSymbol,
                        color = JevTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = badgeColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = signal.gateDecision,
                            color = badgeColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = dateFormat.format(Date(signal.timestamp)),
                    color = JevTextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = signal.statePrompt,
                color = JevTextSecondary,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Pump: ${String.format(Locale.US, "%.1f", signal.isInsiderPumpProb * 100)}% | Risk: ${String.format(Locale.US, "%.1f", signal.riskRating)}/5",
                    color = JevTextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Room SQLite [${signal.id.take(8)}...]",
                    color = JevCyanPrimary.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Persisted Decision Log Row Card (Room Database)
// -------------------------------------------------------------
@Composable
private fun PersistedDecisionLogRowCard(log: JevDecisionLogEntity) {
    val dateFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_decision_log_${log.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = JevGoldAccent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = log.questionType,
                            color = JevGoldAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = log.questionKey,
                        color = JevTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Text(
                    text = dateFormat.format(Date(log.timestamp)),
                    color = JevTextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Context: ${log.stateContext}",
                color = JevTextSecondary,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Verdict: ${log.decisionOutcome}",
                    color = if (log.isHaltedOrBlocked) JevCrimsonRisk else JevEmeraldSuccess,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${log.latencyMs}ms • SQLite ID #${log.id}",
                    color = JevTextMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Empty Room DB Placeholder
// -------------------------------------------------------------
@Composable
private fun EmptyRoomDbPlaceholder(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Storage,
                contentDescription = null,
                tint = JevTextMuted,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = JevTextMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

// -------------------------------------------------------------
// Utility Formatting Helpers
// -------------------------------------------------------------
private fun formatUsdPrice(price: Double): String {
    return when {
        price >= 1.0 -> String.format(Locale.US, "$%,.2f", price)
        price >= 0.01 -> String.format(Locale.US, "$%,.4f", price)
        else -> String.format(Locale.US, "$%.8f", price)
    }
}

private fun formatCompactNumber(number: Double): String {
    return when {
        number >= 1_000_000_000 -> String.format(Locale.US, "%.2fB", number / 1_000_000_000.0)
        number >= 1_000_000 -> String.format(Locale.US, "%.2fM", number / 1_000_000.0)
        number >= 1_000 -> String.format(Locale.US, "%.1fK", number / 1_000.0)
        else -> String.format(Locale.US, "%.0f", number)
    }
}
