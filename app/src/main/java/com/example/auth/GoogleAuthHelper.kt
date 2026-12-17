package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.model.AppLanguage
import com.example.ui.theme.AmarColor
import com.example.ui.theme.HeenaColor
import com.example.ui.theme.MamtaColor
import com.example.util.IndianCurrencyAndWords
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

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
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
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
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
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
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun linkCurrentUserWithGoogle(
    context: Context,
    credentialManager: CredentialManager,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
    onCancelled: () -> Unit = {}
) {
    val user = Firebase.auth.currentUser
    if (user == null) {
        onError("Please sign in first.")
        return
    }
    val activity = context.findActivity() ?: run {
        onError("Unable to launch Google linking without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onError("Google configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                user.linkWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onSuccess()
            } else {
                onError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            onCancelled()
        } catch (e: FirebaseAuthUserCollisionException) {
            onError("This Gmail is already linked to another account. Use Sign Out and Continue with Gmail instead.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Failed to link Gmail account")
        }
    }
}

fun sendPhoneOtp(
    context: Context,
    phoneInput: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken?, e164Phone: String) -> Unit,
    onAutoVerified: (PhoneAuthCredential) -> Unit,
    onError: (String) -> Unit,
    onProviderDisabled: () -> Unit = {}
) {
    val e164 = IndianCurrencyAndWords.normalizePhoneE164(phoneInput)
    if (e164.length < 10) {
        onError("Enter a valid 10-digit mobile number (e.g. 9328195924).")
        return
    }
    val activity = context.findActivity() ?: run {
        onError("Unable to start OTP verification without an Activity context.")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            onAutoVerified(credential)
        }

        override fun onVerificationFailed(e: FirebaseException) {
            val rawMsg = e.message.orEmpty()
            val isDisabled = (e is FirebaseAuthException && e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") ||
                rawMsg.contains("17006") ||
                rawMsg.contains("not allowed", ignoreCase = true) ||
                rawMsg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true)
            val isIntegrityOrRecaptcha = rawMsg.contains("Integrity", ignoreCase = true) ||
                rawMsg.contains("reCAPTCHA", ignoreCase = true) ||
                rawMsg.contains("Play Store", ignoreCase = true)

            Log.w("Auth", "Phone OTP unavailable (${e.javaClass.simpleName}): $rawMsg")

            if (isDisabled) {
                onProviderDisabled()
            }
            val msg = when {
                isDisabled ->
                    "SMS OTP is not enabled yet in Firebase Console (Authentication → Sign-in method → Phone). Tap 'Continue with Gmail (Google)' to log in right now."
                isIntegrityOrRecaptcha ->
                    "Device verification (Play Integrity / reCAPTCHA) is unavailable on this device. Please use 'Continue with Gmail (Google)' to log in."
                e is FirebaseTooManyRequestsException ->
                    "Too many OTP attempts. Please wait a few minutes or sign in with Gmail."
                e is FirebaseAuthInvalidCredentialsException ->
                    "Invalid mobile number format. Include 10 digits or +91."
                else -> e.localizedMessage ?: "Failed to send OTP."
            }
            onError(msg)
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token, e164)
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(e164)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }
    PhoneAuthProvider.verifyPhoneNumber(builder.build())
}

fun signInWithPhoneOtp(
    verificationId: String,
    code: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanCode = code.trim()
    if (cleanCode.length < 6) {
        onError("Enter the 6-digit OTP sent to your mobile.")
        return
    }
    signInWithPhoneCredential(
        credential = PhoneAuthProvider.getCredential(verificationId, cleanCode),
        onSuccess = onSuccess,
        onError = onError,
        scope = scope
    )
}

fun signInWithPhoneCredential(
    credential: PhoneAuthCredential,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    scope.launch {
        try {
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Phone OTP verification failed: ${e.message}")
            onError(e.localizedMessage ?: "Invalid or expired OTP.")
        }
    }
}

