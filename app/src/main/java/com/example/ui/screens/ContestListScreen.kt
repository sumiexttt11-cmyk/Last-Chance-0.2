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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Contest
import com.example.data.model.GameMode
import com.example.data.model.JoinedContest
import com.example.data.model.UserProfile
import com.example.ui.auth.GamingTextField
import com.example.ui.components.EncodedOrNetworkImage
import com.example.ui.components.GameModeBannerArt
import com.example.ui.components.RoomCredentialsPanel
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
import com.example.ui.theme.GoldDark
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateMuted

@Composable
fun ContestListScreen(
    mode: GameMode,
    profile: UserProfile?,
    contests: List<Contest>,
    joinedContests: List<JoinedContest>,
    isActionLoading: Boolean,
    onBack: () -> Unit,
    onOpenRecharge: () -> Unit,
    onJoinContest: (contest: Contest, ign: String, uid: String, onDone: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf("upcoming") }
    var contestToJoin by remember { mutableStateOf<Contest?>(null) }
    val joinedIds = remember(joinedContests) { joinedContests.map { it.contestId }.toSet() }

    val filtered = remember(contests, mode, selectedTab) {
        contests.filter { it.gameMode == mode.id && it.status == selectedTab }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("contest_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CrispWhite)
                }
                Text(
                    text = "${mode.title} Contests",
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(GoldDark.copy(alpha = 0.45f))
                    .border(1.dp, GoldAccent, RoundedCornerShape(50))
                    .clickable { onOpenRecharge() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Wallet, null, tint = GoldAccent, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("₹${profile?.totalBalance ?: 0}", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
            }
        }

        // Sub-tabs: Ongoing, Upcoming, Resulted
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ongoing" to "Ongoing", "upcoming" to "Upcoming", "resulted" to "Resulted").forEach { (key, label) ->
                val active = selectedTab == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) CrimsonPrimary else CharcoalElevated)
                        .border(1.dp, if (active) CrimsonBright else CharcoalBorder, RoundedCornerShape(8.dp))
                        .clickable { selectedTab = key }
                        .padding(vertical = 9.dp)
                        .testTag("contest_tab_$key"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) CrispWhite else SlateMuted
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Shield, null, tint = CrimsonPrimary, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No ${selectedTab.replaceFirstChar { it.uppercase() }} Contests",
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "New ${mode.title} rooms appear here instantly when published by the tournament admin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(filtered, key = { it.id }) { contest ->
                    val isJoined = joinedIds.contains(contest.id)
                    ContestCard(
                        contest = contest,
                        mode = mode,
                        isJoined = isJoined,
                        onJoinClick = { contestToJoin = contest }
                    )
                }
            }
        }
    }

    // Join Contest Modal verifying wallet balance + IGN/UID prompt
    if (contestToJoin != null) {
        val target = contestToJoin!!
        val userBal = profile?.totalBalance ?: 0L
        val hasEnoughBalance = userBal >= target.entryFee
        var ign by remember(target.id) { mutableStateOf(profile?.inGameName.orEmpty().ifBlank { profile?.username.orEmpty() }) }
        var gameUid by remember(target.id) { mutableStateOf(profile?.inGameUid.orEmpty()) }
        var validationError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!isActionLoading) contestToJoin = null },
            containerColor = CharcoalSurface,
            title = {
                Text("Join ${target.matchNumber}", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
            },
            text = {
                Column {
                    Text(target.title, style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CharcoalElevated)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("ENTRY FEE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text("₹${target.entryFee}", style = MaterialTheme.typography.titleMedium, color = CrimsonBright)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("YOUR BALANCE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text(
                                "₹$userBal",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (hasEnoughBalance) EmeraldGreen else ErrorRed
                            )
                        }
                    }

                    if (!hasEnoughBalance) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Insufficient balance! You need ₹${target.entryFee - userBal} more to enter this tournament.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorRed
                        )
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        GamingTextField(
                            value = ign,
                            onValueChange = { ign = it },
                            label = "In-Game Name (IGN)",
                            modifier = Modifier.fillMaxWidth().testTag("join_ign_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GamingTextField(
                            value = gameUid,
                            onValueChange = { gameUid = it },
                            label = "In-Game UID",
                            modifier = Modifier.fillMaxWidth().testTag("join_uid_input")
                        )
                        if (validationError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(validationError!!, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                if (!hasEnoughBalance) {
                    Button(
                        onClick = {
                            contestToJoin = null
                            onOpenRecharge()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
                    ) {
                        Text("Recharge Wallet", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = {
                            if (ign.isBlank() || gameUid.isBlank()) {
                                validationError = "Enter both In-Game Name and UID"
                            } else {
                                validationError = null
                                onJoinContest(target, ign, gameUid) {
                                    contestToJoin = null
                                }
                            }
                        },
                        enabled = !isActionLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack),
                        modifier = Modifier.testTag("confirm_join_button")
                    ) {
                        if (isActionLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = PitchBlack, strokeWidth = 2.dp)
                        } else {
                            Text("Pay ₹${target.entryFee} & Join", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { contestToJoin = null }, enabled = !isActionLoading) {
                    Text("Cancel", color = SlateMuted)
                }
            }
        )
    }
}

@Composable
private fun ContestCard(
    contest: Contest,
    mode: GameMode,
    isJoined: Boolean,
    onJoinClick: () -> Unit
) {
    var rulesExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("contest_card_${contest.id}"),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isJoined) EmeraldGreen.copy(alpha = 0.7f) else CrimsonBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Tournament Banner with Rules Overlay Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
            ) {
                val bannerHeight = if (rulesExpanded) 210.dp else 136.dp
                if (contest.bannerImageUrl.isNotBlank()) {
                    EncodedOrNetworkImage(
                        source = contest.bannerImageUrl,
                        contentDescription = contest.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(bannerHeight)
                    )
                } else {
                    GameModeBannerArt(
                        mode = mode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(bannerHeight)
                    )
                }

                // Rules Overlay Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(PitchBlack.copy(alpha = 0.84f))
                        .border(1.dp, CrimsonPrimary.copy(alpha = 0.45f), RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                        .clickable { rulesExpanded = !rulesExpanded }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOURNAMENT RULES & PENALTIES",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldAccent
                        )
                        Icon(
                            imageVector = if (rulesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle rules",
                            tint = GoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Lvl ${contest.minLevel}+ • Room ID/Pass ${contest.roomReleaseMinutes}m prior • Rec ${if (contest.recordingRequired) "Required" else "Optional"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrispWhite
                    )
                    if (rulesExpanded) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• Banned Guns: ${contest.bannedGuns.ifBlank { "None" }}\n" +
                                "• Banned Characters: ${contest.bannedCharacters.ifBlank { "None" }}\n" +
                                "• Anti-Teaming: ${contest.antiTeamingRule.ifBlank { "Strictly prohibited; instant prize forfeit." }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Match Title, Match ID & Date/Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contest.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = "Match ${contest.matchNumber} • ${contest.dateTimeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                }
                if (isJoined) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(EmeraldGreen.copy(alpha = 0.16f))
                            .border(1.dp, EmeraldGreen, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("JOINED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldGreen)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3-Column Reward Row: PRIZE POOL, PER KILL, ENTRY FEE
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CharcoalElevated)
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol("PRIZE POOL", "₹${contest.prizePool}", GoldAccent, Modifier.weight(1f))
                MetricCol("PER KILL", "₹${contest.perKill}", CrispWhite, Modifier.weight(1f))
                MetricCol("ENTRY FEE", if (contest.entryFee == 0L) "FREE" else "₹${contest.entryFee}", CrimsonBright, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3-Column Info Row: TYPE, ENTRY PER PLAYER, MAP
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol("TYPE", contest.matchType, SlateMuted, Modifier.weight(1f))
                MetricCol("ENTRY", contest.entryPerPlayer, SlateMuted, Modifier.weight(1f))
                MetricCol("MAP", contest.mapName, SlateMuted, Modifier.weight(1f))
            }

            // Room ID & Password Unlocked Panel (when joined and released by Admin)
            if (isJoined) {
                Spacer(modifier = Modifier.height(10.dp))
                if (contest.roomReleased && contest.roomId.isNotBlank()) {
                    RoomCredentialsPanel(
                        roomId = contest.roomId,
                        roomPassword = contest.roomPassword,
                        testTagPrefix = "contest_room_${contest.id}"
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CharcoalElevated)
                            .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Slot Confirmed! Room ID & Password unlock ${contest.roomReleaseMinutes} mins before match start.",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent
                        )
                    }
                }
            }

            if (contest.status == "resulted" && !contest.winnerName.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Winner: ${contest.winnerName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldAccent
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = CharcoalBorder)
            Spacer(modifier = Modifier.height(10.dp))

            // Progress Bar + Spots Remaining + Join Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (contest.spotsLeft == 0L) "Lobby Full" else "Only ${contest.spotsLeft} Spot Left",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (contest.spotsLeft <= 5L) CrimsonBright else GoldAccent
                        )
                        Text(
                            text = "${contest.joinedSpots}/${contest.maxSpots}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { contest.fillFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = CrimsonPrimary,
                        trackColor = CharcoalElevated
                    )
                }

                val canJoin = !isJoined && contest.status != "resulted" && contest.spotsLeft > 0L
                Button(
                    onClick = onJoinClick,
                    enabled = canJoin,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isJoined) CharcoalElevated else EmeraldGreen,
                        contentColor = if (isJoined) EmeraldGreen else PitchBlack,
                        disabledContainerColor = CharcoalElevated,
                        disabledContentColor = SlateMuted
                    ),
                    modifier = Modifier.height(42.dp).testTag("join_contest_${contest.id}")
                ) {
                    Text(
                        text = when {
                            isJoined -> "Joined"
                            contest.status == "resulted" -> "Ended"
                            contest.spotsLeft == 0L -> "Full"
                            else -> "Join"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCol(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = SlateMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
