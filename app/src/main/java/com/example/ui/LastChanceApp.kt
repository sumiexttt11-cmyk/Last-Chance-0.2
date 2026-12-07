package com.example.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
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
import com.example.notifications.NotificationHelper
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.ProfileOnboardingScreen
import com.example.ui.auth.SignUpDraft
import com.example.ui.auth.signOutUser
import com.example.ui.components.LastChanceShieldEmblem
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.ContestListScreen
import com.example.ui.screens.EarnScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MenuProfileScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.RechargeScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateMuted
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val HOME = "home"
    const val EARN = "earn"
    const val LEADERBOARD = "leaderboard"
    const val MENU = "menu"
    const val CONTESTS = "contests/{modeId}"
    const val WALLET = "wallet"
    const val RECHARGE = "recharge"
    const val NOTIFICATIONS = "notifications"
    const val ADMIN = "admin"

    fun contests(mode: GameMode) = "contests/${Uri.encode(mode.id)}"
}

@Composable
fun LastChanceApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingDraft by remember { mutableStateOf<SignUpDraft?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { draft ->
                pendingDraft = draft
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedLastChanceShell(
                currentUserId = uid,
                userEmail = user.email.orEmpty(),
                initialDraft = pendingDraft,
                onClearDraft = { pendingDraft = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedLastChanceShell(
    currentUserId: String,
    userEmail: String,
    initialDraft: SignUpDraft?,
    onClearDraft: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LastChanceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                LastChanceViewModel(LastChanceRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val contestsState by viewModel.contestsState.collectAsStateWithLifecycle()
    val joinedState by viewModel.joinedContestsState.collectAsStateWithLifecycle()
    val txState by viewModel.walletTransactionsState.collectAsStateWithLifecycle()
    val depositsState by viewModel.userDepositsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val paymentConfigState by viewModel.paymentConfigState.collectAsStateWithLifecycle()
    val adminDepositsState by viewModel.adminDepositsState.collectAsStateWithLifecycle()
    val adminWithdrawalsState by viewModel.adminWithdrawalsState.collectAsStateWithLifecycle()
    val actionLoading by viewModel.actionLoading.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    // Auto-save pre-filled SignUpDraft or default admin profile directly without blocking on onboarding
    var draftTriggered by remember(initialDraft) { mutableStateOf(false) }
    var adminProfileTriggered by remember(currentUserId) { mutableStateOf(false) }
    var autoSaveError by remember(initialDraft) { mutableStateOf<String?>(null) }
    val hasValidSignUpDraft = initialDraft != null &&
        initialDraft.username.trim().length >= 2 &&
        initialDraft.mobileNumber.filter { it.isDigit() }.length == 10
    val needsAdminAutoProfile = viewModel.isAdmin &&
        !hasValidSignUpDraft &&
        profileState is UiState.Success &&
        ((profileState as UiState.Success<UserProfile?>).data?.profileCompleted != true)

    LaunchedEffect(profileState, initialDraft, draftTriggered, adminProfileTriggered) {
        val state = profileState
        if (state is UiState.Success && hasValidSignUpDraft && !draftTriggered && initialDraft != null) {
            draftTriggered = true
            autoSaveError = null
            viewModel.saveUserProfile(
                firstName = initialDraft.firstName.ifBlank { initialDraft.username },
                lastName = initialDraft.lastName,
                username = initialDraft.username,
                mobileNumber = initialDraft.mobileNumber,
                email = initialDraft.email.ifBlank { userEmail },
                inGameName = initialDraft.username,
                inGameUid = "000000",
                referredBy = initialDraft.referralCode.takeIf { it.isNotBlank() },
                onSuccess = {
                    onClearDraft()
                },
                onError = { err ->
                    autoSaveError = err
                }
            )
        } else if (
            state is UiState.Success &&
            viewModel.isAdmin &&
            !hasValidSignUpDraft &&
            (state.data == null || !state.data.profileCompleted) &&
            !adminProfileTriggered
        ) {
            adminProfileTriggered = true
            autoSaveError = null
            viewModel.saveUserProfile(
                firstName = "Admin",
                lastName = "",
                username = "LastChanceAdmin",
                mobileNumber = "0000000000",
                email = userEmail,
                inGameName = "Admin",
                inGameUid = "000000",
                referredBy = null,
                onError = { err ->
                    autoSaveError = err
                }
            )
        }
    }

    // Trigger local push alert whenever new unread Room Release or Deposit notification arrives
    var seenNotifIds by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(notificationsState) {
        val list = (notificationsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val unreadImportant = list.filter {
            !it.readStatus && (it.category == "room_release" || it.category == "deposit") && !seenNotifIds.contains(it.id)
        }
        if (unreadImportant.isNotEmpty()) {
            unreadImportant.forEach { notif ->
                NotificationHelper.showAlert(
                    context = context,
                    id = notif.id.hashCode(),
                    title = notif.title,
                    message = notif.message
                )
            }
            seenNotifIds = seenNotifIds + unreadImportant.map { it.id }
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(PitchBlack),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LastChanceShieldEmblem(size = 112.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    CircularProgressIndicator(color = CrimsonPrimary)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().background(PitchBlack).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(pState.message, color = CrimsonPrimary, style = MaterialTheme.typography.bodyLarge)
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if ((hasValidSignUpDraft || needsAdminAutoProfile) && autoSaveError == null) {
                Box(
                    modifier = Modifier.fillMaxSize().background(PitchBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LastChanceShieldEmblem(size = 112.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        CircularProgressIndicator(color = CrimsonPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (viewModel.isAdmin) "Opening Admin Panel..." else "Confirming registration & opening Home...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhite
                        )
                    }
                }
            } else if (profile == null || !profile.profileCompleted) {
                ProfileOnboardingScreen(
                    initialDraft = initialDraft,
                    defaultEmail = userEmail,
                    isSaving = actionLoading,
                    feedbackError = autoSaveError ?: feedback,
                    onSaveProfile = { first, last, user, mob, email, ign, gameUid, ref ->
                        autoSaveError = null
                        viewModel.saveUserProfile(first, last, user, mob, email, ign, gameUid, ref, onClearDraft)
                    },
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    }
                )
            } else {
                MainTournamentNavHost(
                    profile = profile,
                    contests = (contestsState as? UiState.Success)?.data.orEmpty(),
                    joinedContests = (joinedState as? UiState.Success)?.data.orEmpty(),
                    transactions = (txState as? UiState.Success)?.data.orEmpty(),
                    deposits = (depositsState as? UiState.Success)?.data.orEmpty(),
                    notifications = (notificationsState as? UiState.Success)?.data.orEmpty(),
                    leaderboard = (leaderboardState as? UiState.Success)?.data.orEmpty(),
                    paymentConfig = (paymentConfigState as? UiState.Success)?.data ?: AppPaymentConfig(),
                    adminDeposits = (adminDepositsState as? UiState.Success)?.data.orEmpty(),
                    adminWithdrawals = (adminWithdrawalsState as? UiState.Success)?.data.orEmpty(),
                    isAdmin = viewModel.isAdmin,
                    isActionLoading = actionLoading,
                    feedbackMessage = feedback,
                    onClearFeedback = viewModel::clearFeedback,
                    viewModel = viewModel,
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    }
                )
            }
        }
    }
}

@Composable
private fun MainTournamentNavHost(
    profile: UserProfile,
    contests: List<Contest>,
    joinedContests: List<JoinedContest>,
    transactions: List<WalletTransaction>,
    deposits: List<DepositRequest>,
    notifications: List<UserNotification>,
    leaderboard: List<LeaderboardEntry>,
    paymentConfig: AppPaymentConfig,
    adminDeposits: List<DepositRequest>,
    adminWithdrawals: List<WithdrawalRequest>,
    isAdmin: Boolean,
    isActionLoading: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    viewModel: LastChanceViewModel,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var didAutoOpenAdmin by rememberSaveable(profile.userId) { mutableStateOf(false) }

    LaunchedEffect(isAdmin) {
        if (isAdmin && !didAutoOpenAdmin) {
            didAutoOpenAdmin = true
            navController.navigate(Routes.ADMIN) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onClearFeedback()
        }
    }

    val bottomRoutes = setOf(Routes.EARN, Routes.LEADERBOARD, Routes.HOME, Routes.MENU)
    val showBottomBar = currentRoute in bottomRoutes

    Scaffold(
        containerColor = PitchBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = CharcoalSurface,
                    contentColor = CrispWhite
                ) {
                    val navItems = listOf(
                        Triple(Routes.EARN, "Earn", Icons.Filled.CardGiftcard to Icons.Outlined.CardGiftcard),
                        Triple(Routes.LEADERBOARD, "Leaderboard", Icons.Filled.EmojiEvents to Icons.Outlined.EmojiEvents),
                        Triple(Routes.HOME, "Home", Icons.Filled.Home to Icons.Outlined.Home),
                        Triple(Routes.MENU, "Menu", Icons.Filled.Menu to Icons.Outlined.Menu)
                    )
                    navItems.forEach { (route, label, icons) ->
                        val selected = currentRoute == route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != route) {
                                    navController.navigate(route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) icons.first else icons.second,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CrispWhite,
                                selectedTextColor = CrimsonPrimary,
                                indicatorColor = CrimsonPrimary,
                                unselectedIconColor = SlateMuted,
                                unselectedTextColor = SlateMuted
                            ),
                            modifier = Modifier.testTag("bottom_tab_${label.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PitchBlack)
                .statusBarsPadding()
                .let { if (!showBottomBar) it.navigationBarsPadding() else it }
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        profile = profile,
                        contests = contests,
                        joinedContests = joinedContests,
                        notifications = notifications,
                        unreadNotificationCount = notifications.count { !it.readStatus },
                        isAdmin = isAdmin,
                        onOpenWallet = { navController.navigate(Routes.WALLET) },
                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onMarkNotificationRead = { id -> viewModel.markNotificationRead(id) },
                        onOpenProfileMenu = { navController.navigate(Routes.MENU) },
                        onSelectGameMode = { mode -> navController.navigate(Routes.contests(mode)) },
                        onOpenAdminConsole = { navController.navigate(Routes.ADMIN) },
                        onPublishStarterData = { viewModel.publishStarterTournaments() }
                    )
                }

                composable(Routes.EARN) {
                    EarnScreen(
                        profile = profile,
                        onBrowseContests = { navController.navigate(Routes.HOME) }
                    )
                }

                composable(Routes.LEADERBOARD) {
                    LeaderboardScreen(
                        entries = leaderboard,
                        currentUserId = profile.userId
                    )
                }

                composable(Routes.MENU) {
                    MenuProfileScreen(
                        profile = profile,
                        paymentConfig = paymentConfig,
                        isAdmin = isAdmin,
                        isActionLoading = isActionLoading,
                        onOpenWallet = { navController.navigate(Routes.WALLET) },
                        onOpenLeaderboard = { navController.navigate(Routes.LEADERBOARD) },
                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onOpenAdminConsole = { navController.navigate(Routes.ADMIN) },
                        onUpdateProfile = { f, l, u, m, e, ign, uid, done ->
                            viewModel.saveUserProfile(f, l, u, m, e, ign, uid, profile.referredBy, done)
                        },
                        onSignOut = onSignOut
                    )
                }

                composable(
                    route = Routes.CONTESTS,
                    arguments = listOf(navArgument("modeId") { type = NavType.StringType })
                ) { entry ->
                    val rawMode = Uri.decode(entry.arguments?.getString("modeId").orEmpty())
                    val mode = GameMode.fromString(rawMode)
                    ContestListScreen(
                        mode = mode,
                        profile = profile,
                        contests = contests,
                        joinedContests = joinedContests,
                        isActionLoading = isActionLoading,
                        onBack = { navController.popBackStack() },
                        onOpenRecharge = { navController.navigate(Routes.RECHARGE) },
                        onJoinContest = { contest, ign, gameUid, done ->
                            viewModel.joinContest(contest, ign, gameUid, done)
                        }
                    )
                }

                composable(Routes.WALLET) {
                    WalletScreen(
                        profile = profile,
                        transactions = transactions,
                        isActionLoading = isActionLoading,
                        onBack = { navController.popBackStack() },
                        onBuyMore = { navController.navigate(Routes.RECHARGE) },
                        onWithdrawSubmit = { amt, upi, done ->
                            viewModel.requestWithdrawal(amt, upi, done)
                        }
                    )
                }

                composable(Routes.RECHARGE) {
                    RechargeScreen(
                        profile = profile,
                        paymentConfig = paymentConfig,
                        deposits = deposits,
                        isActionLoading = isActionLoading,
                        onBack = { navController.popBackStack() },
                        onSubmitDeposit = { amt, utr, done ->
                            viewModel.submitDeposit(
                                amount = amt,
                                utrNumber = utr,
                                upiId = paymentConfig.upiId,
                                username = profile.username,
                                minDeposit = paymentConfig.minDeposit,
                                maxDeposit = paymentConfig.maxDeposit,
                                onSuccess = { done() }
                            )
                        }
                    )
                }

                composable(Routes.NOTIFICATIONS) {
                    NotificationsScreen(
                        notifications = notifications,
                        contests = contests,
                        onBack = { navController.popBackStack() },
                        onMarkRead = { id -> viewModel.markNotificationRead(id) }
                    )
                }

                composable(Routes.ADMIN) {
                    AdminConsoleScreen(
                        isAdmin = isAdmin,
                        adminUid = profile.userId,
                        contests = contests,
                        deposits = adminDeposits,
                        withdrawals = adminWithdrawals,
                        paymentConfig = paymentConfig,
                        onBack = { navController.popBackStack() },
                        onPublishStarter = { viewModel.publishStarterTournaments() },
                        onReleaseRoom = { contest, rId, rPass, done ->
                            viewModel.releaseRoomCredentials(contest, rId, rPass, done)
                        },
                        onReviewDeposit = { dep, approve ->
                            viewModel.reviewDeposit(dep, approve)
                        },
                        onReviewWithdrawal = { wd, approve ->
                            viewModel.reviewWithdrawal(wd, approve)
                        },
                        onUpdatePaymentConfig = { upi, payee, qr, minD, maxD, wa, tg ->
                            viewModel.updatePaymentConfig(upi, payee, qr, minD, maxD, wa, tg)
                        },
                        onCreateContest = { title, mode, fee, prize, kill, map, max, entryType, imageUrl, done ->
                            viewModel.createContest(title, mode, fee, prize, kill, map, max, entryType, imageUrl, done)
                        },
                        onUpdateContest = { c, t, st, dt, pr, kl, fe, mp, mx, bg, bc, ml, wn, img, done ->
                            viewModel.updateContest(c, t, st, dt, pr, kl, fe, mp, mx, bg, bc, ml, wn, img, done)
                        },
                        onDeleteContest = { c, done ->
                            viewModel.deleteContest(c, done)
                        }
                    )
                }
            }
        }
    }
}
