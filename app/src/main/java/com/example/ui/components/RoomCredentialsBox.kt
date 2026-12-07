package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Contest
import com.example.data.model.UserNotification
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateMuted

fun copyRoomTextToClipboard(
    context: Context,
    label: String,
    value: String
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "$label copied!", Toast.LENGTH_SHORT).show()
}

private val roomMsgRegex = Regex("""ID:\s*(.+?)\s*\|\s*Pass:\s*(.+?)(?:\s+[—\-]\s+.*)?$""", RegexOption.IGNORE_CASE)

fun extractRoomCredentials(
    notification: UserNotification,
    contests: List<Contest>
): Pair<String, String>? {
    if (notification.referenceId.isNotBlank()) {
        val matchedContest = contests.firstOrNull { it.id == notification.referenceId }
        if (matchedContest != null && matchedContest.roomReleased && matchedContest.roomId.isNotBlank()) {
            return matchedContest.roomId.trim() to matchedContest.roomPassword.trim()
        }
    }
    val match = roomMsgRegex.find(notification.message.trim())
    if (match != null) {
        val id = match.groupValues[1].trim()
        val pass = match.groupValues[2].trim()
        if (id.isNotBlank()) return id to pass
    }
    return null
}

@Composable
fun RoomCredentialsPanel(
    roomId: String,
    roomPassword: String,
    modifier: Modifier = Modifier,
    title: String = "ROOM CREDENTIALS UNLOCKED",
    testTagPrefix: String = "room_creds"
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(EmeraldGreen.copy(alpha = 0.12f))
            .border(1.dp, EmeraldGreen, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CredentialValueCard(
                label = "ROOM ID",
                value = roomId,
                onCopy = { copyRoomTextToClipboard(context, "Room ID", roomId) },
                copyContentDescription = "Copy Room ID",
                testTag = "${testTagPrefix}_copy_id",
                modifier = Modifier.weight(1f)
            )
            CredentialValueCard(
                label = "PASSWORD",
                value = roomPassword.ifBlank { "N/A" },
                onCopy = { copyRoomTextToClipboard(context, "Room Password", roomPassword) },
                copyContentDescription = "Copy Room Password",
                enabled = roomPassword.isNotBlank(),
                testTag = "${testTagPrefix}_copy_password",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                val formatted = if (roomPassword.isNotBlank()) {
                    "Room ID: $roomId\nPassword: $roomPassword"
                } else {
                    "Room ID: $roomId"
                }
                copyRoomTextToClipboard(context, "Room ID & Password", formatted)
            },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, GoldAccent),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = PitchBlack.copy(alpha = 0.55f),
                contentColor = GoldAccent
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("${testTagPrefix}_copy_both")
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy Room ID and Password",
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Copy ID & Password",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun CredentialValueCard(
    label: String,
    value: String,
    onCopy: () -> Unit,
    copyContentDescription: String,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CharcoalElevated)
            .border(1.dp, EmeraldGreen.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = CrispWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        androidx.compose.material3.IconButton(
            onClick = onCopy,
            enabled = enabled,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = copyContentDescription,
                tint = if (enabled) GoldAccent else SlateMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
