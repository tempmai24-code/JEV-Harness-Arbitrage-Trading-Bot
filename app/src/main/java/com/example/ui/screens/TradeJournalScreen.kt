package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TradeJournalEntity
import com.example.ui.MainViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeJournalScreen(viewModel: MainViewModel) {
    val trades by viewModel.tradeJournals.collectAsState()
    val context = LocalContext.current

    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var selectedStrategyFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTrade by remember { mutableStateOf<TradeJournalEntity?>(null) }
    var closingTrade by remember { mutableStateOf<TradeJournalEntity?>(null) }

    val statusFilters = listOf("ALL", "OPEN", "CLOSED")
    val strategyFilters = listOf("ALL", "Arkham Smart Money Inflow", "Flash Arbitrage", "Breakout Momentum", "Aave Flash Loan Arb")

    val filteredTrades = remember(trades, selectedStatusFilter, selectedStrategyFilter) {
        trades.filter { trade ->
            val matchStatus = when (selectedStatusFilter) {
                "OPEN" -> trade.orderStatus == "OPEN"
                "CLOSED" -> trade.orderStatus != "OPEN"
                else -> true
            }
            val matchStrategy = when (selectedStrategyFilter) {
                "ALL" -> true
                else -> trade.strategyTag.contains(selectedStrategyFilter, ignoreCase = true)
            }
            matchStatus && matchStrategy
        }
    }

    // Key Performance Metrics
    val closedTrades = trades.filter { it.orderStatus != "OPEN" }
    val winningTrades = closedTrades.filter { it.pnlUsd > 0 }
    val winRatePct = if (closedTrades.isNotEmpty()) {
        (winningTrades.size.toDouble() / closedTrades.size.toDouble()) * 100.0
    } else 0.0

    val netPnlUsd = trades.sumOf { it.pnlUsd }
    val totalVolumeUsd = trades.sumOf { it.entryPrice * it.quantity }
    val openPositionsCount = trades.count { it.orderStatus == "OPEN" }

    Scaffold(
        containerColor = JevDarkBg,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = JevCyanPrimary,
                contentColor = Color.Black,
                shape = RoundedCornerShape(12.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = "Log Trade") },
                text = { Text("Log Trade", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                modifier = Modifier.testTag("fab_add_trade")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Analytics Cockpit Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JevDarkSurfaceElevated),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(JevCyanPrimary.copy(alpha = 0.35f))),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("trade_journal_stats_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoStories,
                                        contentDescription = null,
                                        tint = JevCyanPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "TRADING JOURNAL & HISTORY",
                                        color = JevCyanPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Performance Ledger",
                                    color = JevTextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Export Journal Button
                            FilledTonalButton(
                                onClick = {
                                    val csvContent = buildString {
                                        appendLine("ID,Symbol,Side,Status,EntryPrice,ExitPrice,Qty,Leverage,PnL_USD,PnL_Pct,Strategy,Emotion,Notes")
                                        trades.forEach { t ->
                                            appendLine("${t.id},${t.symbol},${t.side},${t.orderStatus},${t.entryPrice},${t.exitPrice},${t.quantity},${t.leverage}x,${t.pnlUsd},${t.pnlPct}%,${t.strategyTag},${t.emotionTag},\"${t.journalNotes.replace("\"", "'")}\"")
                                        }
                                    }
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Trade Journal Export", csvContent))
                                    Toast.makeText(context, "Journal CSV copied to clipboard (${trades.size} trades)", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = JevDarkSurface,
                                    contentColor = JevCyanPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("btn_export_journal")
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export CSV", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Stats metrics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JournalMetricBox(
                                label = "Net Realized PnL",
                                value = (if (netPnlUsd >= 0) "+\$" else "-\$") + String.format(Locale.US, "%,.2f", Math.abs(netPnlUsd)),
                                highlightColor = if (netPnlUsd >= 0) JevGreenPositive else JevRedNegative,
                                modifier = Modifier.weight(1.2f)
                            )
                            JournalMetricBox(
                                label = "Win Rate",
                                value = String.format(Locale.US, "%.1f%%", winRatePct),
                                highlightColor = if (winRatePct >= 50.0) JevGreenPositive else JevGoldAccent,
                                modifier = Modifier.weight(1f)
                            )
                            JournalMetricBox(
                                label = "Open / Total",
                                value = "$openPositionsCount / ${trades.size}",
                                highlightColor = JevCyanPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Status Filter Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        statusFilters.forEach { status ->
                            val isSelected = selectedStatusFilter == status
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedStatusFilter = status },
                                label = { Text(status, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JevCyanPrimary.copy(alpha = 0.25f),
                                    selectedLabelColor = JevCyanPrimary,
                                    containerColor = JevDarkSurface,
                                    labelColor = JevTextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) JevCyanPrimary else Color.Transparent
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("filter_status_$status")
                            )
                        }
                    }

                    Text(
                        text = "${filteredTrades.size} Entries",
                        color = JevTextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Strategy Filter Row
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(strategyFilters) { strat ->
                        val isSelected = selectedStrategyFilter == strat
                        val label = if (strat == "ALL") "All Strategies" else strat
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedStrategyFilter = strat },
                            label = { Text(label, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = JevGoldAccent.copy(alpha = 0.2f),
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
                            modifier = Modifier.testTag("filter_strat_$strat")
                        )
                    }
                }
            }

            // Trades List
            if (filteredTrades.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = JevDarkSurface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = JevTextMuted, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("No trades match current filters", color = JevTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Click '+ Log Trade' below to journal your first position.", color = JevTextMuted, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(filteredTrades, key = { it.id }) { trade ->
                    TradeJournalItemCard(
                        trade = trade,
                        onClose = { closingTrade = trade },
                        onEdit = { editingTrade = trade },
                        onDelete = { viewModel.deleteTradeJournal(trade.id) }
                    )
                }
            }
        }
    }

    // Add Trade Dialog
    if (showAddDialog) {
        AddEditTradeJournalDialog(
            initialTrade = null,
            onDismiss = { showAddDialog = false },
            onSave = { newTrade ->
                viewModel.addTradeJournal(newTrade)
                showAddDialog = false
            }
        )
    }

    // Edit Trade Dialog
    editingTrade?.let { trade ->
        AddEditTradeJournalDialog(
            initialTrade = trade,
            onDismiss = { editingTrade = null },
            onSave = { updated ->
                viewModel.updateTradeJournal(updated)
                editingTrade = null
            }
        )
    }

    // Close Position Dialog
    closingTrade?.let { trade ->
        ClosePositionDialog(
            trade = trade,
            onDismiss = { closingTrade = null },
            onConfirmClose = { exitPrice ->
                viewModel.closeTradePosition(trade.id, exitPrice)
                closingTrade = null
            }
        )
    }
}

