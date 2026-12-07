package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppPaymentConfig
import com.example.data.model.DepositRequest
import com.example.data.model.UserProfile
import com.example.ui.auth.GamingTextField
import com.example.ui.components.UpiQrCard
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RechargeScreen(
    profile: UserProfile?,
    paymentConfig: AppPaymentConfig,
    deposits: List<DepositRequest>,
    isActionLoading: Boolean,
    onBack: () -> Unit,
    onSubmitDeposit: (amount: Long, utr: String, onSuccess: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var amountInput by remember { mutableStateOf("100") }
    var showPaymentStep by remember { mutableStateOf(false) }
    var utrInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val quickChips = listOf(20L, 50L, 100L, 200L, 500L, 1000L)
    val parsedAmount = amountInput.toLongOrNull() ?: 0L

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("recharge_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CrispWhite)
                }
                Text("Recharge Wallet", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
            }
            Text(
                text = "Bal: ₹${profile?.totalBalance ?: 0}",
                style = MaterialTheme.typography.titleMedium,
                color = GoldAccent,
                modifier = Modifier.padding(end = 12.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Amount Input & Quick Chips Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, CrimsonBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ADD COINS (₹)", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text(
                                text = "Limit: ₹${paymentConfig.minDeposit} ~ ₹${paymentConfig.maxDeposit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        GamingTextField(
                            value = amountInput,
                            onValueChange = {
                                amountInput = it.filter { c -> c.isDigit() }.take(5)
                                errorText = null
                            },
                            label = "Enter Amount (₹)",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.fillMaxWidth().testTag("recharge_amount_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            quickChips.forEach { chipAmount ->
                                val selected = parsedAmount == chipAmount
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) CrimsonPrimary else CharcoalElevated)
                                        .border(
                                            1.dp,
                                            if (selected) GoldAccent else CharcoalBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            amountInput = chipAmount.toString()
                                            errorText = null
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .testTag("recharge_chip_$chipAmount")
                                ) {
                                    Text(
                                        text = "₹$chipAmount",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CrispWhite
                                    )
                                }
                            }
                        }

                        if (errorText != null && !showPaymentStep) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(errorText!!, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (parsedAmount < paymentConfig.minDeposit || parsedAmount > paymentConfig.maxDeposit) {
                                    errorText = "Enter amount between ₹${paymentConfig.minDeposit} and ₹${paymentConfig.maxDeposit}"
                                } else {
                                    errorText = null
                                    showPaymentStep = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("recharge_proceed_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
                        ) {
                            Icon(Icons.Default.QrCode2, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Recharge ₹$parsedAmount", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Dynamic QR Code & UPI Payment Step
            if (showPaymentStep) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, GoldAccent),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "STEP 2: SCAN QR OR PAY VIA UPI",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldAccent
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            UpiQrCard(
                                upiId = paymentConfig.upiId,
                                payeeName = paymentConfig.payeeName,
                                amount = parsedAmount,
                                qrImageUrl = paymentConfig.qrImageUrl
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CharcoalElevated)
                                    .border(1.dp, CharcoalBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("UPI ID", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    Text(paymentConfig.upiId, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                }
                                Button(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("UPI ID", paymentConfig.upiId))
                                        Toast.makeText(context, "UPI ID copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                    modifier = Modifier.testTag("copy_upi_button")
                                ) {
                                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy UPI ID", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            GamingTextField(
                                value = utrInput,
                                onValueChange = {
                                    utrInput = it.filter { c -> c.isDigit() }.take(12)
                                    errorText = null
                                },
                                label = "12-Digit UTR / Reference ID",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.fillMaxWidth().testTag("utr_input")
                            )

                            if (errorText != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(errorText!!, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    if (!utrInput.matches(Regex("^[0-9]{12}$"))) {
                                        errorText = "Please enter the exact 12-digit numeric UTR ID."
                                    } else {
                                        errorText = null
                                        onSubmitDeposit(parsedAmount, utrInput) {
                                            utrInput = ""
                                            showPaymentStep = false
                                        }
                                    }
                                },
                                enabled = !isActionLoading,
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_utr_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
                            ) {
                                if (isActionLoading) {
                                    CircularProgressIndicator(Modifier.size(20.dp), color = PitchBlack, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Verified, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Submit 12-Digit UTR", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // Deposits History Section
            item {
                Text("DEPOSITS HISTORY", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
            }

            if (deposits.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No deposit requests yet. Submitted UTR requests update automatically once reviewed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(deposits, key = { it.id }) { dep ->
                    val statusColor = when (dep.status) {
                        "approved" -> EmeraldGreen
                        "rejected" -> ErrorRed
                        else -> GoldAccent
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, CharcoalBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dep.depositRequestId, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                Text("UTR: ${dep.utrNumber}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                if (!dep.adminNote.isNullOrBlank()) {
                                    Text(dep.adminNote, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("₹${dep.amount}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = CrispWhite)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(statusColor.copy(alpha = 0.16f))
                                        .border(1.dp, statusColor, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = dep.status.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
