package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Contest
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.ui.components.LastChanceShieldEmblem
import com.example.ui.components.RoomCredentialsPanel
import com.example.ui.components.extractRoomCredentials
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateMuted

@Composable
fun LeaderboardScreen(
    entries: List<LeaderboardEntry>,
    currentUserId: String
) {
    Column(modifier = Modifier.fillMaxSize().background(PitchBlack)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EmojiEvents, null, tint = GoldAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text("TOP PLAYERS", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
            }
        }

        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Leaderboard updates as players join & win matches.", color = SlateMuted)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(entries, key = { _, e -> e.id }) { index, entry ->
                    val isMe = entry.userId == currentUserId
                    val rankColor = when (index) {
                        0 -> GoldAccent
                        1 -> CrispWhite
                        2 -> CrimsonBright
                        else -> SlateMuted
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (isMe) CharcoalElevated else CharcoalSurface),
                        border = BorderStroke(1.dp, if (isMe) GoldAccent else CharcoalBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(rankColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("#${index + 1}", style = MaterialTheme.typography.labelLarge, color = rankColor)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.username, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                Text("${entry.matchesPlayed} Matches • ${entry.totalKills} Kills", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                            Text("₹${entry.totalEarning}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = GoldAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EarnScreen(
    profile: UserProfile?,
    onBrowseContests: () -> Unit
) {
    val context = LocalContext.current
    val referralCode = profile?.referralCode?.ifBlank { "LASTCHANCE" } ?: "LASTCHANCE"

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PitchBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CrimsonBorder),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LastChanceShieldEmblem(size = 86.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("REFER & EARN COINS", style = MaterialTheme.typography.headlineMedium, color = CrispWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Invite your squad to Last Chance using your unique referral code. Earn bonus coins when they play their first tournament.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CharcoalElevated)
                            .border(1.dp, GoldAccent, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("YOUR REFERRAL CODE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text(referralCode, style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                        }
                        IconButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Referral Code", referralCode))
                            Toast.makeText(context, "Referral code copied!", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.ContentCopy, "Copy referral code", tint = CrispWhite)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Join me on Last Chance Esports! Use my referral code $referralCode to enter daily BR & CS tournaments."
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Referral Code"))
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                    ) {
                        Icon(Icons.Default.Share, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Invite Squad", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CharcoalBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CardGiftcard, null, tint = EmeraldGreen, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Per-Kill Cash Rewards", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("Earn ₹15–₹25 per kill across BR Full Map & Clash Squad lobbies.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                    }
                    TextButton(onClick = onBrowseContests) {
                        Text("Play", color = GoldAccent)
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<UserNotification>,
    contests: List<Contest> = emptyList(),
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission handled gracefully */ }

    Column(modifier = Modifier.fillMaxSize().background(PitchBlack)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CrispWhite)
                }
                Text("Notifications", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                TextButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                    Icon(Icons.Default.NotificationsActive, null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Enable Push", color = GoldAccent, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (notifications.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No alerts yet. Room IDs & deposit approvals arrive here.", color = SlateMuted)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    val roomCreds = extractRoomCredentials(notif, contests)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (notif.readStatus) CharcoalSurface else CharcoalElevated),
                        border = BorderStroke(1.dp, if (notif.readStatus) CharcoalBorder else CrimsonPrimary),
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (!notif.readStatus) onMarkRead(notif.id)
                        }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = notif.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!notif.readStatus) {
                                    Text("NEW", style = MaterialTheme.typography.labelSmall, color = CrimsonBright)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                            if (roomCreds != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                RoomCredentialsPanel(
                                    roomId = roomCreds.first,
                                    roomPassword = roomCreds.second,
                                    title = "SHARED ROOM ID & PASSWORD",
                                    testTagPrefix = "notif_room_${notif.id}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