@Composable
private fun JournalMetricBox(
    label: String,
    value: String,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = JevDarkSurface,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(text = label, color = JevTextMuted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, color = highlightColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TradeJournalItemCard(
    trade: TradeJournalEntity,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isLong = trade.side.equals("LONG", ignoreCase = true) || trade.side.equals("BUY", ignoreCase = true)
    val sideColor = if (isLong) JevGreenPositive else JevRedNegative
    val pnlColor = if (trade.pnlUsd >= 0) JevGreenPositive else JevRedNegative
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }
    val dateStr = remember(trade.openTimestamp) { dateFormat.format(Date(trade.openTimestamp)) }

    Card(
        colors = CardDefaults.cardColors(containerColor = JevDarkSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trade_card_${trade.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Symbol, Side, Status, Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = sideColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = trade.side.uppercase(),
                            color = sideColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = trade.symbol,
                        color = JevTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${trade.leverage}x",
                        color = JevCyanPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (trade.orderStatus == "OPEN") {
                        Surface(
                            color = JevCyanPrimary.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(JevCyanPrimary.copy(alpha = 0.5f)))
                        ) {
                            Text(
                                text = "OPEN POSITION",
                                color = JevCyanPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Text(
                            text = dateStr,
                            color = JevTextMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pricing & PnL Row
            Surface(
                color = JevDarkBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Entry Price", color = JevTextMuted, fontSize = 9.sp)
                        Text(
                            text = "\$" + String.format(Locale.US, "%,.2f", trade.entryPrice),
                            color = JevTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Column {
                        Text(if (trade.orderStatus == "OPEN") "Current / Target" else "Exit Price", color = JevTextMuted, fontSize = 9.sp)
                        Text(
                            text = if (trade.exitPrice > 0) "\$" + String.format(Locale.US, "%,.2f", trade.exitPrice) else "Live",
                            color = JevTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Column {
                        Text("Size / Qty", color = JevTextMuted, fontSize = 9.sp)
                        Text(
                            text = "${trade.quantity}",
                            color = JevTextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text("Realized PnL", color = JevTextMuted, fontSize = 9.sp)
                        Text(
                            text = (if (trade.pnlUsd >= 0) "+\$" else "-\$") + String.format(Locale.US, "%,.2f", Math.abs(trade.pnlUsd)),
                            color = pnlColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = (if (trade.pnlPct >= 0) "+" else "") + String.format(Locale.US, "%.2f%%", trade.pnlPct),
                            color = pnlColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Strategy & Emotion Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = JevCyanPrimary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "🎯 ${trade.strategyTag}",
                        color = JevCyanPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    color = JevGoldAccent.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "🧠 ${trade.emotionTag}",
                        color = JevGoldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    color = JevDarkSurfaceElevated,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "🏛 ${trade.dexOrExchange}",
                        color = JevTextSecondary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Journal Notes / Thesis
            if (trade.journalNotes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = JevDarkSurfaceElevated.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = trade.journalNotes,
                        color = JevTextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp).testTag("btn_delete_trade_${trade.id}")
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = JevTextMuted, modifier = Modifier.size(16.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (trade.orderStatus == "OPEN") {
                        FilledTonalButton(
                            onClick = onClose,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = JevGreenPositive.copy(alpha = 0.2f),
                                contentColor = JevGreenPositive
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(28.dp).testTag("btn_close_trade_${trade.id}")
                        ) {
                            Text("Close Position", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onEdit,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JevTextSecondary),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(28.dp).testTag("btn_edit_trade_${trade.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditTradeJournalDialog(
    initialTrade: TradeJournalEntity?,
    onDismiss: () -> Unit,
    onSave: (TradeJournalEntity) -> Unit
) {
    var symbol by remember { mutableStateOf(initialTrade?.symbol ?: "BTC/USDT") }
    var side by remember { mutableStateOf(initialTrade?.side ?: "LONG") }
    var orderStatus by remember { mutableStateOf(initialTrade?.orderStatus ?: "CLOSED") }
    var entryPriceStr by remember { mutableStateOf(initialTrade?.entryPrice?.toString() ?: "83500.0") }
    var exitPriceStr by remember { mutableStateOf(initialTrade?.exitPrice?.toString() ?: "85200.0") }
    var quantityStr by remember { mutableStateOf(initialTrade?.quantity?.toString() ?: "1.0") }
    var leverageStr by remember { mutableStateOf(initialTrade?.leverage?.toString() ?: "3") }
    var strategyTag by remember { mutableStateOf(initialTrade?.strategyTag ?: "Arkham Smart Money Inflow") }
    var emotionTag by remember { mutableStateOf(initialTrade?.emotionTag ?: "Disciplined") }
    var dexOrExchange by remember { mutableStateOf(initialTrade?.dexOrExchange ?: "Hyperliquid") }
    var journalNotes by remember { mutableStateOf(initialTrade?.journalNotes ?: "") }

    val entry = entryPriceStr.toDoubleOrNull() ?: 0.0
    val exit = exitPriceStr.toDoubleOrNull() ?: 0.0
    val qty = quantityStr.toDoubleOrNull() ?: 0.0
    val lev = leverageStr.toIntOrNull() ?: 1

    val computedPnl = remember(entry, exit, qty, lev, side) {
        if (entry > 0 && exit > 0 && qty > 0) {
            val mult = if (side.equals("LONG", true) || side.equals("BUY", true)) 1.0 else -1.0
            val rawDiff = (exit - entry) * mult
            rawDiff * qty * lev
        } else 0.0
    }
    val computedPnlPct = remember(entry, exit, lev, side) {
        if (entry > 0 && exit > 0) {
            val mult = if (side.equals("LONG", true) || side.equals("BUY", true)) 1.0 else -1.0
            ((exit - entry) / entry) * 100.0 * lev * mult
        } else 0.0
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JevDarkSurface,
        title = {
            Text(
                text = if (initialTrade == null) "Log New Trade Entry" else "Edit Trade Journal",
                color = JevTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = symbol,
                            onValueChange = { symbol = it },
                            label = { Text("Symbol (e.g. BTC/USDT)") },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                            modifier = Modifier.weight(1.5f).testTag("input_trade_symbol")
                        )

                        // Side Selector
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Side", color = JevTextMuted, fontSize = 10.sp)
                            Row {
                                FilterChip(
                                    selected = side == "LONG",
                                    onClick = { side = "LONG" },
                                    label = { Text("LONG", fontSize = 10.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = JevGreenPositive.copy(alpha = 0.25f),
                                        selectedLabelColor = JevGreenPositive
                                    )
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                FilterChip(
                                    selected = side == "SHORT",
                                    onClick = { side = "SHORT" },
                                    label = { Text("SHORT", fontSize = 10.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = JevRedNegative.copy(alpha = 0.25f),
                                        selectedLabelColor = JevRedNegative
                                    )
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = entryPriceStr,
                            onValueChange = { entryPriceStr = it },
                            label = { Text("Entry Price (\$)", fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                            modifier = Modifier.weight(1f).testTag("input_trade_entry")
                        )

                        OutlinedTextField(
                            value = exitPriceStr,
                            onValueChange = { exitPriceStr = it },
                            label = { Text("Exit Price (\$)", fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                            modifier = Modifier.weight(1f).testTag("input_trade_exit")
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quantityStr,
                            onValueChange = { quantityStr = it },
                            label = { Text("Quantity", fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                            modifier = Modifier.weight(1f).testTag("input_trade_qty")
                        )

                        OutlinedTextField(
                            value = leverageStr,
                            onValueChange = { leverageStr = it },
                            label = { Text("Leverage (x)", fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                            modifier = Modifier.weight(1f).testTag("input_trade_lev")
                        )
                    }
                }

                // Live PnL Preview
                item {
                    Surface(
                        color = JevDarkBg,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Estimated Realized PnL:", color = JevTextMuted, fontSize = 11.sp)
                            Text(
                                text = (if (computedPnl >= 0) "+\$" else "-\$") + String.format(Locale.US, "%,.2f (%.1f%%)", Math.abs(computedPnl), computedPnlPct),
                                color = if (computedPnl >= 0) JevGreenPositive else JevRedNegative,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = strategyTag,
                        onValueChange = { strategyTag = it },
                        label = { Text("Strategy Tag (Smart Money, Breakout, Arb)") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_trade_strategy")
                    )
                }

                item {
                    OutlinedTextField(
                        value = emotionTag,
                        onValueChange = { emotionTag = it },
                        label = { Text("Emotion / State (Disciplined, FOMO, Patient)") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_trade_emotion")
                    )
                }

                item {
                    OutlinedTextField(
                        value = dexOrExchange,
                        onValueChange = { dexOrExchange = it },
                        label = { Text("Exchange / DEX (Uniswap, Hyperliquid, Binance)") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = journalNotes,
                        onValueChange = { journalNotes = it },
                        label = { Text("Trade Journal Thesis & Post-Mortem Notes") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_trade_notes"),
                        maxLines = 4
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val id = initialTrade?.id ?: ("TRD-" + UUID.randomUUID().toString().take(6).uppercase())
                    val trade = TradeJournalEntity(
                        id = id,
                        symbol = symbol.trim().uppercase(),
                        side = side,
                        orderStatus = orderStatus,
                        entryPrice = entry,
                        exitPrice = exit,
                        quantity = qty,
                        leverage = lev,
                        pnlUsd = computedPnl,
                        pnlPct = computedPnlPct,
                        feeUsd = 4.50,
                        strategyTag = strategyTag.trim(),
                        emotionTag = emotionTag.trim(),
                        dexOrExchange = dexOrExchange.trim(),
                        journalNotes = journalNotes.trim(),
                        openTimestamp = initialTrade?.openTimestamp ?: System.currentTimeMillis(),
                        closeTimestamp = if (orderStatus != "OPEN") System.currentTimeMillis() else null
                    )
                    onSave(trade)
                },
                colors = ButtonDefaults.buttonColors(containerColor = JevCyanPrimary, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_save_trade")
            ) {
                Text("Save to Journal", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = JevTextSecondary)
            }
        }
    )
}

@Composable
fun ClosePositionDialog(
    trade: TradeJournalEntity,
    onDismiss: () -> Unit,
    onConfirmClose: (Double) -> Unit
) {
    var exitPriceStr by remember { mutableStateOf(trade.exitPrice.takeIf { it > 0 }?.toString() ?: trade.entryPrice.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JevDarkSurface,
        title = {
            Text("Close Position: ${trade.symbol}", color = JevTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Entry Price: \$${trade.entryPrice} | Leverage: ${trade.leverage}x | Qty: ${trade.quantity}", color = JevTextSecondary, fontSize = 12.sp)

                OutlinedTextField(
                    value = exitPriceStr,
                    onValueChange = { exitPriceStr = it },
                    label = { Text("Final Exit Price (\$)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                    modifier = Modifier.fillMaxWidth().testTag("input_close_exit_price")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val exit = exitPriceStr.toDoubleOrNull() ?: trade.entryPrice
                    onConfirmClose(exit)
                },
                colors = ButtonDefaults.buttonColors(containerColor = JevGreenPositive, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_confirm_close_position")
            ) {
                Text("Realize Position", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = JevTextSecondary)
            }
        }
    )
}
