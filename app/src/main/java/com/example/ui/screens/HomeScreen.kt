package com.example.ui.screens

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Contest
import com.example.data.model.GameMode
import com.example.data.model.JoinedContest
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.ui.components.GameModeBannerArt
import com.example.ui.components.LastChanceHeaderBrand
import com.example.ui.components.RoomCredentialsPanel
import com.example.ui.components.extractRoomCredentials
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfile?,
    contests: List<Contest>,
    joinedContests: List<JoinedContest>,
    notifications: List<UserNotification>,
    unreadNotificationCount: Int,
    isAdmin: Boolean,
    onOpenWallet: () -> Unit,
    onOpenNotifications: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onOpenProfileMenu: () -> Unit,
    onSelectGameMode: (GameMode) -> Unit,
    onOpenAdminConsole: () -> Unit,
    onPublishStarterData: () -> Unit
) {
    var selectedMatchFilter by remember { mutableStateOf<String?>(null) }

    val ongoingCount = remember(joinedContests) { joinedContests.count { it.status == "ongoing" } }
    val upcomingCount = remember(joinedContests) { joinedContests.count { it.status == "upcoming" } }
    val completedCount = remember(joinedContests) { joinedContests.count { it.status == "completed" } }
    val latestNotification = remember(notifications) {
        notifications.firstOrNull { !it.readStatus } ?: notifications.firstOrNull()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Top Header Bar + Top-Middle Notification Strip
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(CrimsonDark.copy(alpha = 0.28f), PitchBlack)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { onOpenProfileMenu() }
                            .testTag("home_header_profile")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_brand_emblem),
                            contentDescription = "Player avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, CrimsonPrimary, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        LastChanceHeaderBrand()
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isAdmin) {
                            IconButton(
                                onClick = onOpenAdminConsole,
                                modifier = Modifier.testTag("home_admin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "Admin Panel",
                                    tint = GoldAccent
                                )
                            }
                        }

                        // Gold Coin Wallet Pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GoldDark.copy(alpha = 0.45f))
                                .border(1.dp, GoldAccent, RoundedCornerShape(50))
                                .clickable { onOpenWallet() }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("home_wallet_pill"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wallet,
                                contentDescription = "Wallet balance",
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "₹${profile?.totalBalance ?: 0}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispWhite
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Box {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.testTag("home_notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notifications",
                                    tint = CrispWhite
                                )
                            }
                            if (unreadNotificationCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(CrimsonBright),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unreadNotificationCount.coerceAtMost(9).toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = CrispWhite
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Top-Middle Centered Notification Banner
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    HomeTopMiddleNotificationCard(
                        latestNotification = latestNotification,
                        unreadCount = unreadNotificationCount,
                        contests = contests,
                        onOpenNotifications = {
                            if (latestNotification != null && !latestNotification.readStatus) {
                                onMarkNotificationRead(latestNotification.id)
                            }
                            onOpenNotifications()
                        },
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                    )
                }
            }
        }

        // Admin Quick Setup Banner when Admin is signed in & contests are empty
        if (isAdmin && contests.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, null, tint = GoldAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Admin Setup Ready", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "No live contests in Firestore yet. Publish the 6 esports modes & UPI payment config instantly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onPublishStarterData,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
                            ) {
                                Text("Publish Starter Contests", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = onOpenAdminConsole,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                            ) {
                                Text("Admin Panel", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // My Matches Section
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    text = "MY MATCHES",
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp),
                    color = CrispWhite
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MatchStatusCard(
                        title = "Ongoing",
                        count = ongoingCount,
                        icon = Icons.Default.PlayCircle,
                        accent = CrimsonBright,
                        modifier = Modifier.weight(1f).testTag("my_matches_ongoing"),
                        onClick = { selectedMatchFilter = "ongoing" }
                    )
                    MatchStatusCard(
                        title = "Upcoming",
                        count = upcomingCount,
                        icon = Icons.Default.Schedule,
                        accent = GoldAccent,
                        modifier = Modifier.weight(1f).testTag("my_matches_upcoming"),
                        onClick = { selectedMatchFilter = "upcoming" }
                    )
                    MatchStatusCard(
                        title = "Completed",
                        count = completedCount,
                        icon = Icons.Default.CheckCircle,
                        accent = EmeraldGreen,
                        modifier = Modifier.weight(1f).testTag("my_matches_completed"),
                        onClick = { selectedMatchFilter = "completed" }
                    )
                }
            }
        }

        // Esports Games Section Title
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ESPORTS GAMES",
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp),
                    color = CrispWhite
                )
                Text(
                    text = "${contests.count { it.status != "resulted" }} LIVE CONTESTS",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrimsonPrimary
                )
            }
        }

        // 2-Column Esports Games Grid
        val rows = GameMode.entries.chunked(2)
        items(rows) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { mode ->
                    val modeCount = contests.count { it.gameMode == mode.id && it.status != "resulted" }
                    EsportsGameModeCard(
                        mode = mode,
                        liveCount = modeCount,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_mode_${mode.name.lowercase()}"),
                        onClick = { onSelectGameMode(mode) }
                    )
                }
            }
        }
    }

    // Filtered My Matches Sheet
    if (selectedMatchFilter != null) {
        val statusFilter = selectedMatchFilter!!
        val filtered = joinedContests.filter { it.status == statusFilter }
        ModalBottomSheet(
            onDismissRequest = { selectedMatchFilter = null },
            containerColor = CharcoalSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "MY ${statusFilter.uppercase()} MATCHES",
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Text(
                        text = "No $statusFilter matches joined yet. Pick a game mode on Home to enter a tournament!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    filtered.forEach { joined ->
                        val liveContest = contests.firstOrNull { it.id == joined.contestId }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                            border = BorderStroke(1.dp, CrimsonBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${joined.matchTitle} (${joined.matchNumber})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CrispWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = joined.gameMode,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldAccent
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "IGN: ${joined.inGameName} • UID: ${joined.inGameUid} • Fee: ₹${joined.entryFee}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMuted
                                )
                                if (liveContest != null && liveContest.roomReleased && liveContest.roomId.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    RoomCredentialsPanel(
                                        roomId = liveContest.roomId,
                                        roomPassword = liveContest.roomPassword,
                                        testTagPrefix = "my_matches_room_${liveContest.id}"
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Room ID & Password unlock 15 mins before start",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun HomeTopMiddleNotificationCard(
    latestNotification: UserNotification?,
    unreadCount: Int,
    contests: List<Contest>,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUnread = unreadCount > 0
    val roomCreds = remember(latestNotification, contests) {
        latestNotification?.let { extractRoomCredentials(it, contests) }
    }

    Card(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onOpenNotifications)
            .testTag("home_top_notification"),
        colors = CardDefaults.cardColors(
            containerColor = if (hasUnread) CharcoalElevated else CharcoalSurface
        ),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasUnread) CrimsonBright else GoldAccent.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (hasUnread) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                    contentDescription = "Notifications",
                    tint = if (hasUnread) CrimsonBright else GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = latestNotification?.title ?: "NOTIFICATIONS",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = CrispWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (hasUnread) CrimsonPrimary else CharcoalElevated)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (hasUnread) "$unreadCount NEW" else "VIEW",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (hasUnread) CrispWhite else GoldAccent
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open notifications",
                    tint = GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = latestNotification?.message
                    ?: "Room ID & Password alerts, deposits & match updates appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (roomCreds != null) {
                Spacer(modifier = Modifier.height(8.dp))
                RoomCredentialsPanel(
                    roomId = roomCreds.first,
                    roomPassword = roomCreds.second,
                    title = "SHARED ROOM ID & PASSWORD",
                    testTagPrefix = "home_top_notif_room"
                )
            }
        }
    }
}

@Composable
private fun MatchStatusCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = SlateMuted
            )
        }
    }
}

@Composable
private fun EsportsGameModeCard(
    mode: GameMode,
    liveCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CharcoalBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                GameModeBannerArt(mode = mode, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(PitchBlack.copy(alpha = 0.85f))
                        .border(1.dp, CrimsonPrimary.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = mode.badgeTag,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = GoldAccent
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (liveCount > 0) CrimsonPrimary else CharcoalElevated)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "$liveCount Live",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CrispWhite
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = mode.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
