package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.components.LastChanceShieldEmblem
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SlateMuted
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class SignUpDraft(
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val mobileNumber: String = "",
    val email: String = "",
    val referralCode: String = ""
)

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String?) -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Unable to open Google Sign-In from this screen context.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned")
            }
        } catch (e: GetCredentialCancellationException) {
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.message
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: $detail", e)
            onAuthCancelled(detail)
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credential found on device: ${e.message}", e)
            onAuthError("No Google account found on this device. Add a Google account in device Settings and tap Confirm again.")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: (SignUpDraft?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSignUpMode by remember { mutableStateOf(true) }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var passcodeNote by remember { mutableStateOf("") }
    var showPasscode by remember { mutableStateOf(false) }
    var referralCode by remember { mutableStateOf("") }
    var agreedToLegal by remember { mutableStateOf(true) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var legalDialogTitle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(250L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { onAuthSuccess(null) },
            onUnauthenticated = { /* Stay on AuthScreen */ },
            scope = scope
        )
    }

    val triggerGoogleAuth: (SignUpDraft?) -> Unit = { draft ->
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess(draft)
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = { detail ->
                isLoading = false
                errorMessage = if (detail.isNullOrBlank()) {
                    "Select your Google account in the prompt to confirm and enter the Home screen."
                } else {
                    "Google Sign-In did not complete ($detail). Check that this APK matches the registered Firebase SHA-1 and your Google account is authorized."
                }
            }
        )
    }

    Scaffold(
        containerColor = PitchBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = CharcoalSurface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CharcoalBorder)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorRed,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            if (isSignUpMode) {
                                when {
                                    firstName.trim().isEmpty() -> {
                                        errorMessage = "Please enter your First Name."
                                        return@Button
                                    }
                                    username.trim().length < 2 -> {
                                        errorMessage = "Username must be at least 2 characters."
                                        return@Button
                                    }
                                    mobile.length != 10 -> {
                                        errorMessage = "Enter a valid 10-digit mobile number."
                                        return@Button
                                    }
                                    email.trim().isNotEmpty() && !email.trim().contains("@") -> {
                                        errorMessage = "Enter a valid email address."
                                        return@Button
                                    }
                                    !agreedToLegal -> {
                                        errorMessage = "Please accept the Terms and Conditions and Privacy Policy."
                                        return@Button
                                    }
                                }
                                val draft = SignUpDraft(
                                    firstName = firstName.trim(),
                                    lastName = lastName.trim(),
                                    username = username.trim(),
                                    mobileNumber = mobile.trim(),
                                    email = email.trim(),
                                    referralCode = referralCode.trim()
                                )
                                triggerGoogleAuth(draft)
                            } else {
                                triggerGoogleAuth(null)
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag(if (isSignUpMode) "signup_confirm_button" else "login_google_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSignUpMode) EmeraldGreen else CrimsonPrimary,
                            contentColor = if (isSignUpMode) PitchBlack else CrispWhite
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = if (isSignUpMode) PitchBlack else CrispWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (isSignUpMode) Icons.Default.CheckCircle else Icons.Default.AccountCircle,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSignUpMode) "Sign Up & Confirm" else "Sign in with Google",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (isSignUpMode) "Secured via Google • " else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                        Text(
                            text = if (isSignUpMode) "Already have an account? Login" else "New player? Create Last Chance account",
                            color = GoldAccent,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .clickable {
                                    isSignUpMode = !isSignUpMode
                                    errorMessage = null
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(CrimsonDark.copy(alpha = 0.35f), PitchBlack, PitchBlack)
                    )
                )
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LastChanceShieldEmblem(size = 88.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Welcome to Last Chance",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrispWhite
                )
                Text(
                    text = "Compete in daily custom rooms & win real cash prizes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Mode Switcher: Sign Up / Login
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CharcoalSurface)
                        .border(1.dp, CharcoalBorder, RoundedCornerShape(12.dp))
                        .padding(4.dp)
                ) {
                    listOf(true to "Sign Up", false to "Login").forEach { (signUpTab, label) ->
                        val active = isSignUpMode == signUpTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) CrimsonPrimary else Color.Transparent)
                                .clickable {
                                    isSignUpMode = signUpTab
                                    errorMessage = null
                                }
                                .padding(vertical = 11.dp),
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

                Spacer(modifier = Modifier.height(14.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CrimsonBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (isSignUpMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GamingTextField(
                                    value = firstName,
                                    onValueChange = { firstName = it },
                                    label = "First Name *",
                                    leadingIcon = { Icon(Icons.Default.Person, null, tint = GoldAccent) },
                                    modifier = Modifier.weight(1f).testTag("signup_first_name")
                                )
                                GamingTextField(
                                    value = lastName,
                                    onValueChange = { lastName = it },
                                    label = "Last Name",
                                    modifier = Modifier.weight(1f).testTag("signup_last_name")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            GamingTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = "Username / Gamer Tag *",
                                leadingIcon = { Icon(Icons.Default.SportsEsports, null, tint = CrimsonPrimary) },
                                modifier = Modifier.fillMaxWidth().testTag("signup_username")
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            // Mobile Number with fixed +91 country code badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CharcoalElevated)
                                        .border(1.dp, CharcoalBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+91",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GoldAccent
                                    )
                                }
                                GamingTextField(
                                    value = mobile,
                                    onValueChange = { input ->
                                        mobile = input.filter { it.isDigit() }.take(10)
                                    },
                                    label = "Mobile Number *",
                                    keyboardType = KeyboardType.Phone,
                                    leadingIcon = { Icon(Icons.Default.Phone, null, tint = EmeraldGreen) },
                                    modifier = Modifier.weight(1f).testTag("signup_mobile")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            GamingTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = "Email",
                                keyboardType = KeyboardType.Email,
                                leadingIcon = { Icon(Icons.Default.Email, null, tint = SlateMuted) },
                                modifier = Modifier.fillMaxWidth().testTag("signup_email")
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            GamingTextField(
                                value = passcodeNote,
                                onValueChange = { passcodeNote = it },
                                label = "Password (Optional)",
                                leadingIcon = { Icon(Icons.Default.Lock, null, tint = SlateMuted) },
                                visualTransformation = if (showPasscode) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPasscode = !showPasscode }) {
                                        Icon(
                                            imageVector = if (showPasscode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showPasscode) "Hide password" else "Show password",
                                            tint = SlateMuted
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("signup_password")
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            GamingTextField(
                                value = referralCode,
                                onValueChange = { referralCode = it.uppercase() },
                                label = "Referral Code (Optional)",
                                leadingIcon = { Icon(Icons.Default.Redeem, null, tint = GoldAccent) },
                                modifier = Modifier.fillMaxWidth().testTag("signup_referral")
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = agreedToLegal,
                                    onCheckedChange = { agreedToLegal = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = CrimsonPrimary,
                                        uncheckedColor = SlateMuted
                                    )
                                )
                                val legalText = buildAnnotatedString {
                                    append("By Registering, I agree to Last Chance's ")
                                    withStyle(SpanStyle(color = GoldAccent, textDecoration = TextDecoration.Underline)) {
                                        append("Terms and Conditions")
                                    }
                                    append(" and ")
                                    withStyle(SpanStyle(color = GoldAccent, textDecoration = TextDecoration.Underline)) {
                                        append("Privacy Policy")
                                    }
                                }
                                Text(
                                    text = legalText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMuted,
                                    modifier = Modifier.clickable {
                                        legalDialogTitle = "Terms & Privacy Policy"
                                    }
                                )
                            }
                        } else {
                            Text(
                                text = "Player Sign In",
                                style = MaterialTheme.typography.titleLarge,
                                color = CrispWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap Sign in with Google below to access your Last Chance wallet, joined rooms, and tournament stats.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted
                            )
                        }
                    }
                }
            }
        }
    }

    if (legalDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { legalDialogTitle = null },
            containerColor = CharcoalSurface,
            title = {
                Text(legalDialogTitle!!, style = MaterialTheme.typography.titleLarge, color = CrispWhite)
            },
            text = {
                Text(
                    text = "1. Players must be 18+ and abide by fair-play esports rules.\n" +
                        "2. Screen recording is mandatory for prize claims when requested.\n" +
                        "3. Teaming, emulators (unless allowed), or hacks result in permanent account suspension.\n" +
                        "4. Your profile & UPI details are strictly secured and never shared with third parties.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )
            },
            confirmButton = {
                TextButton(onClick = { legalDialogTitle = null }) {
                    Text("I Understand", color = GoldAccent)
                }
            }
        )
    }
}

