package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.data.local.UserProfileEntity
import com.example.ui.MainViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(viewModel: MainViewModel) {
    val userProfile by viewModel.userProfile.collectAsState()
    val context = LocalContext.current
    var showLoginDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val profile = userProfile ?: UserProfileEntity()

    Scaffold(
        containerColor = JevDarkBg
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile Cockpit Hero Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JevDarkSurfaceElevated),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(JevCyanPrimary.copy(alpha = 0.35f))),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("user_profile_hero_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(JevCyanPrimary.copy(alpha = 0.2f))
                                        .border(2.dp, JevCyanPrimary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = "User Avatar",
                                        tint = JevCyanPrimary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = profile.username,
                                            color = JevTextPrimary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = JevGoldAccent.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = profile.accountTier.uppercase(),
                                                color = JevGoldAccent,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = profile.email,
                                        color = JevTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = { showLoginDialog = true },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = JevDarkSurface,
                                    contentColor = JevCyanPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("btn_switch_account")
                            ) {
                                Icon(Icons.Default.SwitchAccount, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (profile.isLoggedIn) "Switch" else "Log In", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Bound Wallets Strip
                        Surface(
                            color = JevDarkBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = JevCyanPrimary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("EVM Execution Wallet", color = JevTextMuted, fontSize = 10.sp)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("EVM Wallet", profile.boundEvmAddress))
                                            Toast.makeText(context, "EVM Address copied", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Text(profile.boundEvmAddress, color = JevCyanPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = JevTextMuted, modifier = Modifier.size(12.dp))
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.ElectricBolt, contentDescription = null, tint = JevGoldAccent, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Solana DeFi Wallet", color = JevTextMuted, fontSize = 10.sp)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Solana Wallet", profile.boundSolanaAddress))
                                            Toast.makeText(context, "Solana Address copied", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Text(profile.boundSolanaAddress, color = JevGoldAccent, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = JevTextMuted, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Trading Risk & Strategy Preferences Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JevDarkSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("user_risk_preferences_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = JevCyanPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Trader Risk & Rules", color = JevTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }

                            TextButton(onClick = { showEditProfileDialog = true }) {
                                Text("Edit Settings", color = JevCyanPrimary, fontSize = 11.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        ProfilePreferenceRow(
                            label = "Risk Tolerance Profile",
                            value = profile.riskTolerance,
                            badgeColor = when (profile.riskTolerance) {
                                "Aggressive" -> JevRedNegative
                                "Moderate" -> JevGoldAccent
                                else -> JevGreenPositive
                            }
                        )

                        ProfilePreferenceRow(
                            label = "Target Monthly Return",
                            value = "+${profile.targetMonthlyReturnPct}% PnL",
                            badgeColor = JevGreenPositive
                        )

                        ProfilePreferenceRow(
                            label = "Max Drawdown Guardrail",
                            value = "${profile.maxDrawdownLimitPct}% Hard Stop",
                            badgeColor = JevRedNegative
                        )

                        ProfilePreferenceRow(
                            label = "Base Currency",
                            value = profile.preferredCurrency,
                            badgeColor = JevCyanPrimary
                        )

                        ProfilePreferenceRow(
                            label = "Two-Factor Auth Lock",
                            value = if (profile.isTwoFactorEnabled) "ACTIVE (TOTP / Biometric)" else "DISABLED",
                            badgeColor = if (profile.isTwoFactorEnabled) JevGreenPositive else JevTextMuted
                        )
                    }
                }
            }

            // Security & Database Vault Section
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JevDarkSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("user_security_vault_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Storage, contentDescription = null, tint = JevCyanPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Local Room Database & Storage", color = JevTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "SQLite Room Database v3 is managing full local state persistence: Audit Logs, Decision Trees, Trading Signals, API Key Vaults, and Journal Ledgers.",
                            color = JevTextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val backupJson = """
                                        {
                                          "user": "${profile.username}",
                                          "tier": "${profile.accountTier}",
                                          "evm": "${profile.boundEvmAddress}",
                                          "solana": "${profile.boundSolanaAddress}",
                                          "exported_at": ${System.currentTimeMillis()}
                                        }
                                    """.trimIndent()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Backup", backupJson))
                                    Toast.makeText(context, "Profile Vault JSON copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = JevTextSecondary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).testTag("btn_export_vault_json")
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Backup JSON", fontSize = 11.sp)
                            }

                            FilledTonalButton(
                                onClick = {
                                    viewModel.logoutUser()
                                    Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = JevRedNegative.copy(alpha = 0.15f),
                                    contentColor = JevRedNegative
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).testTag("btn_logout_user")
                            ) {
                                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sign Out", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Login / Switch Account Dialog
    if (showLoginDialog) {
        UserLoginDialog(
            currentProfile = profile,
            onDismiss = { showLoginDialog = false },
            onLogin = { username, email, tier ->
                viewModel.loginUser(username, email, tier)
                showLoginDialog = false
                Toast.makeText(context, "Logged in as $username ($tier)", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Edit Profile Settings Dialog
    if (showEditProfileDialog) {
        EditProfileSettingsDialog(
            profile = profile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                viewModel.updateUserProfile(updated)
                showEditProfileDialog = false
                Toast.makeText(context, "Preferences saved to Room DB", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun ProfilePreferenceRow(
    label: String,
    value: String,
    badgeColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = JevTextMuted, fontSize = 12.sp)
        Surface(
            color = badgeColor.copy(alpha = 0.15f),
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = value,
                color = badgeColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun UserLoginDialog(
    currentProfile: UserProfileEntity,
    onDismiss: () -> Unit,
    onLogin: (String, String, String) -> Unit
) {
    var username by remember { mutableStateOf(currentProfile.username) }
    var email by remember { mutableStateOf(currentProfile.email) }
    var password by remember { mutableStateOf("••••••••••••") }
    var accountTier by remember { mutableStateOf(currentProfile.accountTier) }

    val tiers = listOf("Pro Trader", "Institutional Fund", "DeGen Quant")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JevDarkSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = JevCyanPrimary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Trader Authentication & Identity", color = JevTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Trader Username / Call-sign") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                    modifier = Modifier.fillMaxWidth().testTag("input_login_username")
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Institutional Email") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                    modifier = Modifier.fillMaxWidth().testTag("input_login_email")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Trader Password / API Key Secret") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                    modifier = Modifier.fillMaxWidth().testTag("input_login_password")
                )

                Text("Trader Account Tier", color = JevTextMuted, fontSize = 11.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tiers.forEach { tier ->
                        val isSelected = accountTier == tier
                        FilterChip(
                            selected = isSelected,
                            onClick = { accountTier = tier },
                            label = { Text(tier, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = JevGoldAccent.copy(alpha = 0.25f),
                                selectedLabelColor = JevGoldAccent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onLogin(username.trim(), email.trim(), accountTier) },
                colors = ButtonDefaults.buttonColors(containerColor = JevCyanPrimary, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_confirm_login")
            ) {
                Text("Sign In & Authorize", fontWeight = FontWeight.Bold)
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
fun EditProfileSettingsDialog(
    profile: UserProfileEntity,
    onDismiss: () -> Unit,
    onSave: (UserProfileEntity) -> Unit
) {
    var riskTolerance by remember { mutableStateOf(profile.riskTolerance) }
    var targetReturnStr by remember { mutableStateOf(profile.targetMonthlyReturnPct.toString()) }
    var maxDrawdownStr by remember { mutableStateOf(profile.maxDrawdownLimitPct.toString()) }
    var evmAddress by remember { mutableStateOf(profile.boundEvmAddress) }
    var solAddress by remember { mutableStateOf(profile.boundSolanaAddress) }
    var twoFactorChecked by remember { mutableStateOf(profile.isTwoFactorEnabled) }

    val riskOptions = listOf("Conservative", "Moderate", "Aggressive")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JevDarkSurface,
        title = {
            Text("Edit Risk & Strategy Rules", color = JevTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Risk Tolerance", color = JevTextMuted, fontSize = 11.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    riskOptions.forEach { r ->
                        val isSelected = riskTolerance == r
                        FilterChip(
                            selected = isSelected,
                            onClick = { riskTolerance = r },
                            label = { Text(r, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = JevCyanPrimary.copy(alpha = 0.25f),
                                selectedLabelColor = JevCyanPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = targetReturnStr,
                    onValueChange = { targetReturnStr = it },
                    label = { Text("Target Monthly Return (%)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = maxDrawdownStr,
                    onValueChange = { maxDrawdownStr = it },
                    label = { Text("Max Drawdown Circuit Breaker (%)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = evmAddress,
                    onValueChange = { evmAddress = it },
                    label = { Text("Primary EVM Wallet (0x...)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = solAddress,
                    onValueChange = { solAddress = it },
                    label = { Text("Solana DeFi Wallet") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = JevCyanPrimary),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enforce 2FA / Biometric Gate", color = JevTextPrimary, fontSize = 12.sp)
                    Switch(
                        checked = twoFactorChecked,
                        onCheckedChange = { twoFactorChecked = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = JevCyanPrimary)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = profile.copy(
                        riskTolerance = riskTolerance,
                        targetMonthlyReturnPct = targetReturnStr.toDoubleOrNull() ?: profile.targetMonthlyReturnPct,
                        maxDrawdownLimitPct = maxDrawdownStr.toDoubleOrNull() ?: profile.maxDrawdownLimitPct,
                        boundEvmAddress = evmAddress.trim(),
                        boundSolanaAddress = solAddress.trim(),
                        isTwoFactorEnabled = twoFactorChecked
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = JevCyanPrimary, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save Preferences", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = JevTextSecondary)
            }
        }
    )
}
