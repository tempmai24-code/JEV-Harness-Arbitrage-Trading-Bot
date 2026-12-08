package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.*
import com.example.ui.MainViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

enum class CexScreenSubTab(val title: String) {
    LIVE_SCANNER("Live Arbitrage Desk"),
    TRADE_HISTORY("Trade History & Balance Sheet")
}

@Composable
fun CexMarketScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var currentSubTab by remember { mutableStateOf(CexScreenSubTab.LIVE_SCANNER) }

    val opportunities by viewModel.cexArbitragePairs.collectAsState()
    val credentials by viewModel.cexCredentials.collectAsState()
    val selectedEnv by viewModel.selectedCexEnvironment.collectAsState()
    val tradeSizeUsd by viewModel.selectedTradeSizeUsd.collectAsState()
    val categoryFilter by viewModel.selectedCexCategory.collectAsState()
    val searchQuery by viewModel.cexSearchQuery.collectAsState()
    val lastResult by viewModel.lastCexExecutionResult.collectAsState()
    val agents by viewModel.activeTradingAgents.collectAsState()

    // History & Balance Sheet states
    val tradeHistory by viewModel.cexTradeHistory.collectAsState()
    val balanceSheet by viewModel.cexBalanceSheet.collectAsState()
    val dateFilter by viewModel.cexHistoryDateFilter.collectAsState()
    val symbolFilter by viewModel.cexHistorySymbolFilter.collectAsState()
    val outcomeFilter by viewModel.cexHistoryOutcomeFilter.collectAsState()

    // The 5th Agent
    val cexAgent = agents.find { it.id == "agent_cex_arbitrageur" }

    var showBindDialog by remember { mutableStateOf(false) }
    var selectedArbitrageForExecution by remember { mutableStateOf<CexArbitrageOpportunity?>(null) }
    var expandedDetailsPairId by remember { mutableStateOf<String?>(null) }

    // Filter opportunities for Live Scanner
    val filteredOpportunities = remember(opportunities, categoryFilter, searchQuery) {
        opportunities.filter { opp ->
            val matchesCategory = when (categoryFilter) {
                "All" -> true
                "Profitable" -> opp.isProfitable
                else -> opp.category.equals(categoryFilter, ignoreCase = true)
            }
            val matchesSearch = searchQuery.isBlank() ||
                    opp.symbol.contains(searchQuery.trim(), ignoreCase = true) ||
                    opp.baseAsset.contains(searchQuery.trim(), ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    // Filter Trade History
    val now = System.currentTimeMillis()
    val filteredTradeHistory = remember(tradeHistory, dateFilter, symbolFilter, outcomeFilter) {
        tradeHistory.filter { trade ->
            val matchesDate = when (dateFilter) {
                "TODAY" -> (now - trade.timestamp) <= 86400000L
                "7DAYS" -> (now - trade.timestamp) <= (86400000L * 7L)
                "30DAYS" -> (now - trade.timestamp) <= (86400000L * 30L)
                else -> true
            }
            val matchesSymbol = when (symbolFilter) {
                "ALL" -> true
                else -> trade.symbol.contains(symbolFilter, ignoreCase = true)
            }
            val matchesOutcome = when (outcomeFilter) {
                "WIN" -> trade.isWin
                "LOSS" -> !trade.isWin
                else -> true
            }
            matchesDate && matchesSymbol && matchesOutcome
        }
    }

    val bestOpportunity = opportunities.firstOrNull { it.isProfitable } ?: opportunities.firstOrNull()
    val profitableCount = opportunities.count { it.isProfitable }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JevDarkBg)
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // -------------------------------------------------------------
        // 1. Top Sub-Navigation Selector: Live Desk vs Trade History
        // -------------------------------------------------------------
        item {
            Surface(
                color = JevDarkSurface,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, JevBorder),
                modifier = Modifier.fillMaxWidth().testTag("cex_sub_tab_row")
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CexScreenSubTab.values().forEach { tab ->
                        val isSelected = currentSubTab == tab
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { currentSubTab = tab }
                                .testTag("sub_tab_${tab.name.lowercase()}"),
                            color = if (isSelected) JevCyanPrimary.copy(alpha = 0.2f) else Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) JevCyanPrimary else Color.Transparent
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (tab == CexScreenSubTab.LIVE_SCANNER) Icons.Default.CompareArrows else Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = if (isSelected) JevCyanPrimary else JevTextMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.title,
                                    color = if (isSelected) JevCyanPrimary else JevTextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // 2. Action Bar: "+ Bind CEX API Credentials" & Mode Switch
        // -------------------------------------------------------------
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { showBindDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JevGoldAccent,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("btn_bind_cex_api")
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bind CEX API Credentials",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = JevDarkSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, JevBorder)
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        Surface(
                            color = if (selectedEnv == CexEnvironment.DEMO) JevGoldAccent else Color.Transparent,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .clickable { viewModel.setCexEnvironment(CexEnvironment.DEMO) }
                                .testTag("btn_cex_env_demo")
                        ) {
                            Text(
                                text = "DEMO",
                                color = if (selectedEnv == CexEnvironment.DEMO) Color.Black else JevTextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            color = if (selectedEnv == CexEnvironment.LIVE) JevEmeraldSuccess else Color.Transparent,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .clickable { viewModel.setCexEnvironment(CexEnvironment.LIVE) }
                                .testTag("btn_cex_env_live")
                        ) {
                            Text(
                                text = "LIVE",
                                color = if (selectedEnv == CexEnvironment.LIVE) Color.Black else JevTextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // SUBTAB 1: LIVE SCANNER & ARBITRAGE DESK
        // -------------------------------------------------------------
        if (currentSubTab == CexScreenSubTab.LIVE_SCANNER) {
            // Header Stats Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("cex_market_header_card"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(JevCyanPrimary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CurrencyExchange,
                                        contentDescription = "CEX Arbitrage",
                                        tint = JevCyanPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "CEX ARBITRAGE DESK",
                                        color = JevTextPrimary,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "Binance • BingX • KuCoin • Bybit • MEXC",
                                        color = JevTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Surface(
                                color = JevEmeraldSuccess.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(20.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, JevEmeraldSuccess.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(JevEmeraldSuccess)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "5 CEXs LIVE",
                                        color = JevEmeraldSuccess,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(modifier = Modifier.weight(1f), color = JevDarkSurfaceElevated, shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Best Spread", color = JevTextMuted, fontSize = 10.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (bestOpportunity != null) String.format("%+.2f%%", bestOpportunity.grossSpreadPct) else "+0.00%",
                                        color = if ((bestOpportunity?.grossSpreadPct ?: 0.0) > 0) JevCyanPrimary else JevTextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = bestOpportunity?.let { "${it.buyExchange.shortName} -> ${it.sellExchange.shortName}" } ?: "Scanning...",
                                        color = JevTextSecondary,
                                        fontSize = 9.sp,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(modifier = Modifier.weight(1f), color = JevDarkSurfaceElevated, shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Profitable Pairs", color = JevTextMuted, fontSize = 10.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$profitableCount / ${opportunities.size}",
                                        color = if (profitableCount > 0) JevEmeraldSuccess else JevGoldAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text("Net Spread > Fees", color = JevTextSecondary, fontSize = 9.sp)
                                }
                            }

                            Surface(modifier = Modifier.weight(1f), color = JevDarkSurfaceElevated, shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("CEX APIs Bound", color = JevTextMuted, fontSize = 10.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${credentials.size}/5",
                                        color = JevGoldAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text("${selectedEnv.name} Active", color = JevTextSecondary, fontSize = 9.sp)
                                }
                            }

                            Surface(modifier = Modifier.weight(1f), color = JevDarkSurfaceElevated, shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("24h Arb Profit", color = JevTextMuted, fontSize = 10.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val profitVal = cexAgent?.profitOrSavingsUsd ?: 1240.0
                                    Text(
                                        text = "$${String.format("%,.0f", profitVal)}",
                                        color = JevEmeraldSuccess,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text("Win: 98.9%", color = JevTextSecondary, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 5th Agent Mini-Cockpit
            if (cexAgent != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("agent_card_cex_arb"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = JevDarkSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, JevCyanPrimary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (cexAgent.state == AgentOperationalState.USER_PAUSED) JevTextMuted
                                                else JevEmeraldSuccess
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = cexAgent.name,
                                                color = JevTextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = JevCyanPrimary.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "AGENT 05",
                                                    color = JevCyanPrimary,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${cexAgent.chainNetwork} • ${cexAgent.codeIdentifier}",
                                            color = JevTextMuted,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (cexAgent.state == AgentOperationalState.ACTIVE_SCANNING) JevEmeraldSuccess.copy(alpha = 0.15f) else JevGoldAccent.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (cexAgent.state == AgentOperationalState.ACTIVE_SCANNING) "SCANNING" else cexAgent.state.name,
                                            color = if (cexAgent.state == AgentOperationalState.ACTIVE_SCANNING) JevEmeraldSuccess else JevGoldAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    IconButton(
                                        onClick = { viewModel.toggleAgentPause(cexAgent.id) },
                                        modifier = Modifier.size(28.dp).testTag("toggle_cex_agent")
                                    ) {
                                        Icon(
                                            imageVector = if (cexAgent.state == AgentOperationalState.USER_PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                                            contentDescription = "Toggle Agent",
                                            tint = if (cexAgent.state == AgentOperationalState.USER_PAUSED) JevEmeraldSuccess else JevTextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = JevDarkSurfaceElevated,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = cexAgent.currentActionDescription,
                                        color = Color(0xFF8CF4FF),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Verdict: ${cexAgent.lastJevVerdict}",
                                            color = JevEmeraldSuccess,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Latency: ${cexAgent.jevGateLatencyMs}ms",
                                            color = JevTextMuted,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Execution Feedback Notification
            if (lastResult != null) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.clearCexExecutionResult() }
                            .testTag("cex_execution_success_banner"),
                        color = JevEmeraldSuccess.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, JevEmeraldSuccess)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = JevEmeraldSuccess,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CEX Arbitrage Executed Successfully!",
                                    color = JevEmeraldSuccess,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = lastResult?.message ?: "",
                                    color = JevTextPrimary,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(onClick = { viewModel.clearCexExecutionResult() }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = JevTextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Filters & Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Trade Size Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Trade Order Size:", color = JevTextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1_000.0, 5_000.0, 10_000.0, 25_000.0).forEach { size ->
                                val isSelected = tradeSizeUsd == size
                                Surface(
                                    color = if (isSelected) JevCyanPrimary.copy(alpha = 0.2f) else JevDarkSurface,
                                    shape = RoundedCornerShape(6.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) JevCyanPrimary else JevBorder),
                                    modifier = Modifier.clickable { viewModel.setTradeSizeUsd(size) }.testTag("btn_trade_size_${size.toInt()}")
                                ) {
                                    Text(
                                        text = "$${size.toInt() / 1000}k",
                                        color = if (isSelected) JevCyanPrimary else JevTextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Category Filter Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        val categories = listOf("All", "Profitable", "Layer 1", "Memes", "AI")
                        items(categories) { cat ->
                            val isSelected = categoryFilter.equals(cat, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setCexCategoryFilter(cat) },
                                label = { Text(cat, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JevCyanPrimary.copy(alpha = 0.25f),
                                    selectedLabelColor = JevCyanPrimary,
                                    containerColor = JevDarkSurface,
                                    labelColor = JevTextMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) JevCyanPrimary else Color.Transparent
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(28.dp).testTag("filter_cex_${cat.lowercase()}")
                            )
                        }
                    }

                    // Search input
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setCexSearchQuery(it) },
                        placeholder = { Text("Search pair (e.g. BTC, SOL, SUI, DOGE)...", color = JevTextMuted, fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = JevTextMuted, modifier = Modifier.size(16.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setCexSearchQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = JevTextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cex_search_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = JevDarkSurface,
                            unfocusedContainerColor = JevDarkSurface,
                            focusedBorderColor = JevCyanPrimary,
                            unfocusedBorderColor = JevBorder,
                            focusedTextColor = JevTextPrimary,
                            unfocusedTextColor = JevTextPrimary
                        ),
                        singleLine = true
                    )
                }
            }

            // Arbitrage Pairs Comparison Cards
            items(filteredOpportunities, key = { it.id }) { opp ->
                CexArbitragePairCard(
                    opportunity = opp,
                    isExpanded = expandedDetailsPairId == opp.id,
                    tradeSizeUsd = tradeSizeUsd,
                    onToggleExpand = {
                        expandedDetailsPairId = if (expandedDetailsPairId == opp.id) null else opp.id
                    },
                    onExecuteArbitrage = {
                        selectedArbitrageForExecution = opp
                    }
                )
            }
        }

        // -------------------------------------------------------------
        // SUBTAB 2: TRADE HISTORY & BALANCE SHEET
        // -------------------------------------------------------------
        if (currentSubTab == CexScreenSubTab.TRADE_HISTORY) {
            // 1. Days of Running & Performance Cockpit
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("cex_balance_sheet_card"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = JevDarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, JevCyanPrimary.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = JevCyanPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${balanceSheet.daysRunning} DAYS OF RUNNING",
                                        color = JevCyanPrimary,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Text("Automated CEX Spot Arbitrage Cluster Uptime: 99.98%", color = JevTextMuted, fontSize = 10.sp)
                            }

                            Surface(
                                color = JevEmeraldSuccess.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "PROFIT FACTOR: ${balanceSheet.profitFactor}x",
                                    color = JevEmeraldSuccess,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Balance Sheet High-level Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(modifier = Modifier.weight(1f), color = JevDarkSurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("Initial Capital", color = JevTextMuted, fontSize = 9.sp)
                                    Text(
                                        text = "$${String.format("%,.0f", balanceSheet.initialCapitalUsdt)}",
                                        color = JevTextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text("5 CEX Pools", color = JevTextSecondary, fontSize = 8.sp)
                                }
                            }

                            Surface(modifier = Modifier.weight(1f), color = JevDarkSurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("Current NAV", color = JevTextMuted, fontSize = 9.sp)
                                    Text(
                                        text = "$${String.format("%,.0f", balanceSheet.currentNavUsdt)}",
                                        color = JevCyanPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text("Liquid USDT", color = JevTextSecondary, fontSize = 8.sp)
                                }
                            }

                            Surface(modifier = Modifier.weight(1f), color = JevDarkSurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("Total Net PnL", color = JevTextMuted, fontSize = 9.sp)
                                    val sign = if (balanceSheet.totalNetPnlUsdt >= 0) "+$" else "-$"
                                    Text(
                                        text = "$sign${String.format("%,.0f", abs(balanceSheet.totalNetPnlUsdt))}",
                                        color = JevEmeraldSuccess,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text("+${String.format("%.2f", balanceSheet.totalNetYieldPct)}% ROI", color = JevEmeraldSuccess, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(modifier = Modifier.weight(1f), color = JevDarkSurfaceElevated, shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("Win Rate", color = JevTextMuted, fontSize = 9.sp)
                                    Text(
                                        text = "${String.format("%.1f", balanceSheet.winRatePct)}%",
                                        color = JevEmeraldSuccess,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text("${balanceSheet.winCount}W / ${balanceSheet.lossCount}L", color = JevTextSecondary, fontSize = 8.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Opening Balance On Each Exchange
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("cex_opening_balances_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OPENING BALANCES BY EXCHANGE",
                                color = JevGoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "5 Spot Wallets Active",
                                color = JevTextMuted,
                                fontSize = 10.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Table header
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("EXCHANGE", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
                            Text("OPENING", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                            Text("CURRENT", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                            Text("NET GAIN", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        }

                        Divider(color = JevBorder, modifier = Modifier.padding(vertical = 4.dp))

                        balanceSheet.exchangeBalances.forEach { b ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1.3f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(b.exchange.brandColorHex))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(b.exchange.displayName, color = JevTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${b.tradesCount} trades • Fee: ${b.takerFeeRatePct}%", color = JevTextMuted, fontSize = 9.sp)
                                    }
                                }

                                Text(
                                    text = "$${String.format("%,.0f", b.openingBalanceUsdt)}",
                                    color = JevTextSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1.1f)
                                )

                                Text(
                                    text = "$${String.format("%,.2f", b.currentBalanceUsdt)}",
                                    color = JevTextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1.1f)
                                )

                                val gainSign = if (b.pnlUsdt >= 0) "+$" else "-$"
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$gainSign${String.format("%.2f", abs(b.pnlUsdt))}",
                                        color = if (b.pnlUsdt >= 0) JevEmeraldSuccess else JevCoralDanger,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = String.format("%+.2f%%", b.pnlPct),
                                        color = if (b.pnlPct >= 0) JevEmeraldSuccess else JevCoralDanger,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. All Types of Fees Breakdown Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("cex_fees_breakdown_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ALL TYPES OF FEES BREAKDOWN",
                                color = JevTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Surface(
                                color = JevGoldAccent.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Transparent Accounting",
                                    color = JevGoldAccent,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            color = JevDarkBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Gross Arbitrage Yield:", color = JevTextMuted, fontSize = 11.sp)
                                    Text("+$${String.format("%,.2f", balanceSheet.feesBreakdown.grossProfitUsd)}", color = JevCyanPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("• Taker Fees (Binance/BingX/KuCoin/Bybit/MEXC):", color = JevTextSecondary, fontSize = 10.sp)
                                    Text("-$${String.format("%.2f", balanceSheet.feesBreakdown.totalTakerFeesUsd)}", color = JevCoralDanger, fontSize = 10.sp)
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("• Dynamic Slippage & Execution Spread Drag:", color = JevTextSecondary, fontSize = 10.sp)
                                    Text("-$${String.format("%.2f", balanceSheet.feesBreakdown.totalSlippageCostUsd)}", color = JevGoldAccent, fontSize = 10.sp)
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("• Cross-CEX Rebalance & Network Transfer Fees:", color = JevTextSecondary, fontSize = 10.sp)
                                    Text("-$${String.format("%.2f", balanceSheet.feesBreakdown.totalNetworkRebalanceFeesUsd)}", color = JevTextMuted, fontSize = 10.sp)
                                }
                                Divider(color = JevBorder, modifier = Modifier.padding(vertical = 6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Total Deductions & Fees:", color = JevTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("-$${String.format("%.2f", balanceSheet.feesBreakdown.totalFeesAndCostsUsd)}", color = JevCoralDanger, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Net Realized Yield (Post-All Fees):", color = JevEmeraldSuccess, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("+$${String.format("%,.2f", balanceSheet.feesBreakdown.netProfitUsd)}", color = JevEmeraldSuccess, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Multi-Filter Bar: Date, Symbol, Win/Loss
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FILTER TRADE HISTORY", color = JevTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)

                    // 1. Date Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ALL" to "All Time", "TODAY" to "Today (24h)", "7DAYS" to "7 Days", "30DAYS" to "30 Days").forEach { (code, label) ->
                            val isSelected = dateFilter == code
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setCexHistoryDateFilter(code) },
                                label = { Text(label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JevCyanPrimary.copy(alpha = 0.25f),
                                    selectedLabelColor = JevCyanPrimary,
                                    containerColor = JevDarkSurface,
                                    labelColor = JevTextMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) JevCyanPrimary else Color.Transparent
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(26.dp).testTag("filter_date_${code.lowercase()}")
                            )
                        }
                    }

                    // 2. Win / Loss Outcome Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ALL" to "All Outcomes", "WIN" to "Wins Only (87)", "LOSS" to "Losses (1)").forEach { (code, label) ->
                            val isSelected = outcomeFilter == code
                            val activeColor = when (code) {
                                "WIN" -> JevEmeraldSuccess
                                "LOSS" -> JevCoralDanger
                                else -> JevCyanPrimary
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setCexHistoryOutcomeFilter(code) },
                                label = { Text(label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = activeColor.copy(alpha = 0.25f),
                                    selectedLabelColor = activeColor,
                                    containerColor = JevDarkSurface,
                                    labelColor = JevTextMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) activeColor else Color.Transparent
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(26.dp).testTag("filter_outcome_${code.lowercase()}")
                            )
                        }
                    }

                    // 3. Symbol Filter Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val symbols = listOf("ALL", "BTC", "ETH", "SOL", "SUI", "DOGE", "PEPE", "NEAR", "ARB", "AVAX")
                        items(symbols) { sym ->
                            val isSelected = symbolFilter == sym
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setCexHistorySymbolFilter(sym) },
                                label = { Text(sym, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JevGoldAccent.copy(alpha = 0.25f),
                                    selectedLabelColor = JevGoldAccent,
                                    containerColor = JevDarkSurface,
                                    labelColor = JevTextMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) JevGoldAccent else Color.Transparent
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(26.dp).testTag("filter_symbol_${sym.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 5. Filtered Trade History List
            if (filteredTradeHistory.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        color = JevDarkSurface,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.FilterAltOff, contentDescription = null, tint = JevTextMuted, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No trades match the selected filters.", color = JevTextMuted, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(filteredTradeHistory, key = { it.id }) { trade ->
                    CexTradeHistoryItemCard(trade = trade)
                }
            }
        }
    }

    // Bind API Credentials Dialog
    if (showBindDialog) {
        CexApiCredentialsDialog(
            currentCredentials = credentials,
            onDismiss = { showBindDialog = false },
            onSave = { cred -> viewModel.saveCexCredential(cred) },
            onDelete = { exchange, env -> viewModel.deleteCexCredential(exchange, env) },
            onPingTest = { exchange, env, key, secret -> viewModel.pingTestCex(exchange, env, key, secret) }
        )
    }

    // Execute Arbitrage Dialog
    if (selectedArbitrageForExecution != null) {
        val opp = selectedArbitrageForExecution!!
        ExecuteCexArbitrageDialog(
            opportunity = opp,
            defaultTradeSizeUsd = tradeSizeUsd,
            environment = selectedEnv,
            onDismiss = { selectedArbitrageForExecution = null },
            onConfirm = { size ->
                viewModel.executeCexArbitrage(opp, size)
                selectedArbitrageForExecution = null
            }
        )
    }
}

// =========================================================================
// Component: CEX Trade History Item Card
// =========================================================================
@Composable
private fun CexTradeHistoryItemCard(trade: CexTradeRecord) {
    val dateFormat = remember { SimpleDateFormat("MMM dd • HH:mm", Locale.getDefault()) }
    val formattedDate = remember(trade.timestamp) { dateFormat.format(Date(trade.timestamp)) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("cex_trade_item_${trade.id.lowercase()}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = JevDarkSurface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (trade.isWin) JevEmeraldSuccess.copy(alpha = 0.3f) else JevCoralDanger.copy(alpha = 0.3f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header Row: Symbol, Date, WIN/LOSS Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = trade.symbol,
                        color = JevTextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = if (trade.environment == CexEnvironment.LIVE) JevEmeraldSuccess.copy(alpha = 0.15f) else JevGoldAccent.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = trade.environment.name,
                            color = if (trade.environment == CexEnvironment.LIVE) JevEmeraldSuccess else JevGoldAccent,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formattedDate,
                        color = JevTextMuted,
                        fontSize = 10.sp
                    )
                }

                // Win/Loss Badge
                Surface(
                    color = if (trade.isWin) JevEmeraldSuccess.copy(alpha = 0.15f) else JevCoralDanger.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = if (trade.isWin) "WIN (+$${String.format("%.2f", trade.netProfitUsd)})" else "LOSS (-$${String.format("%.2f", abs(trade.netProfitUsd))})",
                        color = if (trade.isWin) JevEmeraldSuccess else JevCoralDanger,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Route & Price Details
            Surface(
                color = JevDarkBg,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "BUY: ${trade.buyExchange.displayName} @ $${formatPrice(trade.buyPrice)}",
                            color = JevEmeraldSuccess,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "SELL: ${trade.sellExchange.displayName} @ $${formatPrice(trade.sellPrice)}",
                            color = JevCyanPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Size: $${String.format("%,.0f", trade.tradeSizeUsd)}",
                            color = JevTextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Spread: ${String.format("%+.2f%%", trade.grossSpreadPct)}",
                            color = JevCyanPrimary,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Fees & Slippage Breakdown Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Taker Fee: $${String.format("%.2f", trade.takerFeeUsd)} • Slippage: $${String.format("%.2f", trade.slippageUsd)} • Net: ${trade.executionLatencyMs}ms",
                    color = JevTextMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${trade.id}",
                    color = JevTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            if (trade.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = trade.notes,
                    color = JevTextSecondary,
                    fontSize = 9.sp,
                    maxLines = 2
                )
            }
        }
    }
}

// =========================================================================
// Component: CEX Arbitrage Pair Card (Live Scanner)
// =========================================================================
@Composable
private fun CexArbitragePairCard(
    opportunity: CexArbitrageOpportunity,
    isExpanded: Boolean,
    tradeSizeUsd: Double,
    onToggleExpand: () -> Unit,
    onExecuteArbitrage: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cex_pair_card_${opportunity.baseAsset.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = JevDarkSurface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (opportunity.isProfitable) JevEmeraldSuccess.copy(alpha = 0.5f) else JevBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Row 1: Symbol Header, Base Price, and Net Profit Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = opportunity.symbol,
                        color = JevTextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = JevDarkSurfaceElevated,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = opportunity.category,
                            color = JevTextMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Net Profit Pill
                Surface(
                    color = if (opportunity.isProfitable) JevEmeraldSuccess.copy(alpha = 0.15f) else JevDarkSurfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (opportunity.isProfitable) JevEmeraldSuccess else JevBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (opportunity.isProfitable) Icons.Default.TrendingUp else Icons.Default.TrendingFlat,
                            contentDescription = null,
                            tint = if (opportunity.isProfitable) JevEmeraldSuccess else JevTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format("Net %+.2f%%", opportunity.netProfitPct),
                            color = if (opportunity.isProfitable) JevEmeraldSuccess else JevTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5 CEX Exchange Price Discrepancies Table
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = JevDarkBg,
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, JevBorder)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("EXCHANGE", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("LAST PRICE", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("SLIPPAGE", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("ROLE", color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    opportunity.quotes.values.forEach { quote ->
                        val isBuy = quote.isCheapestBuy
                        val isSell = quote.isHighestSell

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1.2f)) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(quote.exchange.brandColorHex))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = quote.exchange.shortName,
                                    color = JevTextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1.3f)) {
                                Text(
                                    text = "$${formatPrice(quote.lastPrice)}",
                                    color = if (isBuy) JevEmeraldSuccess else if (isSell) JevCyanPrimary else JevTextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = String.format("%.2f%%", quote.slippagePct),
                                    color = if (quote.slippagePct < 0.03) JevEmeraldSuccess else JevGoldAccent,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            Box(modifier = Modifier.weight(1.1f), contentAlignment = Alignment.CenterEnd) {
                                when {
                                    isBuy -> Surface(color = JevEmeraldSuccess.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                        Text("BUY CHEAPEST", color = JevEmeraldSuccess, fontSize = 8.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                    }
                                    isSell -> Surface(color = JevCyanPrimary.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                                        Text("SELL HIGHEST", color = JevCyanPrimary, fontSize = 8.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                    }
                                    else -> Text("-", color = JevTextMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Spread & Net Profit Breakdown
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = JevDarkSurfaceElevated,
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Arbitrage Execution Route:", color = JevTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = "${opportunity.buyExchange.shortName} -> ${opportunity.sellExchange.shortName}",
                            color = JevCyanPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Gross Spread", color = JevTextMuted, fontSize = 9.sp)
                            Text(
                                text = String.format("%+.2f%%", opportunity.grossSpreadPct),
                                color = if (opportunity.grossSpreadPct > 0) JevCyanPrimary else JevTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column {
                            Text("Round-trip Slippage", color = JevTextMuted, fontSize = 9.sp)
                            Text(
                                text = String.format("-%.2f%%", opportunity.totalSlippagePct),
                                color = JevGoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column {
                            Text("Taker Fees", color = JevTextMuted, fontSize = 9.sp)
                            Text(
                                text = String.format("-%.3f%%", opportunity.totalTakerFeesPct),
                                color = JevTextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        // Fixed: Avoid %+$ to prevent UnknownFormatConversionException
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Est. Net ($${tradeSizeUsd.toInt() / 1000}k)", color = JevTextMuted, fontSize = 9.sp)
                            val estNet = opportunity.netProfitUsdFor10k * (tradeSizeUsd / 10000.0)
                            val netPrefix = if (estNet >= 0) "+$" else "-$"
                            Text(
                                text = "$netPrefix${String.format("%,.2f", abs(estNet))}",
                                color = if (opportunity.isProfitable) JevEmeraldSuccess else JevCoralDanger,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onToggleExpand, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = JevCyanPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = if (isExpanded) "Hide Depth" else "Order Book Depth", color = JevCyanPrimary, fontSize = 11.sp)
                }

                Button(
                    onClick = onExecuteArbitrage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (opportunity.isProfitable) JevEmeraldSuccess else JevCyanPrimary,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp).testTag("btn_execute_arb_${opportunity.baseAsset.lowercase()}")
                ) {
                    Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = if (opportunity.isProfitable) "Execute Arb" else "Simulate Arb", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Expanded Order Book Depth Details
            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Surface(color = Color(0xFF060910), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("ORDER BOOK LIQUIDITY & LATENCIES", color = JevCyanPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Spacer(modifier = Modifier.height(6.dp))
                            opportunity.quotes.forEach { (exchange, q) ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${exchange.displayName}:", color = JevTextSecondary, fontSize = 10.sp)
                                    Text("Depth $${String.format("%,.0f", q.orderBookDepthUsd)} • ${q.latencyMs}ms ping", color = JevTextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// Dialog: Bind CEX API Credentials (Demo & Live)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CexApiCredentialsDialog(
    currentCredentials: List<CexCredential>,
    onDismiss: () -> Unit,
    onSave: (CexCredential) -> Unit,
    onDelete: (CexExchange, CexEnvironment) -> Unit,
    onPingTest: (CexExchange, CexEnvironment, String, String) -> Pair<Boolean, Long>
) {
    var selectedTabEnv by remember { mutableStateOf(CexEnvironment.DEMO) }
    var selectedExchange by remember { mutableStateOf(CexExchange.BINANCE) }
    var apiKey by remember { mutableStateOf("") }
    var apiSecret by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }

    var pingResult by remember { mutableStateOf<Pair<Boolean, Long>?>(null) }

    LaunchedEffect(selectedExchange, selectedTabEnv) {
        val existing = currentCredentials.find { it.exchange == selectedExchange && it.environment == selectedTabEnv }
        if (existing != null) {
            apiKey = existing.apiKey
            apiSecret = existing.apiSecret
            passphrase = existing.passphrase
        } else {
            apiKey = ""
            apiSecret = ""
            passphrase = ""
        }
        pingResult = null
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f).testTag("dialog_cex_api_credentials"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VpnKey, contentDescription = null, tint = JevGoldAccent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bind CEX API Credentials", color = JevTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = JevTextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TabRow(
                    selectedTabIndex = if (selectedTabEnv == CexEnvironment.DEMO) 0 else 1,
                    containerColor = JevDarkBg,
                    contentColor = JevCyanPrimary,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                ) {
                    Tab(
                        selected = selectedTabEnv == CexEnvironment.DEMO,
                        onClick = { selectedTabEnv = CexEnvironment.DEMO },
                        text = {
                            Text("DEMO / TESTNET", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (selectedTabEnv == CexEnvironment.DEMO) JevGoldAccent else JevTextMuted)
                        }
                    )
                    Tab(
                        selected = selectedTabEnv == CexEnvironment.LIVE,
                        onClick = { selectedTabEnv = CexEnvironment.LIVE },
                        text = {
                            Text("LIVE / MAINNET", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (selectedTabEnv == CexEnvironment.LIVE) JevEmeraldSuccess else JevTextMuted)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = if (selectedTabEnv == CexEnvironment.DEMO) JevGoldAccent.copy(alpha = 0.12f) else JevEmeraldSuccess.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = if (selectedTabEnv == CexEnvironment.DEMO) JevGoldAccent else JevEmeraldSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedTabEnv == CexEnvironment.DEMO)
                                "Demo mode simulates instant execution without real funds. Default paper accounts are active."
                            else
                                "Live mode sends authentic signed spot orders via REST API. Strictly whitelist your IP.",
                            color = JevTextPrimary,
                            fontSize = 10.sp,
                            lineHeight = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("Select CEX Exchange:", color = JevTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    items(CexExchange.values()) { exchange ->
                        val isSelected = selectedExchange == exchange
                        Surface(
                            color = if (isSelected) Color(exchange.brandColorHex).copy(alpha = 0.25f) else JevDarkBg,
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) Color(exchange.brandColorHex) else JevBorder),
                            modifier = Modifier.clickable { selectedExchange = exchange }.testTag("select_exchange_${exchange.id}")
                        ) {
                            Text(
                                text = exchange.displayName,
                                color = if (isSelected) Color(exchange.brandColorHex) else JevTextMuted,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key (${selectedExchange.shortName})", fontSize = 11.sp) },
                    placeholder = { Text("e.g. ${selectedExchange.id}_sec_...", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_cex_api_key"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = JevDarkBg,
                        unfocusedContainerColor = JevDarkBg,
                        focusedBorderColor = JevCyanPrimary,
                        unfocusedBorderColor = JevBorder,
                        focusedTextColor = JevTextPrimary,
                        unfocusedTextColor = JevTextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = apiSecret,
                    onValueChange = { apiSecret = it },
                    label = { Text("API Secret Key", fontSize = 11.sp) },
                    singleLine = true,
                    visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showSecret = !showSecret }) {
                            Icon(
                                imageVector = if (showSecret) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = JevTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("input_cex_api_secret"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = JevDarkBg,
                        unfocusedContainerColor = JevDarkBg,
                        focusedBorderColor = JevCyanPrimary,
                        unfocusedBorderColor = JevBorder,
                        focusedTextColor = JevTextPrimary,
                        unfocusedTextColor = JevTextPrimary
                    )
                )

                if (selectedExchange == CexExchange.KUCOIN || selectedExchange == CexExchange.BINGX) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("API Passphrase (${selectedExchange.shortName})", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_cex_passphrase"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = JevDarkBg,
                            unfocusedContainerColor = JevDarkBg,
                            focusedBorderColor = JevCyanPrimary,
                            unfocusedBorderColor = JevBorder,
                            focusedTextColor = JevTextPrimary,
                            unfocusedTextColor = JevTextPrimary
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (pingResult != null) {
                    val (success, latency) = pingResult!!
                    Surface(
                        color = if (success) JevEmeraldSuccess.copy(alpha = 0.15f) else JevCoralDanger.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (success) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (success) JevEmeraldSuccess else JevCoralDanger,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (success) "Ping Handshake OK: ${latency}ms latency to ${selectedExchange.apiBaseUrl}" else "Ping Failed: Invalid API Key format.",
                                color = if (success) JevEmeraldSuccess else JevCoralDanger,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val res = onPingTest(selectedExchange, selectedTabEnv, apiKey, apiSecret)
                            pingResult = res
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(42.dp).testTag("btn_test_cex_ping")
                    ) {
                        Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test Ping", fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            val cred = CexCredential(
                                exchange = selectedExchange,
                                environment = selectedTabEnv,
                                apiKey = if (apiKey.isBlank()) "${selectedExchange.id}_key_auto" else apiKey,
                                apiSecret = if (apiSecret.isBlank()) "sec_auto_9941" else apiSecret,
                                passphrase = passphrase,
                                isConnected = true,
                                latencyMs = pingResult?.second ?: 22L,
                                usdtBalance = if (selectedTabEnv == CexEnvironment.DEMO) 20_000.0 else 10_000.0
                            )
                            onSave(cred)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JevGoldAccent, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1.3f).height(42.dp).testTag("btn_save_cex_credential")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save & Bind API", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Currently Bound Accounts (${currentCredentials.size}):", color = JevTextMuted, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(currentCredentials) { cred ->
                        Surface(color = JevDarkBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(cred.exchange.brandColorHex)))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text("${cred.exchange.displayName} (${cred.environment.name})", color = JevTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text("${cred.apiKey.take(12)}... • $${String.format("%,.0f", cred.usdtBalance)} USDT", color = JevTextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }

                                IconButton(onClick = { onDelete(cred.exchange, cred.environment) }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = JevCrimsonRisk, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// Dialog: Execute Arbitrage Confirmation
// =========================================================================
@Composable
private fun ExecuteCexArbitrageDialog(
    opportunity: CexArbitrageOpportunity,
    defaultTradeSizeUsd: Double,
    environment: CexEnvironment,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var sizeInput by remember { mutableStateOf(defaultTradeSizeUsd.toInt().toString()) }
    val sizeDouble = sizeInput.toDoubleOrNull() ?: defaultTradeSizeUsd
    val netProfitUsd = sizeDouble * (opportunity.netProfitPct / 100.0)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().testTag("dialog_execute_cex_arb"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = JevDarkSurface)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Execute CEX Arbitrage", color = JevTextPrimary, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Surface(color = environment.badgeColor.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                        Text(text = environment.name, color = environment.badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(color = JevDarkBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("SIMULTANEOUS SPOT LEGS", color = JevCyanPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = CircleShape, color = JevEmeraldSuccess.copy(alpha = 0.2f), modifier = Modifier.size(20.dp)) {
                                Box(contentAlignment = Alignment.Center) { Text("1", color = JevEmeraldSuccess, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("BUY on ${opportunity.buyExchange.displayName}", color = JevTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Price: $${formatPrice(opportunity.buyPrice)} • Slippage: ${String.format("%.2f", opportunity.buySlippagePct)}%", color = JevTextMuted, fontSize = 10.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = CircleShape, color = JevCyanPrimary.copy(alpha = 0.2f), modifier = Modifier.size(20.dp)) {
                                Box(contentAlignment = Alignment.Center) { Text("2", color = JevCyanPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("SELL on ${opportunity.sellExchange.displayName}", color = JevTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Price: $${formatPrice(opportunity.sellPrice)} • Slippage: ${String.format("%.2f", opportunity.sellSlippagePct)}%", color = JevTextMuted, fontSize = 10.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = sizeInput,
                    onValueChange = { sizeInput = it.filter { char -> char.isDigit() } },
                    label = { Text("Order Size (USDT)", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_arb_order_size"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = JevDarkBg,
                        unfocusedContainerColor = JevDarkBg,
                        focusedBorderColor = JevCyanPrimary,
                        unfocusedBorderColor = JevBorder,
                        focusedTextColor = JevTextPrimary,
                        unfocusedTextColor = JevTextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(color = JevDarkSurfaceElevated, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Gross Price Difference:", color = JevTextMuted, fontSize = 11.sp)
                            Text(String.format("+%.2f%%", opportunity.grossSpreadPct), color = JevCyanPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Slippage & Fees:", color = JevTextMuted, fontSize = 11.sp)
                            Text(String.format("-%.2f%%", opportunity.totalSlippagePct + opportunity.totalTakerFeesPct), color = JevGoldAccent, fontSize = 11.sp)
                        }
                        Divider(color = JevBorder, modifier = Modifier.padding(vertical = 4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Estimated Net PnL:", color = JevTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            val pnlPrefix = if (netProfitUsd >= 0) "+$" else "-$"
                            Text(
                                text = "$pnlPrefix${String.format("%,.2f", abs(netProfitUsd))} (${String.format("%+.2f%%", opportunity.netProfitPct)})",
                                color = if (netProfitUsd > 0) JevEmeraldSuccess else JevCoralDanger,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f)) {
                        Text("Cancel", fontSize = 12.sp)
                    }

                    Button(
                        onClick = { onConfirm(sizeDouble) },
                        colors = ButtonDefaults.buttonColors(containerColor = JevEmeraldSuccess, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1.4f).testTag("btn_confirm_execute_arb")
                    ) {
                        Text("Confirm Arbitrage", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatPrice(price: Double): String {
    return when {
        price >= 1000.0 -> String.format("%,.2f", price)
        price >= 1.0 -> String.format("%.4f", price)
        price >= 0.01 -> String.format("%.4f", price)
        else -> String.format("%.8f", price)
    }
}