@Composable
fun ProfileOnboardingScreen(
    initialDraft: SignUpDraft?,
    defaultEmail: String,
    isSaving: Boolean,
    feedbackError: String?,
    onSaveProfile: (
        firstName: String,
        lastName: String,
        username: String,
        mobile: String,
        email: String,
        inGameName: String,
        inGameUid: String,
        referralCode: String?
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var firstName by remember { mutableStateOf(initialDraft?.firstName.orEmpty()) }
    var lastName by remember { mutableStateOf(initialDraft?.lastName.orEmpty()) }
    var username by remember { mutableStateOf(initialDraft?.username.orEmpty()) }
    var mobile by remember { mutableStateOf(initialDraft?.mobileNumber.orEmpty()) }
    var email by remember { mutableStateOf(initialDraft?.email?.ifBlank { defaultEmail } ?: defaultEmail) }
    var inGameName by remember { mutableStateOf("") }
    var inGameUid by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf(initialDraft?.referralCode.orEmpty()) }
    var localError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = PitchBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = CharcoalSurface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CharcoalBorder)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val shownError = localError ?: feedbackError
                    if (shownError != null) {
                        Text(
                            text = shownError,
                            color = ErrorRed,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Button(
                        onClick = {
                            when {
                                username.trim().length < 2 -> localError = "Enter a username (min 2 chars)"
                                mobile.length != 10 -> localError = "Enter a valid 10-digit mobile number"
                                else -> {
                                    localError = null
                                    onSaveProfile(
                                        firstName.ifBlank { username },
                                        lastName,
                                        username,
                                        mobile,
                                        email,
                                        inGameName.ifBlank { username },
                                        inGameUid.ifBlank { "000000" },
                                        referralCode.takeIf { it.isNotBlank() }
                                    )
                                }
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("complete_profile_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = PitchBlack)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = PitchBlack, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Confirm & Enter Arena", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Switch Google Account", color = SlateMuted)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PitchBlack)
                .padding(innerPadding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LastChanceShieldEmblem(size = 84.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Complete Your Gamer ID", style = MaterialTheme.typography.headlineMedium, color = CrispWhite)
                Text("Required once to join Last Chance custom rooms", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CrimsonBorder),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GamingTextField(
                                value = firstName,
                                onValueChange = { firstName = it },
                                label = "First Name",
                                modifier = Modifier.weight(1f)
                            )
                            GamingTextField(
                                value = lastName,
                                onValueChange = { lastName = it },
                                label = "Last Name",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GamingTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = "Username *",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CharcoalElevated)
                                    .border(1.dp, CharcoalBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+91", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                            }
                            GamingTextField(
                                value = mobile,
                                onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
                                label = "10-Digit Mobile Number *",
                                keyboardType = KeyboardType.Phone,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GamingTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = "Email",
                            keyboardType = KeyboardType.Email,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GamingTextField(
                                value = inGameName,
                                onValueChange = { inGameName = it },
                                label = "In-Game Name",
                                modifier = Modifier.weight(1f)
                            )
                            GamingTextField(
                                value = inGameUid,
                                onValueChange = { inGameUid = it },
                                label = "In-Game UID",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GamingTextField(
                            value = referralCode,
                            onValueChange = { referralCode = it.uppercase() },
                            label = "Referral Code (Optional)",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GamingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        singleLine = true,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CrimsonPrimary,
            unfocusedBorderColor = CharcoalBorder,
            focusedContainerColor = CharcoalElevated,
            unfocusedContainerColor = CharcoalElevated,
            focusedTextColor = CrispWhite,
            unfocusedTextColor = CrispWhite,
            focusedLabelColor = CrimsonPrimary,
            unfocusedLabelColor = SlateMuted,
            cursorColor = GoldAccent
        )
    )
}
