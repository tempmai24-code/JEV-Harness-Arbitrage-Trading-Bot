package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val boundCount by viewModel.boundApiCount.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = JevDarkBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = JevDarkSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = JevCyanPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "JEV HARNESS",
                                color = JevTextPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                letterSpacing = 1.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Quick API Status Pill
                            Surface(
                                color = if (boundCount > 0) JevCyanPrimary.copy(alpha = 0.15f) else JevDarkSurfaceElevated,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clickable { viewModel.selectTab(AppTab.API_BINDINGS) }
                                    .testTag("top_btn_api_status")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(androidx.compose.foundation.shape.CircleShape)
                                            .background(if (boundCount > 0) JevGreenPositive else JevGoldAccent)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$boundCount APIs",
                                        color = if (boundCount > 0) JevCyanPrimary else JevTextMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // User Profile Avatar Pill
                            Surface(
                                color = if (currentTab == AppTab.USER_PROFILE) JevGoldAccent.copy(alpha = 0.25f) else JevDarkSurfaceElevated,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clickable { viewModel.selectTab(AppTab.USER_PROFILE) }
                                    .testTag("top_btn_profile")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = "Profile",
                                        tint = if (currentTab == AppTab.USER_PROFILE) JevGoldAccent else JevTextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = userProfile?.username?.take(8) ?: "Quant",
                                        color = if (currentTab == AppTab.USER_PROFILE) JevGoldAccent else JevTextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Quick Switch to Blueprints/Docs
                            FilledTonalButton(
                                onClick = { viewModel.selectTab(AppTab.BLUEPRINTS) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (currentTab == AppTab.BLUEPRINTS) JevCyanPrimary.copy(alpha = 0.25f) else JevDarkSurfaceElevated,
                                    contentColor = if (currentTab == AppTab.BLUEPRINTS) JevCyanPrimary else JevTextSecondary
                                ),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp).testTag("top_btn_blueprints")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Book,
                                    contentDescription = "Docs",
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Docs", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Secondary Quick-Switch Navigation Strip for Instant Access
                    androidx.compose.foundation.lazy.LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(JevDarkBg)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val navItems = listOf(
                            Triple(AppTab.LIVE_MARKETS, "Markets", Icons.Default.ShowChart),
                            Triple(AppTab.CEX_MARKET, "CEX Market", Icons.Default.CurrencyExchange),
                            Triple(AppTab.TRADE_JOURNAL, "Trade Journal", Icons.Default.AutoStories),
                            Triple(AppTab.API_BINDINGS, "API Vault", Icons.Default.VpnKey),
                            Triple(AppTab.TRADING_DESK, "Signals", Icons.Default.TrendingUp),
                            Triple(AppTab.FLASH_LOAN, "Flash Loan", Icons.Default.FlashOn),
                            Triple(AppTab.USER_PROFILE, "Profile", Icons.Default.AccountCircle),
                            Triple(AppTab.AGENT_GATING, "Agent Gating", Icons.Default.Security),
                            Triple(AppTab.PLAYGROUND, "Jev Engine", Icons.Default.Terminal),
                            Triple(AppTab.BLUEPRINTS, "Architecture", Icons.Default.Code)
                        )

                        items(navItems) { (tab, label, icon) ->
                            val isSelected = currentTab == tab
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.selectTab(tab) },
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                    }
                                },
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
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
                                modifier = Modifier.height(26.dp).testTag("quick_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = JevDarkSurface,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars,
                modifier = Modifier.testTag("main_bottom_nav")
            ) {
                // 1. Live Crypto Markets
                NavigationBarItem(
                    selected = currentTab == AppTab.LIVE_MARKETS,
                    onClick = { viewModel.selectTab(AppTab.LIVE_MARKETS) },
                    icon = { Icon(Icons.Default.ShowChart, contentDescription = "Markets") },
                    label = { Text("Markets", fontSize = 10.sp, fontWeight = if (currentTab == AppTab.LIVE_MARKETS) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = JevCyanPrimary,
                        selectedTextColor = JevCyanPrimary,
                        unselectedIconColor = JevTextMuted,
                        unselectedTextColor = JevTextMuted,
                        indicatorColor = JevCyanPrimary.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.testTag("tab_live_markets")
                )

                // 2. CEX Market (CEX-to-CEX Arbitrage Trading) - Right beside "Markets"
                NavigationBarItem(
                    selected = currentTab == AppTab.CEX_MARKET,
                    onClick = { viewModel.selectTab(AppTab.CEX_MARKET) },
                    icon = { Icon(Icons.Default.CurrencyExchange, contentDescription = "CEX Market") },
                    label = { Text("CEX Market", fontSize = 10.sp, fontWeight = if (currentTab == AppTab.CEX_MARKET) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = JevCyanPrimary,
                        selectedTextColor = JevCyanPrimary,
                        unselectedIconColor = JevTextMuted,
                        unselectedTextColor = JevTextMuted,
                        indicatorColor = JevCyanPrimary.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.testTag("tab_cex_market")
                )

                // 3. Trade Journal
                NavigationBarItem(
                    selected = currentTab == AppTab.TRADE_JOURNAL,
                    onClick = { viewModel.selectTab(AppTab.TRADE_JOURNAL) },
                    icon = { Icon(Icons.Default.AutoStories, contentDescription = "Journal") },
                    label = { Text("Journal", fontSize = 10.sp, fontWeight = if (currentTab == AppTab.TRADE_JOURNAL) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = JevCyanPrimary,
                        selectedTextColor = JevCyanPrimary,
                        unselectedIconColor = JevTextMuted,
                        unselectedTextColor = JevTextMuted,
                        indicatorColor = JevCyanPrimary.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.testTag("tab_trade_journal")
                )

                // 3. API & Wallet Bindings Vault
                NavigationBarItem(
                    selected = currentTab == AppTab.API_BINDINGS,
                    onClick = { viewModel.selectTab(AppTab.API_BINDINGS) },
                    icon = { Icon(Icons.Default.VpnKey, contentDescription = "API Vault") },
                    label = { Text("API Vault", fontSize = 10.sp, fontWeight = if (currentTab == AppTab.API_BINDINGS) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = JevGoldAccent,
                        selectedTextColor = JevGoldAccent,
                        unselectedIconColor = JevTextMuted,
                        unselectedTextColor = JevTextMuted,
                        indicatorColor = JevGoldAccent.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.testTag("tab_api_bindings")
                )

                // 4. Arkham / Nansen Trading Signals
                NavigationBarItem(
                    selected = currentTab == AppTab.TRADING_DESK,
                    onClick = { viewModel.selectTab(AppTab.TRADING_DESK) },
                    icon = { Icon(Icons.Default.TrendingUp, contentDescription = "Signals") },
                    label = { Text("Signals", fontSize = 10.sp, fontWeight = if (currentTab == AppTab.TRADING_DESK) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = JevCyanPrimary,
                        selectedTextColor = JevCyanPrimary,
                        unselectedIconColor = JevTextMuted,
                        unselectedTextColor = JevTextMuted,
                        indicatorColor = JevCyanPrimary.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.testTag("tab_trading_desk")
                )

                // 5. Flash Loan Arbitrage
                NavigationBarItem(
                    selected = currentTab == AppTab.FLASH_LOAN,
                    onClick = { viewModel.selectTab(AppTab.FLASH_LOAN) },
                    icon = { Icon(Icons.Default.FlashOn, contentDescription = "Flash Loan") },
                    label = { Text("Flash Loan", fontSize = 10.sp, fontWeight = if (currentTab == AppTab.FLASH_LOAN) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = JevCyanPrimary,
                        selectedTextColor = JevCyanPrimary,
                        unselectedIconColor = JevTextMuted,
                        unselectedTextColor = JevTextMuted,
                        indicatorColor = JevCyanPrimary.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.testTag("tab_flash_loan")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.LIVE_MARKETS -> LiveMarketPricesScreen(viewModel = viewModel)
                AppTab.CEX_MARKET -> CexMarketScreen(viewModel = viewModel)
                AppTab.TRADE_JOURNAL -> TradeJournalScreen(viewModel = viewModel)
                AppTab.API_BINDINGS -> ApiBindingsScreen(viewModel = viewModel)
                AppTab.TRADING_DESK -> TradingDeskScreen(viewModel = viewModel)
                AppTab.FLASH_LOAN -> FlashLoanScreen(viewModel = viewModel)
                AppTab.USER_PROFILE -> UserProfileScreen(viewModel = viewModel)
                AppTab.AGENT_GATING -> AgentGatingScreen(viewModel = viewModel)
                AppTab.PLAYGROUND -> PlaygroundScreen(viewModel = viewModel)
                AppTab.BLUEPRINTS -> BlueprintsScreen(viewModel = viewModel)
            }
        }
    }
}
