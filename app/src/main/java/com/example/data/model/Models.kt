package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeTag: String
) {
    BR_FULL_MAP("BR FULL MAP", "BR FULL MAP", "48-Player Classic Battle", "SOLO / SQUAD"),
    CS_1V1_2V2("CS 1V1 / 2V2", "CS 1V1 / 2V2", "Tactical Clash Rounds", "CUSTOM ROOM"),
    BR_SURVIVAL("BR SURVIVAL", "BR SURVIVAL", "High-Stakes Survival Zone", "RANKED RULES"),
    LW_1V1_2V2("LW 1V1 / 2V2", "LW 1V1 / 2V2", "Lone Wolf Cage Duel", "FAST PAYOUT"),
    BR_SURVIVAL_2("BR SURVIVAL 2", "BR SURVIVAL 2", "Pro Lobby Elimination", "PER KILL ₹"),
    CS_ONETAP("CS ONETAP", "CS ONETAP", "Desert Eagle & M1887", "HEADSHOT ONLY");

    companion object {
        fun fromString(raw: String): GameMode =
            entries.firstOrNull { it.id == raw || it.title == raw } ?: BR_FULL_MAP
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val mobileNumber: String = "",
    val email: String = "",
    val inGameName: String = "",
    val inGameUid: String = "",
    val referralCode: String = "",
    val referredBy: String? = null,
    val profileCompleted: Boolean = false,
    val depositBalance: Long = 0L,
    val winBalance: Long = 0L,
    val matchesPlayed: Long = 0L,
    val totalKills: Long = 0L,
    val totalEarning: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalBalance: Long get() = depositBalance + winBalance
    val fullName: String get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { username }
}

@Keep
@IgnoreExtraProperties
data class Contest(
    @DocumentId val id: String = "",
    val title: String = "",
    val matchNumber: String = "",
    val gameMode: String = GameMode.BR_FULL_MAP.id,
    val status: String = "upcoming",
    val dateTimeLabel: String = "",
    val scheduledAtMillis: Long = 0L,
    val prizePool: Long = 0L,
    val perKill: Long = 0L,
    val entryFee: Long = 0L,
    val matchType: String = "Battle Royale",
    val entryPerPlayer: String = "Solo",
    val mapName: String = "Bermuda",
    val maxSpots: Long = 48L,
    val joinedSpots: Long = 0L,
    val bannedGuns: String = "",
    val bannedCharacters: String = "",
    val minLevel: Long = 30L,
    val roomReleaseMinutes: Long = 15L,
    val recordingRequired: Boolean = true,
    val antiTeamingRule: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val roomReleased: Boolean = false,
    val bannerImageUrl: String = "",
    val winnerName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val spotsLeft: Long get() = (maxSpots - joinedSpots).coerceAtLeast(0L)
    val fillFraction: Float get() = if (maxSpots > 0L) (joinedSpots.toFloat() / maxSpots.toFloat()).coerceIn(0f, 1f) else 0f
}

@Keep
@IgnoreExtraProperties
data class JoinedContest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contestId: String = "",
    val matchTitle: String = "",
    val matchNumber: String = "",
    val gameMode: String = "",
    val inGameName: String = "",
    val inGameUid: String = "",
    val entryFee: Long = 0L,
    val status: String = "upcoming",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "debit",
    val amount: Long = 0L,
    val balanceAfter: Long = 0L,
    val description: String = "",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DepositRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val depositRequestId: String = "",
    val amount: Long = 0L,
    val utrNumber: String = "",
    val upiId: String = "",
    val status: String = "pending",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val amount: Long = 0L,
    val upiId: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "system",
    val referenceId: String = "",
    val readStatus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val matchesPlayed: Long = 0L,
    val totalKills: Long = 0L,
    val totalEarning: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppPaymentConfig(
    @DocumentId val id: String = "",
    val upiId: String = "lastchance.esports@upi",
    val payeeName: String = "Last Chance Esports",
    val qrImageUrl: String = "",
    val minDeposit: Long = 11L,
    val maxDeposit: Long = 1000L,
    val supportWhatsApp: String = "https://wa.me/919999999999",
    val supportTelegram: String = "https://t.me/lastchance_esports",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
