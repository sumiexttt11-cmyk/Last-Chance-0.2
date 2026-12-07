package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.auth.GamingTextField
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WalletScreen(
    profile: UserProfile?,
    transactions: List<WalletTransaction>,
    isActionLoading: Boolean,
    onBack: () -> Unit,
    onBuyMore: () -> Unit,
    onWithdrawSubmit: (amount: Long, upiId: String, onDone: () -> Unit) -> Unit
) {
    var showWithdrawDialog by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CrispWhite)
            }
            Text("My Wallet", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Total Balance & Split Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(CrimsonDark.copy(alpha = 0.45f), CharcoalSurface)
                                )
                            )
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("TOTAL BALANCE", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "₹${profile?.totalBalance ?: 0}",
                            style = MaterialTheme.typography.displayLarge,
                            color = GoldAccent
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(PitchBlack.copy(alpha = 0.6f))
                                .border(1.dp, CharcoalBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("DEPOSIT BALANCE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("₹${profile?.depositBalance ?: 0}", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(34.dp)
                                    .background(CharcoalBorder)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("WIN BALANCE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("₹${profile?.winBalance ?: 0}", style = MaterialTheme.typography.titleLarge, color = EmeraldGreen)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onBuyMore,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("wallet_buy_more_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
                            ) {
                                Icon(Icons.Default.AddCircle, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buy More", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = { showWithdrawDialog = true },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("wallet_withdraw_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = CrispWhite)
                            ) {
                                Icon(Icons.Default.NorthEast, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Withdraw", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Wallet History Section Title
            item {
                Text(
                    text = "WALLET HISTORY",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite
                )
            }

            if (transactions.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, null, tint = SlateMuted, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No transactions yet", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text("Deposits, match entry fees, and prize payouts appear here.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        }
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    val isCredit = tx.type == "credit"
                    val formattedTime = tx.createdAt?.toDate()?.let { dateFormat.format(it) }
                        ?: dateFormat.format(Date())

                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, CharcoalBorder),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isCredit) EmeraldGreen.copy(alpha = 0.16f) else CrimsonPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCredit) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                    contentDescription = tx.type,
                                    tint = if (isCredit) EmeraldGreen else CrimsonBright
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.description, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                Text("TX: ${tx.id.take(14)} • $formattedTime", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${if (isCredit) "+" else "-"}₹${tx.amount}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCredit) EmeraldGreen else CrimsonBright
                                )
                                Text(
                                    text = "Bal: ₹${tx.balanceAfter}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWithdrawDialog) {
        val winBal = profile?.winBalance ?: 0L
        var amountText by remember { mutableStateOf("") }
        var upiId by remember { mutableStateOf("") }
        var localError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!isActionLoading) showWithdrawDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Withdraw Winnings", style = MaterialTheme.typography.titleLarge, color = CrispWhite) },
            text = {
                Column {
                    Text("Available Win Balance: ₹$winBal (Min ₹20)", style = MaterialTheme.typography.bodyMedium, color = EmeraldGreen)
                    Spacer(modifier = Modifier.height(12.dp))
                    GamingTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                        label = "Amount (₹)",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GamingTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = "Your UPI ID (e.g. name@okaxis)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (localError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(localError!!, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        when {
                            amt < 20L -> localError = "Minimum withdrawal is ₹20"
                            amt > winBal -> localError = "Insufficient Win Balance"
                            !upiId.contains("@") -> localError = "Enter a valid UPI ID"
                            else -> {
                                localError = null
                                onWithdrawSubmit(amt, upiId) { showWithdrawDialog = false }
                            }
                        }
                    },
                    enabled = !isActionLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) {
                    if (isActionLoading) CircularProgressIndicator(Modifier.size(18.dp), color = CrispWhite, strokeWidth = 2.dp)
                    else Text("Withdraw", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWithdrawDialog = false }, enabled = !isActionLoading) {
                    Text("Cancel", color = SlateMuted)
                }
            }
        )
    }
}
