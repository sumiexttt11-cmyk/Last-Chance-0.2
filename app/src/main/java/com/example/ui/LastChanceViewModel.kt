package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppPaymentConfig
import com.example.data.model.Contest
import com.example.data.model.DepositRequest
import com.example.data.model.GameMode
import com.example.data.model.JoinedContest
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UiState
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.example.data.remote.LastChanceRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LastChanceViewModel(
    private val repository: LastChanceRepository,
    val currentUserId: String
) : ViewModel() {

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: "Unable to sync with tournament server"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow()

    val contestsState: StateFlow<UiState<List<Contest>>> =
        repository.observeContests().toUiStateFlow()

    val joinedContestsState: StateFlow<UiState<List<JoinedContest>>> =
        repository.observeJoinedContests(currentUserId).toUiStateFlow()

    val walletTransactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeWalletTransactions(currentUserId).toUiStateFlow()

    val userDepositsState: StateFlow<UiState<List<DepositRequest>>> =
        repository.observeUserDeposits(currentUserId).toUiStateFlow()

    val userWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeUserWithdrawals(currentUserId).toUiStateFlow()

    val notificationsState: StateFlow<UiState<List<UserNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow()

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard().toUiStateFlow()

    val paymentConfigState: StateFlow<UiState<AppPaymentConfig>> =
        repository.observePaymentConfig().toUiStateFlow(UiState.Success(AppPaymentConfig()))

    val adminDepositsState: StateFlow<UiState<List<DepositRequest>>> =
        if (isAdmin) {
            repository.observeAllDepositsForAdmin().toUiStateFlow()
        } else {
            flowOf<UiState<List<DepositRequest>>>(UiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))
        }

    val adminWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        if (isAdmin) {
            repository.observeAllWithdrawalsForAdmin().toUiStateFlow()
        } else {
            flowOf<UiState<List<WithdrawalRequest>>>(UiState.Success(emptyList()))
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))
        }

    private val _actionLoading = MutableStateFlow(false)
    val actionLoading: StateFlow<Boolean> = _actionLoading.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun saveUserProfile(
        firstName: String,
        lastName: String,
        username: String,
        mobileNumber: String,
        email: String,
        inGameName: String,
        inGameUid: String,
        referredBy: String?,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.saveUserProfile(
                firstName = firstName,
                lastName = lastName,
                username = username,
                mobileNumber = mobileNumber,
                email = email,
                inGameName = inGameName,
                inGameUid = inGameUid,
                referredBy = referredBy
            )
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Welcome to Last Chance!"
                onSuccess()
            }.onFailure {
                val msg = it.localizedMessage ?: "Failed to save profile"
                _feedbackMessage.value = msg
                onError(msg)
            }
        }
    }

    fun joinContest(
        contest: Contest,
        inGameName: String,
        inGameUid: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.joinContest(contest, inGameName, inGameUid)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Joined ${contest.matchNumber}! Room details unlock before match start."
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Unable to join contest"
            }
        }
    }

    fun submitDeposit(
        amount: Long,
        utrNumber: String,
        upiId: String,
        username: String,
        minDeposit: Long,
        maxDeposit: Long,
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.submitDepositRequest(amount, utrNumber, upiId, username, minDeposit, maxDeposit)
            _actionLoading.value = false
            res.onSuccess { reqId ->
                _feedbackMessage.value = "Deposit $reqId submitted for verification!"
                onSuccess(reqId)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to submit UTR"
            }
        }
    }

    fun requestWithdrawal(amount: Long, upiId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.requestWithdrawal(amount, upiId)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Withdrawal request submitted!"
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Withdrawal failed"
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    // Admin actions
    fun publishStarterTournaments() {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.adminPublishStarterTournaments()
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Starter tournaments & UPI config published!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Publish failed"
            }
        }
    }

    fun releaseRoomCredentials(contest: Contest, roomId: String, roomPassword: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.adminReleaseRoomCredentials(contest, roomId, roomPassword)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Room ID & Password released to participants!"
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Release failed"
            }
        }
    }

    fun reviewDeposit(deposit: DepositRequest, approve: Boolean) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.adminReviewDeposit(deposit, approve)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = if (approve) "Approved ${deposit.depositRequestId}" else "Rejected ${deposit.depositRequestId}"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Review failed"
            }
        }
    }

    fun reviewWithdrawal(withdrawal: WithdrawalRequest, approve: Boolean) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.adminReviewWithdrawal(withdrawal, approve)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = if (approve) "Withdrawal approved (₹${withdrawal.amount})" else "Withdrawal rejected & refunded"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Withdrawal review failed"
            }
        }
    }

    fun updatePaymentConfig(
        upiId: String,
        payeeName: String,
        qrImageUrl: String,
        minDeposit: Long,
        maxDeposit: Long,
        supportWhatsApp: String,
        supportTelegram: String
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.adminUpdatePaymentConfig(
                upiId, payeeName, qrImageUrl, minDeposit, maxDeposit, supportWhatsApp, supportTelegram
            )
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "App UPI, QR & Support settings updated!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Config update failed"
            }
        }
    }

    fun updateContest(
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
        bannerImageUrl: String = contest.bannerImageUrl,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.adminUpdateContest(
                contest, title, status, dateTimeLabel, prizePool, perKill, entryFee,
                mapName, maxSpots, bannedGuns, bannedCharacters, minLevel, winnerName, bannerImageUrl
            )
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Contest ${contest.matchNumber} updated!"
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to update contest"
            }
        }
    }

    fun deleteContest(contest: Contest, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.adminDeleteContest(contest.id)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Contest ${contest.matchNumber} deleted"
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to delete contest"
            }
        }
    }

    fun createContest(
        title: String,
        gameMode: GameMode,
        entryFee: Long,
        prizePool: Long,
        perKill: Long,
        mapName: String,
        maxSpots: Long,
        entryPerPlayer: String,
        bannerImageUrl: String = "",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.adminCreateContest(
                title, gameMode, entryFee, prizePool, perKill, mapName, maxSpots, entryPerPlayer, bannerImageUrl
            )
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Contest published!"
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to create contest"
            }
        }
    }
}