fun linkCurrentUserWithPhoneOtp(
    verificationId: String,
    code: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanCode = code.trim()
    if (cleanCode.length < 6) {
        onError("Enter the 6-digit OTP sent to your mobile.")
        return
    }
    linkCurrentUserWithPhoneCredential(
        credential = PhoneAuthProvider.getCredential(verificationId, cleanCode),
        onSuccess = onSuccess,
        onError = onError,
        scope = scope
    )
}

fun linkCurrentUserWithPhoneCredential(
    credential: PhoneAuthCredential,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val user = Firebase.auth.currentUser
    if (user == null) {
        onError("Please sign in first.")
        return
    }
    scope.launch {
        try {
            user.linkWithCredential(credential).await()
            onSuccess()
        } catch (e: FirebaseAuthUserCollisionException) {
            onError("This mobile number is already linked to another account.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Failed to verify OTP.")
        }
    }
}

fun signOut(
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
    onSelectLanguage: (AppLanguage) -> Unit,
    onVerifyAdminPin: suspend (String) -> Boolean,
    onAdminPinUnlocked: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalStrings.current
    val currentLanguage = LocalLanguage.current

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var adminPinInput by remember { mutableStateOf("") }
    var failedPinAttempts by remember { mutableIntStateOf(0) }
    var pinLockedUntilMs by remember { mutableLongStateOf(0L) }

    var mobileInput by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var sentToPhone by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E3B5A),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = currentLanguage == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang.nativeLabel) },
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .testTag("auth_lang_${lang.code}")
                    )
                }
            }

            // Branded Logo Card using user-supplied HR brand mark
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E3B5A)),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.brand_logo_hr),
                        contentDescription = strings.signInTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.signInTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.groupSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFDE68A)
                        )
                    }
                }
            }

            // 3 Company Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompanyBadgePill("Heena Roadways", HeenaColor, Modifier.weight(1f))
                CompanyBadgePill("Mamta Patidar", MamtaColor, Modifier.weight(1f))
                CompanyBadgePill("Amar Travel", AmarColor, Modifier.weight(1f))
            }

            // Dual Direct Login Card (Mobile OTP + Gmail)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.signInSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val triggerGoogleSignIn = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = { isLoading = false }
                        )
                    }

                    // 1. Admin Login via 4-Digit PIN (No OTP)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.adminPinLoginTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = adminPinInput,
                            onValueChange = { adminPinInput = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text(strings.adminPinLabel) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            enabled = !isLoading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_pin_input")
                        )
                        Button(
                            onClick = {
                                val now = System.currentTimeMillis()
                                if (now < pinLockedUntilMs) {
                                    val secs = ((pinLockedUntilMs - now) / 1000L).coerceAtLeast(1L)
                                    errorMessage = "Too many wrong PIN attempts. Wait ${secs}s."
                                    return@Button
                                }
                                errorMessage = null
                                isLoading = true
                                scope.launch {
                                    val valid = onVerifyAdminPin(adminPinInput)
                                    if (!valid) {
                                        failedPinAttempts += 1
                                        if (failedPinAttempts >= 5) {
                                            pinLockedUntilMs = System.currentTimeMillis() + 30_000L
                                            failedPinAttempts = 0
                                        }
                                        isLoading = false
                                        errorMessage = strings.wrongPinError
                                        return@launch
                                    }
                                    failedPinAttempts = 0
                                    attemptAutoSignIn(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAdminPinUnlocked()
                                        },
                                        onUnauthenticated = {
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = {
                                                    isLoading = false
                                                    onAdminPinUnlocked()
                                                },
                                                onAuthError = { msg ->
                                                    isLoading = false
                                                    errorMessage = msg
                                                },
                                                scope = scope,
                                                onAuthCancelled = { isLoading = false }
                                            )
                                        },
                                        scope = scope
                                    )
                                }
                            },
                            enabled = !isLoading && adminPinInput.length == 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("admin_pin_login_button")
                        ) {
                            Text(strings.unlockAdminLabel, maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = strings.orLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }

                    // 2. Gmail (Google Sign-In)
                    OutlinedButton(
                        onClick = triggerGoogleSignIn,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading && verificationId == null) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Email, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.signInWithGmail,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = strings.orLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.mobileLoginTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (verificationId == null) {
                        OutlinedTextField(
                            value = mobileInput,
                            onValueChange = { mobileInput = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(16) },
                            label = { Text(strings.mobileNumberLabel) },
                            prefix = {
                                if (!mobileInput.trim().startsWith("+")) {
                                    Text("+91 ")
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mobile_number_input")
                        )

                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                isLoading = true
                                sendPhoneOtp(
                                    context = context,
                                    phoneInput = mobileInput,
                                    resendToken = null,
                                    onCodeSent = { vid, token, e164 ->
                                        isLoading = false
                                        verificationId = vid
                                        resendToken = token
                                        sentToPhone = e164
                                    },
                                    onAutoVerified = { credential ->
                                        signInWithPhoneCredential(
                                            credential = credential,
                                            onSuccess = {
                                                isLoading = false
                                                onAuthSuccess()
                                            },
                                            onError = { msg ->
                                                isLoading = false
                                                errorMessage = msg
                                            },
                                            scope = scope
                                        )
                                    },
                                    onError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    }
                                )
                            },
                            enabled = !isLoading && mobileInput.filter { it.isDigit() }.length >= 10,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("send_otp_button")
                        ) {
                            Icon(Icons.Default.Sms, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.sendOtpLabel, style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        Text(
                            text = "OTP -> $sentToPhone",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text(strings.enterOtpLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input")
                        )

                        Button(
                            onClick = {
                                val vid = verificationId ?: return@Button
                                errorMessage = null
                                isLoading = true
                                signInWithPhoneOtp(
                                    verificationId = vid,
                                    code = otpCode,
                                    onSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope
                                )
                            },
                            enabled = !isLoading && otpCode.length == 6,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("verify_otp_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.verifyAndLoginLabel, style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = {
                                    verificationId = null
                                    otpCode = ""
                                    errorMessage = null
                                },
                                enabled = !isLoading
                            ) {
                                Text(strings.changeNumberLabel)
                            }
                            TextButton(
                                onClick = {
                                    errorMessage = null
                                    isLoading = true
                                    sendPhoneOtp(
                                        context = context,
                                        phoneInput = sentToPhone.ifBlank { mobileInput },
                                        resendToken = resendToken,
                                        onCodeSent = { vid, token, e164 ->
                                            isLoading = false
                                            verificationId = vid
                                            resendToken = token
                                            sentToPhone = e164
                                        },
                                        onAutoVerified = { credential ->
                                            signInWithPhoneCredential(
                                                credential = credential,
                                                onSuccess = {
                                                    isLoading = false
                                                    onAuthSuccess()
                                                },
                                                onError = { msg ->
                                                    isLoading = false
                                                    errorMessage = msg
                                                },
                                                scope = scope
                                            )
                                        },
                                        onError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        }
                                    )
                                },
                                enabled = !isLoading
                            ) {
                                Text(strings.resendOtpLabel)
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                TextButton(
                                    onClick = triggerGoogleSignIn,
                                    enabled = !isLoading
                                ) {
                                    Text(strings.signInWithGmail, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    FeatureRow(Icons.Default.LocalShipping, "Daily Trips & Driver Dispatch")
                    FeatureRow(Icons.AutoMirrored.Filled.ReceiptLong, "Printed Bill Book PDF + WhatsApp")
                    FeatureRow(Icons.Default.DirectionsCar, "Fleet, Party Ledger & Contacts Sync")
                    FeatureRow(Icons.Default.CloudDone, "Offline Auto-Save & Real-Time Sync")
                }
            }
        }
    }
}

@Composable
private fun CompanyBadgePill(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
