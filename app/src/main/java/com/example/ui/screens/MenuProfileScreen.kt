package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppPaymentConfig
import com.example.data.model.UserProfile
import com.example.ui.auth.GamingTextField
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateMuted

@Composable
fun MenuProfileScreen(
    profile: UserProfile?,
    paymentConfig: AppPaymentConfig,
    isAdmin: Boolean,
    isActionLoading: Boolean,
    onOpenWallet: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onUpdateProfile: (
        firstName: String,
        lastName: String,
        username: String,
        mobile: String,
        email: String,
        ign: String,
        uid: String,
        onDone: () -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showEditProfile by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Circular Profile Avatar + Username Header
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .border(3.dp, CrimsonPrimary, CircleShape)
                        .background(CharcoalSurface)
                        .padding(4.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_brand_emblem),
                        contentDescription = "Profile Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.5.dp, GoldAccent, CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = profile?.username?.ifBlank { "Last Chance Player" } ?: "Last Chance Player",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrispWhite
                )
                Text(
                    text = "IGN: ${profile?.inGameName?.ifBlank { "Not Set" }}  •  UID: ${profile?.inGameUid?.ifBlank { "---" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldAccent
                )
            }
        }

        // 3-Column Stats Card: Matches Played, Total Kills, Total Earning
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CrimsonBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn("Matches Played", "${profile?.matchesPlayed ?: 0}", CrispWhite, Modifier.weight(1f))
                    StatColumn("Total Kills", "${profile?.totalKills ?: 0}", CrimsonPrimary, Modifier.weight(1f))
                    StatColumn("Total Earning", "₹${profile?.totalEarning ?: 0}", GoldAccent, Modifier.weight(1f))
                }
            }
        }

        // Navigation List
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CharcoalBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column {
                    MenuRowItem(Icons.Default.Person, "My Profile", "Edit details & in-game UID", GoldAccent, "menu_my_profile") {
                        showEditProfile = true
                    }
                    HorizontalDivider(color = CharcoalBorder)
                    MenuRowItem(Icons.Default.AccountBalanceWallet, "My Wallet", "Balance ₹${profile?.totalBalance ?: 0} • History", EmeraldGreen, "menu_my_wallet") {
                        onOpenWallet()
                    }
                    HorizontalDivider(color = CharcoalBorder)
                    MenuRowItem(Icons.Default.BarChart, "My Statistics", "Kills, earnings & win breakdown", CrimsonPrimary, "menu_my_stats") {
                        showStatsDialog = true
                    }
                    HorizontalDivider(color = CharcoalBorder)
                    MenuRowItem(Icons.Default.Leaderboard, "Top Players (Leaderboard)", "Global rankings", GoldAccent, "menu_leaderboard") {
                        onOpenLeaderboard()
                    }
                    HorizontalDivider(color = CharcoalBorder)
                    MenuRowItem(Icons.Default.Notifications, "Notifications", "Room IDs & deposit alerts", CrispWhite, "menu_notifications") {
                        onOpenNotifications()
                    }
                    HorizontalDivider(color = CharcoalBorder)
                    MenuRowItem(Icons.Default.SupportAgent, "Contact Us", "WhatsApp / Telegram / Support", EmeraldGreen, "menu_contact") {
                        showContactDialog = true
                    }
                    if (isAdmin) {
                        HorizontalDivider(color = CharcoalBorder)
                        MenuRowItem(Icons.Default.AdminPanelSettings, "Admin Console", "Manage contests, rooms, deposits & QR", GoldAccent, "menu_admin") {
                            onOpenAdminConsole()
                        }
                    }
                }
            }
        }

        // Sign Out Button
        item {
            Button(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("menu_sign_out_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CharcoalElevated, contentColor = CrimsonPrimary),
                border = BorderStroke(1.dp, CrimsonBorder)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    // Edit Profile Dialog
    if (showEditProfile && profile != null) {
        var first by remember { mutableStateOf(profile.firstName) }
        var last by remember { mutableStateOf(profile.lastName) }
        var username by remember { mutableStateOf(profile.username) }
        var mobile by remember { mutableStateOf(profile.mobileNumber) }
        var ign by remember { mutableStateOf(profile.inGameName) }
        var gameUid by remember { mutableStateOf(profile.inGameUid) }

        AlertDialog(
            onDismissRequest = { if (!isActionLoading) showEditProfile = false },
            containerColor = CharcoalSurface,
            title = { Text("Edit My Profile", style = MaterialTheme.typography.titleLarge, color = CrispWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GamingTextField(first, { first = it }, "First Name", Modifier.weight(1f))
                        GamingTextField(last, { last = it }, "Last Name", Modifier.weight(1f))
                    }
                    GamingTextField(username, { username = it }, "Username", Modifier.fillMaxWidth())
                    GamingTextField(mobile, { mobile = it.filter { c -> c.isDigit() }.take(10) }, "Mobile (+91)", Modifier.fillMaxWidth())
                    GamingTextField(ign, { ign = it }, "In-Game Name", Modifier.fillMaxWidth())
                    GamingTextField(gameUid, { gameUid = it }, "In-Game UID", Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(first, last, username, mobile, profile.email, ign, gameUid) {
                            showEditProfile = false
                        }
                    },
                    enabled = !isActionLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
                ) {
                    if (isActionLoading) CircularProgressIndicator(Modifier.size(18.dp), color = PitchBlack, strokeWidth = 2.dp)
                    else Text("Save Changes", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }

    // Statistics Dialog
    if (showStatsDialog) {
        AlertDialog(
            onDismissRequest = { showStatsDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("My Statistics", style = MaterialTheme.typography.titleLarge, color = CrispWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Username: ${profile?.username ?: "-"}", color = CrispWhite)
                    Text("In-Game UID: ${profile?.inGameUid ?: "-"}", color = GoldAccent)
                    Text("Matches Played: ${profile?.matchesPlayed ?: 0}", color = SlateMuted)
                    Text("Total Kills: ${profile?.totalKills ?: 0}", color = CrimsonPrimary)
                    Text("Total Winnings: ₹${profile?.totalEarning ?: 0}", color = EmeraldGreen)
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatsDialog = false }) { Text("Close", color = GoldAccent) }
            }
        )
    }

    // Contact Us Dialog
    if (showContactDialog) {
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Last Chance Support", style = MaterialTheme.typography.titleLarge, color = CrispWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Need help with deposits, room IDs, or match disputes? Reach our official channels:", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(paymentConfig.supportWhatsApp)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
                    ) {
                        Text("Open WhatsApp Support", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(paymentConfig.supportTelegram)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                    ) {
                        Text("Join Telegram Channel", style = MaterialTheme.typography.labelLarge)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showContactDialog = false }) { Text("Close", color = GoldAccent) }
            }
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
    }
}

@Composable
private fun MenuRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SlateMuted)
    }
}
