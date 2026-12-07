package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AppPaymentConfig
import com.example.data.model.Contest
import com.example.data.model.DepositRequest
import com.example.data.model.GameMode
import com.example.data.model.JoinedContest
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.random.Random

class LastChanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val ADMIN_EMAIL = "sumiexttt.11@gmail.com"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified &&
            user.email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true
    }

    private fun <T> Flow<T>.logAndRethrowFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrowFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    fun observeContests(): Flow<List<Contest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("contests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Contest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.scheduledAtMillis }
                }
                .logAndRethrowFirestoreErrors(OperationType.LIST, "contests", uid)
        )
    }

    fun observeJoinedContests(userId: String): Flow<List<JoinedContest>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/joined_contests"
        emitAll(
            db.collection("users").document(userId).collection("joined_contests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(JoinedContest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.joinedAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/wallet_transactions"
        emitAll(
            db.collection("users").document(userId).collection("wallet_transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeUserDeposits(userId: String): Flow<List<DepositRequest>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        emitAll(
            db.collection("deposits")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(OperationType.LIST, "deposits", userId)
        )
    }

    fun observeAllDepositsForAdmin(): Flow<List<DepositRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("deposits")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(OperationType.LIST, "deposits", uid)
        )
    }

    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(OperationType.LIST, "withdrawals", userId)
        )
    }

    fun observeAllWithdrawalsForAdmin(): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("withdrawals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(OperationType.LIST, "withdrawals", uid)
        )
    }

    fun observeNotifications(userId: String): Flow<List<UserNotification>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("leaderboard")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<LeaderboardEntry> { it.totalEarning }.thenByDescending { it.totalKills })
                }
                .logAndRethrowFirestoreErrors(OperationType.LIST, "leaderboard", uid)
        )
    }

    fun observePaymentConfig(): Flow<AppPaymentConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("app_config").document("payment")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppPaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppPaymentConfig()
                    } else {
                        AppPaymentConfig()
                    }
                }
                .logAndRethrowFirestoreErrors(OperationType.GET, "app_config/payment", uid)
        )
    }

    suspend fun saveUserProfile(
        firstName: String,
        lastName: String,
        username: String,
        mobileNumber: String,
        email: String,
        inGameName: String,
        inGameUid: String,
        referredBy: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docPath = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val cleanUsername = username.trim().take(30)
            require(cleanUsername.length >= 2) { "Username must be at least 2 characters" }
            val cleanMobile = mobileNumber.filter { it.isDigit() }.take(10)
            require(cleanMobile.length == 10) { "Enter a valid 10-digit Indian mobile number" }
            val cleanFirst = firstName.trim().take(50)
            val cleanLast = lastName.trim().take(50)
            val cleanEmail = email.trim().take(120)
            val cleanIgn = inGameName.trim().ifBlank { cleanUsername }.take(40)
            val cleanUid = inGameUid.trim().take(30)
            val cleanRef = referredBy?.trim()?.take(20)?.takeIf { it.isNotEmpty() }

            val userRef = db.collection("users").document(currentUid)
            val lbRef = db.collection("leaderboard").document(currentUid)
            val existingUser = userRef.get().await()
            val existingLb = lbRef.get().await()

            val batch = db.batch()
            if (!existingUser.exists()) {
                val ownCode = "LC${currentUid.take(4).uppercase()}${Random.nextInt(10, 99)}"
                val payload = mutableMapOf<String, Any?>(
                    "userId" to currentUid,
                    "firstName" to cleanFirst,
                    "lastName" to cleanLast,
                    "username" to cleanUsername,
                    "mobileNumber" to cleanMobile,
                    "email" to cleanEmail,
                    "inGameName" to cleanIgn,
                    "inGameUid" to cleanUid,
                    "referralCode" to ownCode,
                    "referredBy" to cleanRef,
                    "profileCompleted" to true,
                    "depositBalance" to 0L,
                    "winBalance" to 0L,
                    "matchesPlayed" to 0L,
                    "totalKills" to 0L,
                    "totalEarning" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(userRef, payload)
            } else {
                val updatePayload = mutableMapOf<String, Any?>(
                    "firstName" to cleanFirst,
                    "lastName" to cleanLast,
                    "username" to cleanUsername,
                    "mobileNumber" to cleanMobile,
                    "email" to cleanEmail,
                    "inGameName" to cleanIgn,
                    "inGameUid" to cleanUid,
                    "referredBy" to cleanRef,
                    "profileCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.update(userRef, updatePayload)
            }

            if (!existingLb.exists()) {
                batch.set(
                    lbRef,
                    mapOf(
                        "userId" to currentUid,
                        "username" to cleanUsername,
                        "matchesPlayed" to 0L,
                        "totalKills" to 0L,
                        "totalEarning" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    lbRef,
                    mapOf(
                        "username" to cleanUsername,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinContest(
        contest: Contest,
        inGameName: String,
        inGameUid: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docPath = "contests/${contest.id}"
        return try {
            val currentUid = requireUserId()
            require(contest.id.isNotBlank()) { "Invalid contest ID" }
            val cleanIgn = inGameName.trim().take(40)
            val cleanGameUid = inGameUid.trim().take(30)
            require(cleanIgn.isNotBlank()) { "In-game name is required" }
            require(cleanGameUid.isNotBlank()) { "In-game UID is required" }

            val userRef = db.collection("users").document(currentUid)
            val contestRef = db.collection("contests").document(contest.id)
            val joinedRef = userRef.collection("joined_contests").document(contest.id)
            val participantRef = contestRef.collection("participants").document(currentUid)
            val lbRef = db.collection("leaderboard").document(currentUid)
            val txId = "TX_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val txRef = userRef.collection("wallet_transactions").document(txId)
            val notifId = "N_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val notifRef = userRef.collection("notifications").document(notifId)

            db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val contestSnap = transaction.get(contestRef)
                val joinedSnap = transaction.get(joinedRef)
                val lbSnap = transaction.get(lbRef)

                if (!userSnap.exists()) throw IllegalStateException("Complete your profile before joining.")
                if (!contestSnap.exists()) throw IllegalStateException("Contest no longer exists.")
                if (joinedSnap.exists()) throw IllegalStateException("You have already joined this match.")

                val depositBal = userSnap.getLong("depositBalance") ?: 0L
                val winBal = userSnap.getLong("winBalance") ?: 0L
                val matchesPlayed = userSnap.getLong("matchesPlayed") ?: 0L
                val username = userSnap.getString("username") ?: cleanIgn

                val entryFee = contestSnap.getLong("entryFee") ?: 0L
                val maxSpots = contestSnap.getLong("maxSpots") ?: 48L
                val joinedSpots = contestSnap.getLong("joinedSpots") ?: 0L
                val status = contestSnap.getString("status") ?: "upcoming"
                val matchTitle = contestSnap.getString("title") ?: contest.title
                val matchNumber = contestSnap.getString("matchNumber") ?: contest.matchNumber
                val gameMode = contestSnap.getString("gameMode") ?: contest.gameMode

                if (status == "resulted") throw IllegalStateException("This match has already ended.")
                if (joinedSpots >= maxSpots) throw IllegalStateException("All spots are filled for this match.")
                val totalBal = depositBal + winBal
                if (totalBal < entryFee) throw IllegalStateException("Insufficient wallet balance (₹$totalBal). Please recharge ₹${entryFee - totalBal} more.")

                val deductFromDeposit = minOf(depositBal, entryFee)
                val remainingFee = entryFee - deductFromDeposit
                val newDepositBal = depositBal - deductFromDeposit
                val newWinBal = winBal - remainingFee
                val balanceAfter = newDepositBal + newWinBal

                transaction.update(
                    userRef,
                    mapOf(
                        "depositBalance" to newDepositBal,
                        "winBalance" to newWinBal,
                        "matchesPlayed" to matchesPlayed + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (lbSnap.exists()) {
                    val lbMatches = lbSnap.getLong("matchesPlayed") ?: 0L
                    transaction.update(
                        lbRef,
                        mapOf(
                            "matchesPlayed" to lbMatches + 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    joinedRef,
                    mapOf(
                        "userId" to currentUid,
                        "contestId" to contest.id,
                        "matchTitle" to matchTitle,
                        "matchNumber" to matchNumber,
                        "gameMode" to gameMode,
                        "inGameName" to cleanIgn,
                        "inGameUid" to cleanGameUid,
                        "entryFee" to entryFee,
                        "status" to if (status == "resulted") "completed" else status,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.update(
                    contestRef,
                    mapOf(
                        "joinedSpots" to joinedSpots + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    participantRef,
                    mapOf(
                        "userId" to currentUid,
                        "contestId" to contest.id,
                        "username" to username,
                        "inGameName" to cleanIgn,
                        "inGameUid" to cleanGameUid,
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to currentUid,
                        "type" to "debit",
                        "amount" to entryFee,
                        "balanceAfter" to balanceAfter,
                        "description" to "Joined $matchNumber • $gameMode",
                        "referenceId" to contest.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to currentUid,
                        "title" to "Slot Confirmed: $matchNumber",
                        "message" to "Joined $matchTitle ($cleanIgn). Room ID & Password unlock before match start.",
                        "category" to "match",
                        "referenceId" to contest.id,
                        "readStatus" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitDepositRequest(
        amount: Long,
        utrNumber: String,
        upiId: String,
        username: String,
        minDeposit: Long,
        maxDeposit: Long
    ): Result<String> {
        val uid = auth.currentUser?.uid
        val docPath = "deposits"
        return try {
            val currentUid = requireUserId()
            require(amount in minDeposit..maxDeposit) { "Amount must be between ₹$minDeposit and ₹$maxDeposit" }
            val cleanUtr = utrNumber.trim()
            require(cleanUtr.matches(Regex("^[0-9]{12}$"))) { "UTR must be a valid 12-digit transaction reference" }
            val cleanUpi = upiId.trim()
            require(cleanUpi.length >= 3) { "Invalid UPI ID" }

            val reqCode = "DEP-${Random.nextInt(100000, 999999)}"
            val docId = "dep_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val ref = db.collection("deposits").document(docId)

            ref.set(
                mapOf(
                    "userId" to currentUid,
                    "username" to username.ifBlank { "Player" }.take(40),
                    "depositRequestId" to reqCode,
                    "amount" to amount,
                    "utrNumber" to cleanUtr,
                    "upiId" to cleanUpi,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(reqCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(amount: Long, upiId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val docPath = "withdrawals"
        return try {
            val currentUid = requireUserId()
            require(amount >= 20L) { "Minimum withdrawal is ₹20" }
            val cleanUpi = upiId.trim()
            require(cleanUpi.contains("@") && cleanUpi.length >= 5) { "Enter a valid UPI ID (e.g. name@upi)" }

            val userRef = db.collection("users").document(currentUid)
            val wdId = "wd_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val wdRef = db.collection("withdrawals").document(wdId)
            val txId = "TX_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val txRef = userRef.collection("wallet_transactions").document(txId)

            db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val winBal = userSnap.getLong("winBalance") ?: 0L
                val depBal = userSnap.getLong("depositBalance") ?: 0L
                val username = userSnap.getString("username") ?: "Player"
                if (winBal < amount) throw IllegalStateException("Insufficient Win Balance (₹$winBal available)")

                val newWin = winBal - amount
                val totalAfter = depBal + newWin

                transaction.update(
                    userRef,
                    mapOf(
                        "winBalance" to newWin,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    wdRef,
                    mapOf(
                        "userId" to currentUid,
                        "username" to username,
                        "amount" to amount,
                        "upiId" to cleanUpi,
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to currentUid,
                        "type" to "debit",
                        "amount" to amount,
                        "balanceAfter" to totalAfter,
                        "description" to "Withdrawal to $cleanUpi",
                        "referenceId" to wdId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val currentUid = requireUserId()
            check(currentUid == userId) { "Unauthorized notification update" }
            db.collection("users").document(userId)
                .collection("notifications").document(notificationId)
                .update("readStatus", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Real-Time Console Operations (Restricted to verified Admin by Firestore Rules) ---

    suspend fun adminPublishStarterTournaments(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            val nowMillis = System.currentTimeMillis()
            val starters = listOf(
                Triple("contest_br_full_387675", GameMode.BR_FULL_MAP, "#387675") to Triple("Bermuda Pro Solo Showdown", "upcoming", 1500L),
                Triple("contest_br_full_387680", GameMode.BR_FULL_MAP, "#387680") to Triple("Purgatory Squad Championship", "ongoing", 2500L),
                Triple("contest_cs_1v1_387691", GameMode.CS_1V1_2V2, "#387691") to Triple("Clash Squad 2v2 Rush", "upcoming", 800L),
                Triple("contest_br_surv_387704", GameMode.BR_SURVIVAL, "#387704") to Triple("Kalahari Survival Blitz", "upcoming", 1200L),
                Triple("contest_lw_1v1_387712", GameMode.LW_1V1_2V2, "#387712") to Triple("Lone Wolf 1v1 Cage Fight", "ongoing", 400L),
                Triple("contest_br_surv2_387725", GameMode.BR_SURVIVAL_2, "#387725") to Triple("Nexterra Elite Survival 2", "upcoming", 1800L),
                Triple("contest_cs_onetap_387738", GameMode.CS_ONETAP, "#387738") to Triple("CS OneTap Headshot Arena", "resulted", 600L)
            )
            starters.forEachIndexed { idx, (meta, info) ->
                val (docId, mode, matchNum) = meta
                val (title, status, prize) = info
                val ref = db.collection("contests").document(docId)
                val mapName = when (mode) {
                    GameMode.BR_FULL_MAP -> if (idx == 0) "Bermuda" else "Purgatory"
                    GameMode.BR_SURVIVAL -> "Kalahari"
                    GameMode.BR_SURVIVAL_2 -> "Nexterra"
                    else -> "Iron Cage"
                }
                batch.set(
                    ref,
                    mapOf(
                        "title" to title,
                        "matchNumber" to matchNum,
                        "gameMode" to mode.id,
                        "status" to status,
                        "dateTimeLabel" to if (status == "ongoing") "Live Now" else if (status == "resulted") "Completed Today" else "Today, 0${7 + idx % 3}:30 PM",
                        "scheduledAtMillis" to (nowMillis + (idx + 1) * 1800_000L),
                        "prizePool" to prize,
                        "perKill" to if (mode.id.startsWith("BR")) 25L else 15L,
                        "entryFee" to if (prize >= 1500L) 40L else 25L,
                        "matchType" to if (mode.id.startsWith("BR")) "Battle Royale" else if (mode.id.startsWith("LW")) "Lone Wolf" else "Clash Squad",
                        "entryPerPlayer" to if (mode == GameMode.BR_FULL_MAP && idx == 1) "Squad" else if (mode == GameMode.CS_1V1_2V2) "2v2" else "Solo",
                        "mapName" to mapName,
                        "maxSpots" to if (mode.id.startsWith("BR")) 48L else 16L,
                        "joinedSpots" to if (status == "resulted") 16L else 7L + idx,
                        "bannedGuns" to "M79, Double Vector, Grenade",
                        "bannedCharacters" to "Orion, Sonia, Dimitri",
                        "minLevel" to 35L,
                        "roomReleaseMinutes" to 15L,
                        "recordingRequired" to true,
                        "antiTeamingRule" to "No teaming/hacking. Full screen recording mandatory for prize claims.",
                        "roomId" to if (status == "ongoing") "94827104" else "",
                        "roomPassword" to if (status == "ongoing") "LC2026" else "",
                        "roomReleased" to (status == "ongoing"),
                        "bannerImageUrl" to "",
                        "winnerName" to if (status == "resulted") "PhantomX_YT" else "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("app_config").document("payment"),
                mapOf(
                    "upiId" to "lastchance.esports@upi",
                    "payeeName" to "Last Chance Esports",
                    "qrImageUrl" to "",
                    "minDeposit" to 11L,
                    "maxDeposit" to 1000L,
                    "supportWhatsApp" to "https://wa.me/919999999999",
                    "supportTelegram" to "https://t.me/lastchance_esports",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "contests")
            Result.failure(e)
        }
    }

    suspend fun adminReleaseRoomCredentials(
        contest: Contest,
        roomId: String,
        roomPassword: String
    ): Result<Unit> {
        val path = "contests/${contest.id}"
        return try {
            requireUserId()
            require(roomId.isNotBlank() && roomPassword.isNotBlank()) { "Room ID and Password cannot be blank" }
            val contestRef = db.collection("contests").document(contest.id)
            val participants = contestRef.collection("participants").get().await()

            val batch = db.batch()
            batch.update(
                contestRef,
                mapOf(
                    "roomId" to roomId.trim(),
                    "roomPassword" to roomPassword.trim(),
                    "roomReleased" to true,
                    "status" to "ongoing",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            for (doc in participants.documents) {
                val pUid = doc.getString("userId") ?: continue
                val notifId = "N_ROOM_${contest.id.take(8)}_${System.currentTimeMillis()}"
                val notifRef = db.collection("users").document(pUid)
                    .collection("notifications").document(notifId)
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to pUid,
                        "title" to "Room ID & Pass Live: ${contest.matchNumber}",
                        "message" to "ID: ${roomId.trim()} | Pass: ${roomPassword.trim()} — Join lobby now!",
                        "category" to "room_release",
                        "referenceId" to contest.id,
                        "readStatus" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewDeposit(deposit: DepositRequest, approve: Boolean): Result<Unit> {
        val path = "deposits/${deposit.id}"
        return try {
            requireUserId()
            val depositRef = db.collection("deposits").document(deposit.id)
            val userRef = db.collection("users").document(deposit.userId)
            val txId = "TX_DEP_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val txRef = userRef.collection("wallet_transactions").document(txId)
            val notifId = "N_DEP_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val notifRef = userRef.collection("notifications").document(notifId)

            db.runTransaction { transaction ->
                val depSnap = transaction.get(depositRef)
                val userSnap = transaction.get(userRef)
                if (!depSnap.exists()) throw IllegalStateException("Deposit not found")
                if (depSnap.getString("status") != "pending") throw IllegalStateException("Deposit already reviewed")

                val currentDepBal = userSnap.getLong("depositBalance") ?: 0L
                val currentWinBal = userSnap.getLong("winBalance") ?: 0L
                val newStatus = if (approve) "approved" else "rejected"

                transaction.update(
                    depositRef,
                    mapOf(
                        "status" to newStatus,
                        "adminNote" to if (approve) "Verified by Admin" else "UTR could not be verified",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (approve) {
                    val updatedDepBal = currentDepBal + deposit.amount
                    val updatedTotal = updatedDepBal + currentWinBal
                    transaction.update(
                        userRef,
                        mapOf(
                            "depositBalance" to updatedDepBal,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to deposit.userId,
                            "type" to "credit",
                            "amount" to deposit.amount,
                            "balanceAfter" to updatedTotal,
                            "description" to "UPI Deposit Approved (${deposit.depositRequestId})",
                            "referenceId" to deposit.depositRequestId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to deposit.userId,
                        "title" to if (approve) "Deposit Approved: ₹${deposit.amount}" else "Deposit Rejected: ${deposit.depositRequestId}",
                        "message" to if (approve) "₹${deposit.amount} has been credited to your Last Chance Deposit Balance." else "Your UTR ${deposit.utrNumber} was rejected. Contact support if debited.",
                        "category" to "deposit",
                        "referenceId" to deposit.depositRequestId,
                        "readStatus" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewWithdrawal(withdrawal: WithdrawalRequest, approve: Boolean): Result<Unit> {
        val path = "withdrawals/${withdrawal.id}"
        return try {
            requireUserId()
            val wdRef = db.collection("withdrawals").document(withdrawal.id)
            val userRef = db.collection("users").document(withdrawal.userId)
            val txId = "TX_WD_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val txRef = userRef.collection("wallet_transactions").document(txId)
            val notifId = "N_WD_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val notifRef = userRef.collection("notifications").document(notifId)

            db.runTransaction { transaction ->
                val wdSnap = transaction.get(wdRef)
                val userSnap = transaction.get(userRef)
                if (!wdSnap.exists()) throw IllegalStateException("Withdrawal request not found")
                if (wdSnap.getString("status") != "pending") throw IllegalStateException("Withdrawal already reviewed")

                val currentDepBal = userSnap.getLong("depositBalance") ?: 0L
                val currentWinBal = userSnap.getLong("winBalance") ?: 0L
                val newStatus = if (approve) "approved" else "rejected"

                transaction.update(
                    wdRef,
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (!approve && userSnap.exists()) {
                    val refundedWin = currentWinBal + withdrawal.amount
                    transaction.update(
                        userRef,
                        mapOf(
                            "winBalance" to refundedWin,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to withdrawal.userId,
                            "type" to "credit",
                            "amount" to withdrawal.amount,
                            "balanceAfter" to (currentDepBal + refundedWin),
                            "description" to "Withdrawal Refund (${withdrawal.upiId})",
                            "referenceId" to withdrawal.id,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to withdrawal.userId,
                        "title" to if (approve) "Withdrawal Paid: ₹${withdrawal.amount}" else "Withdrawal Rejected: ₹${withdrawal.amount}",
                        "message" to if (approve) "₹${withdrawal.amount} has been sent to ${withdrawal.upiId}." else "Withdrawal to ${withdrawal.upiId} was rejected and refunded to your Win Balance.",
                        "category" to "deposit",
                        "referenceId" to withdrawal.id,
                        "readStatus" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePaymentConfig(
        upiId: String,
        payeeName: String,
        qrImageUrl: String,
        minDeposit: Long,
        maxDeposit: Long,
        supportWhatsApp: String = "https://wa.me/919999999999",
        supportTelegram: String = "https://t.me/lastchance_esports"
    ): Result<Unit> {
        return try {
            requireUserId()
            require(upiId.trim().length >= 3) { "UPI ID must be at least 3 characters" }
            require(payeeName.trim().length >= 2) { "Payee name must be at least 2 characters" }
            val safeMin = minDeposit.coerceIn(1L, 1000L)
            val safeMax = maxDeposit.coerceIn(safeMin, 50000L)
            db.collection("app_config").document("payment").set(
                mapOf(
                    "upiId" to upiId.trim().take(100),
                    "payeeName" to payeeName.trim().take(60),
                    "qrImageUrl" to qrImageUrl.trim().take(250_000),
                    "minDeposit" to safeMin,
                    "maxDeposit" to safeMax,
                    "supportWhatsApp" to supportWhatsApp.trim().take(200),
                    "supportTelegram" to supportTelegram.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/payment")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateContest(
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
        bannerImageUrl: String = contest.bannerImageUrl
    ): Result<Unit> {
        val path = "contests/${contest.id}"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters" }
            val cleanStatus = if (status in listOf("ongoing", "upcoming", "resulted")) status else contest.status
            val safeMaxSpots = maxSpots.coerceIn(maxOf(2L, contest.joinedSpots), 100L)
            db.collection("contests").document(contest.id).update(
                mapOf(
                    "title" to cleanTitle,
                    "status" to cleanStatus,
                    "dateTimeLabel" to dateTimeLabel.trim().ifBlank { "Upcoming Match" }.take(60),
                    "prizePool" to prizePool.coerceAtLeast(0L),
                    "perKill" to perKill.coerceAtLeast(0L),
                    "entryFee" to entryFee.coerceAtLeast(0L),
                    "mapName" to mapName.trim().ifBlank { "Bermuda" }.take(40),
                    "maxSpots" to safeMaxSpots,
                    "bannedGuns" to bannedGuns.trim().take(150),
                    "bannedCharacters" to bannedCharacters.trim().take(150),
                    "minLevel" to minLevel.coerceIn(1L, 100L),
                    "bannerImageUrl" to bannerImageUrl.trim().take(250_000),
                    "winnerName" to winnerName.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteContest(contestId: String): Result<Unit> {
        val path = "contests/$contestId"
        return try {
            requireUserId()
            require(contestId.isNotBlank()) { "Invalid contest ID" }
            db.collection("contests").document(contestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateContest(
        title: String,
        gameMode: GameMode,
        entryFee: Long,
        prizePool: Long,
        perKill: Long,
        mapName: String,
        maxSpots: Long,
        entryPerPlayer: String,
        bannerImageUrl: String = ""
    ): Result<Unit> {
        return try {
            requireUserId()
            val matchNum = "#${Random.nextInt(390000, 999999)}"
            val docId = "contest_${System.currentTimeMillis()}"
            db.collection("contests").document(docId).set(
                mapOf(
                    "title" to title.trim().take(120),
                    "matchNumber" to matchNum,
                    "gameMode" to gameMode.id,
                    "status" to "upcoming",
                    "dateTimeLabel" to "Upcoming Match",
                    "scheduledAtMillis" to (System.currentTimeMillis() + 3600_000L),
                    "prizePool" to prizePool,
                    "perKill" to perKill,
                    "entryFee" to entryFee,
                    "matchType" to if (gameMode.id.startsWith("BR")) "Battle Royale" else if (gameMode.id.startsWith("LW")) "Lone Wolf" else "Clash Squad",
                    "entryPerPlayer" to entryPerPlayer.ifBlank { "Solo" },
                    "mapName" to mapName.ifBlank { "Bermuda" },
                    "maxSpots" to maxSpots.coerceIn(2L, 100L),
                    "joinedSpots" to 0L,
                    "bannedGuns" to "M79, Double Vector, Grenade",
                    "bannedCharacters" to "Orion, Sonia, Dimitri",
                    "minLevel" to 35L,
                    "roomReleaseMinutes" to 15L,
                    "recordingRequired" to true,
                    "antiTeamingRule" to "Zero tolerance for teaming or hacks; screen recording mandatory.",
                    "roomId" to "",
                    "roomPassword" to "",
                    "roomReleased" to false,
                    "bannerImageUrl" to bannerImageUrl.trim().take(250_000),
                    "winnerName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "contests")
            Result.failure(e)
        }
    }
}
