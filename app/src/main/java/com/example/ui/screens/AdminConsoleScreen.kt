package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.model.AppPaymentConfig
import com.example.data.model.Contest
import com.example.data.model.DepositRequest
import com.example.data.model.GameMode
import com.example.data.model.WithdrawalRequest
import com.example.security.AdminPasscodeManager
import com.example.security.PasswordStrengthResult
import com.example.security.VerifyAttemptResult
import com.example.ui.auth.GamingTextField
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.EncodedOrNetworkImage
import com.example.ui.components.RoomCredentialsPanel
import com.example.ui.components.copyRoomTextToClipboard
import com.example.ui.components.encodePickedImageToDataUrl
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AdminConsoleScreen(
    isAdmin: Boolean,
    adminUid: String,
    contests: List<Contest>,
    deposits: List<DepositRequest>,
    withdrawals: List<WithdrawalRequest>,
    paymentConfig: AppPaymentConfig,
    onBack: () -> Unit,
    onPublishStarter: () -> Unit,
    onReleaseRoom: (Contest, String, String, () -> Unit) -> Unit,
    onReviewDeposit: (DepositRequest, Boolean) -> Unit,
    onReviewWithdrawal: (WithdrawalRequest, Boolean) -> Unit,
    onUpdatePaymentConfig: (String, String, String, Long, Long, String, String) -> Unit,
    onCreateContest: (String, GameMode, Long, Long, Long, String, Long, String, String, () -> Unit) -> Unit,
    onUpdateContest: (
        contest: Contest,
        title: String,
        status: String,
        dateTimeLabel: String,
        prizePool: Long,
        perKill: Long,
        entryFee: Long,
        mapName: String,
        maxSpots: Long,
        bannedGuns: String,
        bannedCharacters: String,
        minLevel: Long,
        winnerName: String,
        bannerImageUrl: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteContest: (Contest, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val passcodeManager = remember(context) { AdminPasscodeManager(context) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var hasPasscode by remember(adminUid) { mutableStateOf(passcodeManager.hasPasscodeSet(adminUid)) }
    var isUnlocked by remember(adminUid) { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var roomDialogContest by remember { mutableStateOf<Contest?>(null) }
    var editContestTarget by remember { mutableStateOf<Contest?>(null) }
    var showCreateContest by remember { mutableStateOf(false) }

    if (!isAdmin) {
        Column(modifier = Modifier.fillMaxSize().background(PitchBlack)) {
            Row(
                modifier = Modifier.fillMaxWidth().background(CharcoalSurface).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CrispWhite)
                }
                Text("Admin Console", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
            }
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, CrimsonBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Lock, null, tint = CrimsonPrimary, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Access Restricted", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Only verified Last Chance admin accounts can access this panel.", color = SlateMuted)
                    }
                }
            }
        }
        return
    }

    if (!isUnlocked) {
        AdminPasswordGate(
            adminUid = adminUid,
            hasPasscode = hasPasscode,
            passcodeManager = passcodeManager,
            onBack = onBack,
            onUnlocked = {
                hasPasscode = true
                isUnlocked = true
            },
            onResetViaGoogle = { onDone, onError ->
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        passcodeManager.clearPasscode(adminUid)
                        hasPasscode = false
                        onDone()
                    },
                    onAuthError = onError,
                    scope = scope,
                    onAuthCancelled = { detail ->
                        onError(detail ?: "Google verification cancelled.")
                    }
                )
            }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(PitchBlack)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(CharcoalSurface).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CrispWhite)
                }
                Text("Admin Console", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showChangePasswordDialog = true },
                    modifier = Modifier.testTag("admin_change_password_button")
                ) {
                    Icon(Icons.Default.VpnKey, "Change Admin Password", tint = GoldAccent)
                }
                IconButton(
                    onClick = { isUnlocked = false },
                    modifier = Modifier.testTag("admin_lock_button")
                ) {
                    Icon(Icons.Default.Lock, "Lock Admin Console", tint = CrimsonPrimary)
                }
                TextButton(onClick = onPublishStarter) {
                    Text("Seed", color = EmeraldGreen)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Deposits", "Payouts", "Contests", "Config").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) CrimsonPrimary else CharcoalElevated)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = CrispWhite)
                }
            }
        }

        when (selectedTab) {
            0 -> AdminDepositsTab(deposits = deposits, onReviewDeposit = onReviewDeposit)
            1 -> AdminWithdrawalsTab(withdrawals = withdrawals, onReviewWithdrawal = onReviewWithdrawal)
            2 -> AdminContestsTab(
                contests = contests,
                onCreateClick = { showCreateContest = true },
                onEditClick = { editContestTarget = it },
                onRoomClick = { roomDialogContest = it }
            )
            3 -> AdminConfigTab(
                paymentConfig = paymentConfig,
                onSaveConfig = onUpdatePaymentConfig
            )
        }
    }

    if (roomDialogContest != null) {
        val c = roomDialogContest!!
        var rId by remember { mutableStateOf(c.roomId) }
        var rPass by remember { mutableStateOf(c.roomPassword) }
        AlertDialog(
            onDismissRequest = { roomDialogContest = null },
            containerColor = CharcoalSurface,
            title = { Text("Release Room ${c.matchNumber}", color = CrispWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GamingTextField(rId, { rId = it }, "Room ID", Modifier.fillMaxWidth())
                    GamingTextField(rPass, { rPass = it }, "Room Password", Modifier.fillMaxWidth())
                    if (rId.isNotBlank() || rPass.isNotBlank()) {
                        RoomCredentialsPanel(
                            roomId = rId.ifBlank { "-" },
                            roomPassword = rPass,
                            title = "QUICK COPY CREDENTIALS",
                            testTagPrefix = "admin_dialog_room_${c.id}"
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onReleaseRoom(c, rId, rPass) { roomDialogContest = null } },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
                ) { Text("Release Now") }
            },
            dismissButton = {
                TextButton(onClick = { roomDialogContest = null }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }

    if (showCreateContest) {
        CreateContestDialog(
            onDismiss = { showCreateContest = false },
            onPublish = { title, mode, fee, prize, perKill, map, spots, entryType, imageUrl ->
                onCreateContest(title, mode, fee, prize, perKill, map, spots, entryType, imageUrl) {
                    showCreateContest = false
                }
            }
        )
    }

    if (editContestTarget != null) {
        val target = editContestTarget!!
        EditContestDialog(
            contest = target,
            onDismiss = { editContestTarget = null },
            onSave = { title, status, dateTime, prize, kill, fee, map, maxSpots, guns, chars, minLvl, winner, imageUrl ->
                onUpdateContest(
                    target, title, status, dateTime, prize, kill, fee,
                    map, maxSpots, guns, chars, minLvl, winner, imageUrl
                ) { editContestTarget = null }
            },
            onDelete = {
                onDeleteContest(target) { editContestTarget = null }
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangeAdminPasswordDialog(
            adminUid = adminUid,
            passcodeManager = passcodeManager,
            onDismiss = { showChangePasswordDialog = false },
            onUpdated = {
                Toast.makeText(context, "Admin password updated!", Toast.LENGTH_SHORT).show()
                showChangePasswordDialog = false
            }
        )
    }
}

@Composable
private fun AdminDepositsTab(
    deposits: List<DepositRequest>,
    onReviewDeposit: (DepositRequest, Boolean) -> Unit
) {
    val pending = deposits.filter { it.status == "pending" }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (pending.isEmpty()) {
            item { Text("No pending UPI deposits.", color = SlateMuted) }
        } else {
            items(pending, key = { it.id }) { dep ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${dep.depositRequestId} • ₹${dep.amount}", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("Player: ${dep.username} • UTR: ${dep.utrNumber}", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onReviewDeposit(dep, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Approve")
                            }
                            Button(
                                onClick = { onReviewDeposit(dep, false) },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminWithdrawalsTab(
    withdrawals: List<WithdrawalRequest>,
    onReviewWithdrawal: (WithdrawalRequest, Boolean) -> Unit
) {
    val pending = withdrawals.filter { it.status == "pending" }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (pending.isEmpty()) {
            item { Text("No pending withdrawal requests.", color = SlateMuted) }
        } else {
            items(pending, key = { it.id }) { wd ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, CrimsonBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("₹${wd.amount} Payout • ${wd.username}", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("UPI: ${wd.upiId}", style = MaterialTheme.typography.bodyMedium, color = GoldAccent)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onReviewWithdrawal(wd, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mark Paid")
                            }
                            Button(
                                onClick = { onReviewWithdrawal(wd, false) },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reject & Refund")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminContestsTab(
    contests: List<Contest>,
    onCreateClick: () -> Unit,
    onEditClick: (Contest) -> Unit,
    onRoomClick: (Contest) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(
                onClick = onCreateClick,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
            ) {
                Text("+ Create New Contest", style = MaterialTheme.typography.labelLarge)
            }
        }
        items(contests, key = { it.id }) { c ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CharcoalBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (c.bannerImageUrl.isNotBlank()) {
                            EncodedOrNetworkImage(
                                source = c.bannerImageUrl,
                                contentDescription = c.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, CharcoalBorder, RoundedCornerShape(8.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.matchNumber} • ${c.title}", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text(
                                "${c.gameMode} • ${c.status.uppercase()} • ${c.joinedSpots}/${c.maxSpots} spots • Fee ₹${c.entryFee}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                    }
                    if (c.roomReleased && c.roomId.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        RoomCredentialsPanel(
                            roomId = c.roomId,
                            roomPassword = c.roomPassword,
                            title = "SHARED ROOM CREDENTIALS",
                            testTagPrefix = "admin_room_${c.id}"
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onEditClick(c) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = CharcoalElevated, contentColor = CrispWhite),
                            border = BorderStroke(1.dp, CharcoalBorder)
                        ) {
                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit")
                        }
                        Button(
                            onClick = { onRoomClick(c) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = PitchBlack)
                        ) {
                            Icon(Icons.Default.Key, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Room")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminConfigTab(
    paymentConfig: AppPaymentConfig,
    onSaveConfig: (String, String, String, Long, Long, String, String) -> Unit
) {
    var upi by remember(paymentConfig.upiId) { mutableStateOf(paymentConfig.upiId) }
    var payee by remember(paymentConfig.payeeName) { mutableStateOf(paymentConfig.payeeName) }
    var qrUrl by remember(paymentConfig.qrImageUrl) { mutableStateOf(paymentConfig.qrImageUrl) }
    var minDep by remember(paymentConfig.minDeposit) { mutableStateOf(paymentConfig.minDeposit.toString()) }
    var maxDep by remember(paymentConfig.maxDeposit) { mutableStateOf(paymentConfig.maxDeposit.toString()) }
    var whatsapp by remember(paymentConfig.supportWhatsApp) { mutableStateOf(paymentConfig.supportWhatsApp) }
    var telegram by remember(paymentConfig.supportTelegram) { mutableStateOf(paymentConfig.supportTelegram) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("UPI, QR & Support Settings", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
        GamingTextField(upi, { upi = it }, "UPI ID", Modifier.fillMaxWidth())
        GamingTextField(payee, { payee = it }, "Payee Name", Modifier.fillMaxWidth())

        AdminImagePickerSection(
            title = "UPI QR Image Upload",
            helperEmpty = "Upload your UPI QR code from gallery or paste a QR image URL below.",
            imageSource = qrUrl,
            onImageChanged = { qrUrl = it },
            isQrMode = true,
            uploadButtonTag = "admin_upload_qr_button",
            urlLabel = "Or paste QR Image URL"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GamingTextField(minDep, { minDep = it.filter(Char::isDigit) }, "Min Deposit ₹", Modifier.weight(1f), KeyboardType.Number)
            GamingTextField(maxDep, { maxDep = it.filter(Char::isDigit) }, "Max Deposit ₹", Modifier.weight(1f), KeyboardType.Number)
        }
        GamingTextField(whatsapp, { whatsapp = it }, "WhatsApp Support URL", Modifier.fillMaxWidth())
        GamingTextField(telegram, { telegram = it }, "Telegram Channel URL", Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = {
                onSaveConfig(
                    upi,
                    payee,
                    qrUrl,
                    minDep.toLongOrNull() ?: 11L,
                    maxDep.toLongOrNull() ?: 1000L,
                    whatsapp,
                    telegram
                )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_config_button"),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
        ) {
            Text("Save App Settings", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun AdminImagePickerSection(
    title: String,
    helperEmpty: String,
    imageSource: String,
    onImageChanged: (String) -> Unit,
    isQrMode: Boolean,
    uploadButtonTag: String,
    urlLabel: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isEncoding by remember { mutableStateOf(false) }
    var encodeError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncoding = true
            encodeError = null
            scope.launch {
                val res = encodePickedImageToDataUrl(
                    context = context,
                    uri = uri,
                    maxDimensionPx = if (isQrMode) 512 else 720,
                    maxChars = 180_000
                )
                isEncoding = false
                res.onSuccess { dataUrl ->
                    onImageChanged(dataUrl)
                    Toast.makeText(context, "Image ready. Tap Save/Publish to apply.", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    encodeError = err.localizedMessage ?: "Failed to load image"
                }
            }
        }
    }

    val isDataUri = imageSource.startsWith("data:image", ignoreCase = true)

    Card(
        colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
        border = BorderStroke(1.dp, CharcoalBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isQrMode) Icons.Default.QrCode2 else Icons.Default.Image,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(title, style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                }
                if (imageSource.isNotBlank()) {
                    TextButton(
                        onClick = {
                            encodeError = null
                            onImageChanged("")
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.Delete, null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Remove", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (imageSource.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isQrMode) {
                                Modifier
                                    .height(176.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CrispWhite)
                                    .border(1.5.dp, GoldAccent, RoundedCornerShape(10.dp))
                                    .padding(8.dp)
                            } else {
                                Modifier
                                    .height(124.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PitchBlack)
                                    .border(1.dp, CrimsonBorder, RoundedCornerShape(10.dp))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    EncodedOrNetworkImage(
                        source = imageSource,
                        contentDescription = title,
                        contentScale = if (isQrMode) ContentScale.Fit else ContentScale.Crop,
                        modifier = if (isQrMode) Modifier.size(156.dp) else Modifier.fillMaxSize()
                    )
                }
            } else {
                Text(helperEmpty, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
            }

            if (encodeError != null) {
                Text(encodeError!!, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
            }

            Button(
                enabled = !isEncoding,
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag(uploadButtonTag),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = CrispWhite)
            ) {
                if (isEncoding) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = CrispWhite, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Processing Image...")
                } else {
                    Icon(
                        imageVector = if (imageSource.isBlank()) Icons.Default.Upload else Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isQrMode) {
                            if (imageSource.isBlank()) "Upload QR Image" else "Change QR Image"
                        } else {
                            if (imageSource.isBlank()) "Upload Image from Gallery" else "Change Image"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (isDataUri) {
                Text(
                    text = "Device image uploaded and ready to save.",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldGreen
                )
            } else {
                GamingTextField(
                    value = imageSource,
                    onValueChange = {
                        encodeError = null
                        onImageChanged(it)
                    },
                    label = urlLabel,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CreateContestDialog(
    onDismiss: () -> Unit,
    onPublish: (String, GameMode, Long, Long, Long, String, Long, String, String) -> Unit
) {
    var selectedMode by remember { mutableStateOf(GameMode.BR_FULL_MAP) }
    var title by remember { mutableStateOf("Evening Pro Lobby") }
    var fee by remember { mutableStateOf("30") }
    var prize by remember { mutableStateOf("1000") }
    var perKill by remember { mutableStateOf("20") }
    var map by remember { mutableStateOf("Bermuda") }
    var spots by remember { mutableStateOf("48") }
    var entryType by remember { mutableStateOf("Solo") }
    var bannerImageUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text("Create New Contest", color = CrispWhite) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Game Mode", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonPrimary,
                                selectedLabelColor = CrispWhite
                            )
                        )
                    }
                }
                AdminImagePickerSection(
                    title = "Contest Image / Banner (Optional)",
                    helperEmpty = "Upload a match banner from gallery or paste an image URL.",
                    imageSource = bannerImageUrl,
                    onImageChanged = { bannerImageUrl = it },
                    isQrMode = false,
                    uploadButtonTag = "create_contest_upload_image_button",
                    urlLabel = "Or paste Banner Image URL"
                )
                GamingTextField(title, { title = it }, "Match Title", Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GamingTextField(prize, { prize = it.filter(Char::isDigit) }, "Prize ₹", Modifier.weight(1f), KeyboardType.Number)
                    GamingTextField(perKill, { perKill = it.filter(Char::isDigit) }, "Kill ₹", Modifier.weight(1f), KeyboardType.Number)
                    GamingTextField(fee, { fee = it.filter(Char::isDigit) }, "Fee ₹", Modifier.weight(1f), KeyboardType.Number)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GamingTextField(map, { map = it }, "Map", Modifier.weight(1f))
                    GamingTextField(spots, { spots = it.filter(Char::isDigit) }, "Max Spots", Modifier.weight(1f), KeyboardType.Number)
                }
                GamingTextField(entryType, { entryType = it }, "Entry Type (Solo/Duo/Squad/1v1/2v2)", Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPublish(
                        title,
                        selectedMode,
                        fee.toLongOrNull() ?: 30L,
                        prize.toLongOrNull() ?: 1000L,
                        perKill.toLongOrNull() ?: 20L,
                        map,
                        spots.toLongOrNull() ?: 48L,
                        entryType,
                        bannerImageUrl
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
            ) { Text("Publish") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SlateMuted) }
        }
    )
}

@Composable
private fun EditContestDialog(
    contest: Contest,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, Long, Long, String, Long, String, String, Long, String, String) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(contest.title) }
    var status by remember { mutableStateOf(contest.status) }
    var dateTime by remember { mutableStateOf(contest.dateTimeLabel) }
    var prize by remember { mutableStateOf(contest.prizePool.toString()) }
    var perKill by remember { mutableStateOf(contest.perKill.toString()) }
    var fee by remember { mutableStateOf(contest.entryFee.toString()) }
    var map by remember { mutableStateOf(contest.mapName) }
    var maxSpots by remember { mutableStateOf(contest.maxSpots.toString()) }
    var bannedGuns by remember { mutableStateOf(contest.bannedGuns) }
    var bannedChars by remember { mutableStateOf(contest.bannedCharacters) }
    var minLevel by remember { mutableStateOf(contest.minLevel.toString()) }
    var winner by remember { mutableStateOf(contest.winnerName.orEmpty()) }
    var bannerImageUrl by remember { mutableStateOf(contest.bannerImageUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edit ${contest.matchNumber}", color = CrispWhite)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Delete contest", tint = ErrorRed)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Status", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("upcoming", "ongoing", "resulted").forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.replaceFirstChar(Char::titlecase)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonPrimary,
                                selectedLabelColor = CrispWhite
                            )
                        )
                    }
                }
                AdminImagePickerSection(
                    title = "Contest Image / Banner (Optional)",
                    helperEmpty = "Upload a match banner from gallery or paste an image URL.",
                    imageSource = bannerImageUrl,
                    onImageChanged = { bannerImageUrl = it },
                    isQrMode = false,
                    uploadButtonTag = "edit_contest_upload_image_button",
                    urlLabel = "Or paste Banner Image URL"
                )
                GamingTextField(title, { title = it }, "Match Title", Modifier.fillMaxWidth())
                GamingTextField(dateTime, { dateTime = it }, "Date & Time Label", Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GamingTextField(prize, { prize = it.filter(Char::isDigit) }, "Prize ₹", Modifier.weight(1f), KeyboardType.Number)
                    GamingTextField(perKill, { perKill = it.filter(Char::isDigit) }, "Kill ₹", Modifier.weight(1f), KeyboardType.Number)
                    GamingTextField(fee, { fee = it.filter(Char::isDigit) }, "Fee ₹", Modifier.weight(1f), KeyboardType.Number)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GamingTextField(map, { map = it }, "Map", Modifier.weight(1f))
                    GamingTextField(maxSpots, { maxSpots = it.filter(Char::isDigit) }, "Max Spots", Modifier.weight(1f), KeyboardType.Number)
                }
                GamingTextField(bannedGuns, { bannedGuns = it }, "Banned Guns", Modifier.fillMaxWidth())
                GamingTextField(bannedChars, { bannedChars = it }, "Banned Characters", Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GamingTextField(minLevel, { minLevel = it.filter(Char::isDigit) }, "Min Level", Modifier.weight(1f), KeyboardType.Number)
                    GamingTextField(winner, { winner = it }, "Winner Name", Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        status,
                        dateTime,
                        prize.toLongOrNull() ?: contest.prizePool,
                        perKill.toLongOrNull() ?: contest.perKill,
                        fee.toLongOrNull() ?: contest.entryFee,
                        map,
                        maxSpots.toLongOrNull() ?: contest.maxSpots,
                        bannedGuns,
                        bannedChars,
                        minLevel.toLongOrNull() ?: contest.minLevel,
                        winner,
                        bannerImageUrl
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
            ) { Text("Save Changes") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SlateMuted) }
        }
    )
}

@Composable
private fun ChangeAdminPasswordDialog(
    adminUid: String,
    passcodeManager: AdminPasscodeManager,
    onDismiss: () -> Unit,
    onUpdated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var showFields by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val strength = remember(newPass) { AdminPasscodeManager.evaluateStrength(newPass) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = CharcoalSurface,
        title = { Text("Update Admin Password", color = CrispWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GamingTextField(
                    value = currentPass,
                    onValueChange = { currentPass = it },
                    label = "Current Password",
                    visualTransformation = if (showFields) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showFields = !showFields }) {
                            Icon(if (showFields) Icons.Default.VisibilityOff else Icons.Default.Visibility, null, tint = SlateMuted)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                GamingTextField(
                    value = newPass,
                    onValueChange = { newPass = it },
                    label = "New Strong Password",
                    visualTransformation = if (showFields) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                PasswordStrengthMeter(strength = strength)
                GamingTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it },
                    label = "Confirm New Password",
                    visualTransformation = if (showFields) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && strength.isStrong && newPass == confirmPass && currentPass.isNotEmpty(),
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        val check = withContext(Dispatchers.Default) {
                            passcodeManager.verifyPasscode(adminUid, currentPass)
                        }
                        when (check) {
                            is VerifyAttemptResult.Success -> {
                                val saved = withContext(Dispatchers.Default) {
                                    passcodeManager.saveStrongPasscode(adminUid, newPass)
                                }
                                busy = false
                                if (saved.isSuccess) {
                                    onUpdated()
                                } else {
                                    error = saved.exceptionOrNull()?.message ?: "Unable to save password"
                                }
                            }
                            is VerifyAttemptResult.Invalid -> {
                                busy = false
                                error = "Current password is incorrect (${check.remainingAttempts} tries left)."
                            }
                            is VerifyAttemptResult.LockedOut -> {
                                busy = false
                                error = "Locked for ${check.remainingSeconds}s after failed attempts."
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
            ) {
                Text(if (busy) "Saving..." else "Update")
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text("Cancel", color = SlateMuted)
            }
        }
    )
}

@Composable
private fun AdminPasswordGate(
    adminUid: String,
    hasPasscode: Boolean,
    passcodeManager: AdminPasscodeManager,
    onBack: () -> Unit,
    onUnlocked: () -> Unit,
    onResetViaGoogle: (onDone: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    var password by remember(hasPasscode) { mutableStateOf("") }
    var confirmPassword by remember(hasPasscode) { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember(adminUid) { mutableLongStateOf(passcodeManager.getLockoutRemainingSeconds(adminUid)) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0L) {
            delay(1000L)
            lockoutSeconds = passcodeManager.getLockoutRemainingSeconds(adminUid)
        }
    }

    val strength = remember(password) { AdminPasscodeManager.evaluateStrength(password) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CrispWhite)
            }
            Text("Admin Security", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, CrimsonBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(CrimsonPrimary.copy(alpha = 0.16f))
                                .border(1.5.dp, GoldAccent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (hasPasscode) Icons.Default.Lock else Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (hasPasscode) "ADMIN PANEL LOCKED" else "SET STRONG ADMIN PASSWORD",
                            style = MaterialTheme.typography.titleLarge,
                            color = CrispWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (hasPasscode) {
                                "Enter your strong admin password to manage contests, payouts, rooms, and app settings."
                            } else {
                                "Protect your Admin Console with a strong password before managing tournaments or payouts."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        GamingTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                errorMessage = null
                            },
                            label = if (hasPasscode) "Admin Password" else "Strong Password *",
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            leadingIcon = { Icon(Icons.Default.VpnKey, null, tint = GoldAccent) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password",
                                        tint = SlateMuted
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                        )

                        if (!hasPasscode) {
                            Spacer(modifier = Modifier.height(10.dp))
                            PasswordStrengthMeter(strength = strength)
                            Spacer(modifier = Modifier.height(10.dp))
                            GamingTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    errorMessage = null
                                },
                                label = "Confirm Strong Password *",
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                leadingIcon = { Icon(Icons.Default.Lock, null, tint = SlateMuted) },
                                modifier = Modifier.fillMaxWidth().testTag("admin_confirm_password_input")
                            )
                        }

                        if (lockoutSeconds > 0L) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Too many incorrect attempts. Try again in ${lockoutSeconds}s.",
                                color = ErrorRed,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = errorMessage!!,
                                color = ErrorRed,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            enabled = !isProcessing && lockoutSeconds <= 0L && (
                                if (hasPasscode) password.isNotEmpty()
                                else strength.isStrong && password == confirmPassword
                                ),
                            onClick = {
                                isProcessing = true
                                errorMessage = null
                                scope.launch {
                                    if (!hasPasscode) {
                                        val res = withContext(Dispatchers.Default) {
                                            passcodeManager.saveStrongPasscode(adminUid, password)
                                        }
                                        isProcessing = false
                                        if (res.isSuccess) {
                                            password = ""
                                            confirmPassword = ""
                                            onUnlocked()
                                        } else {
                                            errorMessage = res.exceptionOrNull()?.message ?: "Unable to set password"
                                        }
                                    } else {
                                        val result = withContext(Dispatchers.Default) {
                                            passcodeManager.verifyPasscode(adminUid, password)
                                        }
                                        isProcessing = false
                                        when (result) {
                                            is VerifyAttemptResult.Success -> {
                                                password = ""
                                                onUnlocked()
                                            }
                                            is VerifyAttemptResult.Invalid -> {
                                                errorMessage = "Incorrect admin password (${result.remainingAttempts} attempts remaining)."
                                            }
                                            is VerifyAttemptResult.LockedOut -> {
                                                lockoutSeconds = result.remainingSeconds
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag(if (hasPasscode) "admin_unlock_button" else "admin_set_password_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hasPasscode) CrimsonPrimary else EmeraldGreen,
                                contentColor = if (hasPasscode) CrispWhite else PitchBlack
                            )
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = if (hasPasscode) CrispWhite else PitchBlack,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (hasPasscode) "Unlock Admin Console" else "Save Strong Password & Unlock",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (hasPasscode) {
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                enabled = !isProcessing,
                                onClick = {
                                    isProcessing = true
                                    errorMessage = null
                                    onResetViaGoogle(
                                        {
                                            isProcessing = false
                                            password = ""
                                        },
                                        { msg ->
                                            isProcessing = false
                                            errorMessage = msg
                                        }
                                    )
                                }
                            ) {
                                Text("Forgot password? Re-verify Google account to reset", color = GoldAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordStrengthMeter(strength: PasswordStrengthResult) {
    val barColor = when (strength.satisfiedCount) {
        0, 1, 2 -> ErrorRed
        3 -> CrimsonBright
        4 -> GoldAccent
        else -> EmeraldGreen
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Password Strength", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text(strength.label, style = MaterialTheme.typography.labelMedium, color = barColor)
        }
        LinearProgressIndicator(
            progress = { strength.satisfiedCount / 5f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = CharcoalElevated
        )
        Spacer(modifier = Modifier.height(2.dp))
        StrengthRuleRow("At least 8 characters", strength.hasMinLength)
        StrengthRuleRow("Uppercase letter (A-Z)", strength.hasUppercase)
        StrengthRuleRow("Lowercase letter (a-z)", strength.hasLowercase)
        StrengthRuleRow("Number (0-9)", strength.hasDigit)
        StrengthRuleRow("Special character (@#$!%...)", strength.hasSpecialChar)
    }
}

@Composable
private fun StrengthRuleRow(label: String, met: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) EmeraldGreen else SlateMuted,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (met) CrispWhite else SlateMuted
        )
    }
}
