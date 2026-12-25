package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.util.Log
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.AppLanguage
import com.example.i18n.AppStrings
import com.example.security.AppSettingsSessionManager
import com.example.security.AuthSessionCoordinator
import com.example.security.PinSecurity
import com.example.ui.components.PasscodeTextField
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.SlidingSegmentedControl
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BiometricHelper
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class ReturningAuthAccount(
    val uid: String,
    val email: String,
    val settingsPinHash: String,
    val biometricEnabled: Boolean,
    val allowBiometricUnlock: Boolean = true,
    val allowForgotPinReset: Boolean = true
)

internal fun isMatchingGoogleEmail(signedInEmail: String?, verifiedEmail: String?): Boolean {
    val expected = signedInEmail?.trim().orEmpty()
    val actual = verifiedEmail?.trim().orEmpty()
    if (actual.isEmpty()) return false
    if (expected.isEmpty()) return true
    return expected.equals(actual, ignoreCase = true)
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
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
        AuthSessionCoordinator.onInteractiveSignInSucceeded()
        onAuthSuccess()
        return
    }
    if (AuthSessionCoordinator.shouldSkipAutoSignIn()) {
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
            val hostContext = context.findActivity() ?: context
            val response = withTimeoutOrNull(4000L) {
                credentialManager.getCredential(hostContext, request)
            }
            val cred = response?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withContext(NonCancellable) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    AuthSessionCoordinator.onInteractiveSignInSucceeded()
                }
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
            val activity = context.findActivity()
                ?: throw IllegalStateException("Activity context required for sign-in")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withContext(NonCancellable) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    AuthSessionCoordinator.onInteractiveSignInSucceeded()
                }
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: CancellationException) {
            onAuthCancelled()
            throw e
        } catch (_: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed")
            onAuthCancelled()
        } catch (_: NoCredentialException) {
            Log.w("Auth", "No Google account available for sign-in")
            onAuthError("No Google account found on this device. Add a Google account in device Settings and try again.")
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google Sign-In credential error: ${e.javaClass.simpleName}")
            onAuthError(e.localizedMessage ?: "Google Sign-In could not complete. Check Google Play Services and try again.")
        } catch (_: FirebaseNetworkException) {
            Log.w("Auth", "Network unavailable during Google Sign-In")
            onAuthError("Internet connection required to sign in with Google.")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed: ${e.javaClass.simpleName}")
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun verifySignedInGoogleAccount(
    context: Context,
    credentialManager: CredentialManager,
    expectedEmail: String?,
    wrongAccountMessage: String,
    noInternetMessage: String,
    scope: CoroutineScope,
    onVerified: () -> Unit,
    onError: (String) -> Unit,
    onCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val activity = context.findActivity()
                ?: throw IllegalStateException("Activity context required for verification")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val user = Firebase.auth.currentUser
                    ?: throw IllegalStateException("Not signed in")
                val targetEmail = expectedEmail?.takeIf { it.isNotBlank() } ?: user.email
                if (!isMatchingGoogleEmail(targetEmail, googleCred.id)) {
                    onError(wrongAccountMessage)
                    return@launch
                }
                withContext(NonCancellable) {
                    user.reauthenticate(GoogleAuthProvider.getCredential(googleCred.idToken, null)).await()
                    AuthSessionCoordinator.onInteractiveSignInSucceeded()
                }
                onVerified()
            } else {
                onError("Unexpected credential type")
            }
        } catch (e: CancellationException) {
            onCancelled()
            throw e
        } catch (_: GetCredentialCancellationException) {
            onCancelled()
        } catch (_: NoCredentialException) {
            onError("No Google account found on this device. Add your signed-in Google account and try again.")
        } catch (e: GetCredentialException) {
            onError(e.localizedMessage ?: "Google verification failed. Please try again.")
        } catch (_: FirebaseNetworkException) {
            onError(noInternetMessage)
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Verification failed")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeFirebaseSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    AppSettingsSessionManager.invalidate()
    AuthSessionCoordinator.markExplicitLogout()
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeFirebaseSignOut()
            } catch (e: Exception) {
                Log.w("Auth", "Pre-signout teardown warning: ${e.javaClass.simpleName}")
            }
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.javaClass.simpleName}")
            } finally {
                AppSettingsSessionManager.invalidate()
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit,
    returningAccount: ReturningAuthAccount? = null,
    isSplashVisible: Boolean = false,
    isSwitchingAccount: Boolean = false,
    onReturningUnlocked: (promptPasswordReset: Boolean) -> Unit = { onAuthSuccess() },
    onSwitchAccount: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = remember(selectedLanguage) { AppStrings.get(selectedLanguage) }

    val isReturningUser = returningAccount != null
    val allowBiometricUnlock = returningAccount?.allowBiometricUnlock != false
    val allowForgotPinReset = returningAccount?.allowForgotPinReset != false
    val biometricAvailable = remember(context, allowBiometricUnlock) {
        allowBiometricUnlock && BiometricHelper.isBiometricAvailable(context)
    }
    val hasAppPassword = returningAccount?.settingsPinHash?.isNotBlank() == true
    val preferFingerprint = returningAccount?.biometricEnabled == true && biometricAvailable

    var isAutoChecking by remember(isReturningUser) { mutableStateOf(!isReturningUser) }
    var isLoading by remember { mutableStateOf(false) }
    var isVerifyingForgotPassword by remember { mutableStateOf(false) }
    var isVerifyingPin by remember { mutableStateOf(false) }
    var errorMessage by remember(returningAccount?.uid) { mutableStateOf<String?>(null) }

    var usePasswordMode by remember(returningAccount?.uid, preferFingerprint, hasAppPassword) {
        mutableStateOf(!preferFingerprint && hasAppPassword)
    }
    var passwordInput by remember(returningAccount?.uid) { mutableStateOf("") }
    var hasAutoPromptedBiometric by remember(returningAccount?.uid) { mutableStateOf(false) }
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> isResumed = false
                Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (!isReturningUser) {
        LaunchedEffect(Unit) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isAutoChecking = false
                    onAuthSuccess()
                },
                onUnauthenticated = {
                    isAutoChecking = false
                },
                scope = scope
            )
        }
    }

    val launchFingerprintPrompt: () -> Unit = {
        errorMessage = null
        BiometricHelper.showBiometricPrompt(
            context = context,
            title = strings.deviceLockPromptTitle,
            subtitle = strings.deviceLockPromptSubtitle,
            negativeButtonText = if (hasAppPassword) strings.enterPasswordOption else strings.cancel,
            onSuccess = { onReturningUnlocked(false) },
            onError = { msg -> errorMessage = msg },
            onNegativeButton = {
                if (hasAppPassword) {
                    errorMessage = null
                    usePasswordMode = true
                }
            }
        )
    }

    LaunchedEffect(
        returningAccount?.uid,
        preferFingerprint,
        usePasswordMode,
        isResumed,
        isSplashVisible,
        hasAutoPromptedBiometric
    ) {
        if (
            returningAccount != null &&
            preferFingerprint &&
            !usePasswordMode &&
            isResumed &&
            !isSplashVisible &&
            !hasAutoPromptedBiometric
        ) {
            hasAutoPromptedBiometric = true
            launchFingerprintPrompt()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            containerColor = KadaiTheme.colors.kolamWhite
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!isReturningUser) {
                        SlidingSegmentedControl(
                            options = listOf(
                                SegmentedTabOption(label = "English", testTag = "auth_lang_english"),
                                SegmentedTabOption(label = "தங்கிலீஷ்", testTag = "auth_lang_tanglish"),
                                SegmentedTabOption(label = "हिंग्लिश", testTag = "auth_lang_hinglish")
                            ),
                            selectedIndex = when (selectedLanguage) {
                                AppLanguage.ENGLISH -> 0
                                AppLanguage.TANGLISH -> 1
                                AppLanguage.HINGLISH -> 2
                            },
                            onSelect = { idx ->
                                onLanguageSelected(
                                    when (idx) {
                                        0 -> AppLanguage.ENGLISH
                                        1 -> AppLanguage.TANGLISH
                                        else -> AppLanguage.HINGLISH
                                    }
                                )
                            },
                            labelPrefix = "authLang",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                        color = KadaiTheme.colors.surfaceWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_app_logo),
                                contentDescription = strings.appTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Image(
                                painter = painterResource(id = R.drawable.img_auth_hero),
                                contentDescription = strings.appTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(164.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            if (returningAccount == null) {
                                Text(
                                    text = strings.signInSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KadaiTheme.colors.filterCoffee,
                                    textAlign = TextAlign.Center
                                )

                                if (errorMessage != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    AuthErrorBanner(errorMessage.orEmpty())
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = {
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
                                            onAuthCancelled = {
                                                isLoading = false
                                            }
                                        )
                                    },
                                    enabled = !isLoading && !isAutoChecking,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KadaiTheme.colors.bananaLeaf,
                                        contentColor = KadaiTheme.colors.onBananaLeaf
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("google_sign_in_button")
                                ) {
                                    if (isLoading || isAutoChecking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = KadaiTheme.colors.onBananaLeaf,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.size(10.dp))
                                        Text(strings.signingIn)
                                    } else {
                                        Icon(
                                            imageVector = AppIcons.Login,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.size(10.dp))
                                        Text(
                                            text = strings.signInWithGoogle,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(
                                                Intent.ACTION_VIEW,
                                                "https://accounts.google.com/signin/recovery".toUri()
                                            )
                                            context.startActivity(intent)
                                        }.onFailure {
                                            errorMessage = "Open accounts.google.com/signin/recovery in your browser."
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("forgot_google_password_button")
                                ) {
                                    Text(
                                        text = strings.forgotGooglePassword,
                                        color = KadaiTheme.colors.bananaLeaf,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = KadaiTheme.colors.bananaLeafSoft,
                                    border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = strings.signedInAsLabel,
                                            tint = KadaiTheme.colors.bananaLeaf,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.signedInAsLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KadaiTheme.colors.filterCoffeeMuted
                                            )
                                            Text(
                                                text = returningAccount.email,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = KadaiTheme.colors.filterCoffee,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("auth_signed_in_email")
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.unlockSessionSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KadaiTheme.colors.filterCoffeeMuted,
                                    textAlign = TextAlign.Center
                                )

                                if (errorMessage != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    AuthErrorBanner(errorMessage.orEmpty())
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                val returningActionsEnabled =
                                    !isVerifyingForgotPassword && !isVerifyingPin && !isSwitchingAccount

                                if (usePasswordMode && hasAppPassword) {
                                    PasscodeTextField(
                                        value = passwordInput,
                                        onValueChange = {
                                            passwordInput = it
                                            errorMessage = null
                                        },
                                        label = strings.enterPasswordLabel,
                                        strings = strings,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_password_input")
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Button(
                                        onClick = {
                                            errorMessage = null
                                            isVerifyingPin = true
                                            val candidate = passwordInput
                                            val storedHash = returningAccount.settingsPinHash
                                            scope.launch {
                                                val ok = withContext(Dispatchers.Default) {
                                                    PinSecurity.verifyPin(candidate, storedHash)
                                                }
                                                isVerifyingPin = false
                                                if (ok) {
                                                    passwordInput = ""
                                                    onReturningUnlocked(false)
                                                } else {
                                                    errorMessage = strings.wrongPasscodeError
                                                }
                                            }
                                        },
                                        enabled = returningActionsEnabled && passwordInput.isNotEmpty(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KadaiTheme.colors.bananaLeaf,
                                            contentColor = KadaiTheme.colors.onBananaLeaf
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("auth_password_unlock_button")
                                    ) {
                                        if (isVerifyingPin) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = KadaiTheme.colors.onBananaLeaf,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(strings.verifyingIdentity)
                                        } else {
                                            Text(
                                                text = strings.unlockButton,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }

                                    if (biometricAvailable) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = {
                                                errorMessage = null
                                                usePasswordMode = false
                                                launchFingerprintPrompt()
                                            },
                                            enabled = returningActionsEnabled,
                                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KadaiTheme.colors.bananaLeaf),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .testTag("auth_use_fingerprint_button")
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Fingerprint,
                                                contentDescription = strings.useFingerprintOption,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = strings.useFingerprintOption,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                } else {
                                    if (biometricAvailable) {
                                        Button(
                                            onClick = { launchFingerprintPrompt() },
                                            enabled = returningActionsEnabled,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = KadaiTheme.colors.bananaLeaf,
                                                contentColor = KadaiTheme.colors.onBananaLeaf
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .testTag("auth_fingerprint_unlock_button")
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Fingerprint,
                                                contentDescription = strings.unlockWithFingerprint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = strings.unlockWithFingerprint,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }

                                        if (hasAppPassword) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            OutlinedButton(
                                                onClick = {
                                                    errorMessage = null
                                                    usePasswordMode = true
                                                },
                                                enabled = returningActionsEnabled,
                                                border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = KadaiTheme.colors.bananaLeaf),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 50.dp)
                                                    .testTag("auth_enter_password_button")
                                            ) {
                                                Text(
                                                    text = strings.enterPasswordOption,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    } else if (allowForgotPinReset) {
                                        Button(
                                            onClick = {
                                                errorMessage = null
                                                isVerifyingForgotPassword = true
                                                verifySignedInGoogleAccount(
                                                    context = context,
                                                    credentialManager = credentialManager,
                                                    expectedEmail = returningAccount.email,
                                                    wrongAccountMessage = String.format(
                                                        strings.wrongGoogleAccountError,
                                                        returningAccount.email
                                                    ),
                                                    noInternetMessage = "Internet connection required to verify with Google.",
                                                    scope = scope,
                                                    onVerified = {
                                                        isVerifyingForgotPassword = false
                                                        onReturningUnlocked(hasAppPassword)
                                                    },
                                                    onError = { msg ->
                                                        isVerifyingForgotPassword = false
                                                        errorMessage = msg
                                                    },
                                                    onCancelled = {
                                                        isVerifyingForgotPassword = false
                                                    }
                                                )
                                            },
                                            enabled = returningActionsEnabled,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = KadaiTheme.colors.bananaLeaf,
                                                contentColor = KadaiTheme.colors.onBananaLeaf
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .testTag("auth_verify_google_continue_button")
                                        ) {
                                            if (isVerifyingForgotPassword) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    color = KadaiTheme.colors.onBananaLeaf,
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(strings.verifyingIdentity)
                                            } else {
                                                Text(
                                                    text = strings.continueWithGoogleButton,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    } else {
                                        AuthOwnerRecoveryNotice(message = strings.kdsPinRecoveryOwnerOnlyNote)
                                    }
                                }

                                if (allowForgotPinReset) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(
                                        onClick = {
                                            errorMessage = null
                                            isVerifyingForgotPassword = true
                                            verifySignedInGoogleAccount(
                                                context = context,
                                                credentialManager = credentialManager,
                                                expectedEmail = returningAccount.email,
                                                wrongAccountMessage = String.format(
                                                    strings.wrongGoogleAccountError,
                                                    returningAccount.email
                                                ),
                                                noInternetMessage = "Internet connection required to verify with Google.",
                                                scope = scope,
                                                onVerified = {
                                                    isVerifyingForgotPassword = false
                                                    onReturningUnlocked(hasAppPassword)
                                                },
                                                onError = { msg ->
                                                    isVerifyingForgotPassword = false
                                                    errorMessage = msg
                                                },
                                                onCancelled = {
                                                    isVerifyingForgotPassword = false
                                                }
                                            )
                                        },
                                        enabled = returningActionsEnabled,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("auth_forgot_password_button")
                                    ) {
                                        if (isVerifyingForgotPassword) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = KadaiTheme.colors.bananaLeaf,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = strings.verifyingIdentity,
                                                color = KadaiTheme.colors.bananaLeaf,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        } else {
                                            Text(
                                                text = strings.forgotPasswordLink,
                                                color = KadaiTheme.colors.bananaLeaf,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                } else if (hasAppPassword) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    AuthOwnerRecoveryNotice(message = strings.kdsPinRecoveryOwnerOnlyNote)
                                }

                                TextButton(
                                    onClick = {
                                        errorMessage = null
                                        onSwitchAccount()
                                    },
                                    enabled = returningActionsEnabled,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("auth_switch_account_button")
                                ) {
                                    if (isSwitchingAccount) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = KadaiTheme.colors.filterCoffeeMuted,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            imageVector = AppIcons.Logout,
                                            contentDescription = strings.switchAccountSignOut,
                                            tint = KadaiTheme.colors.filterCoffeeMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = strings.switchAccountSignOut,
                                        color = KadaiTheme.colors.filterCoffeeMuted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(KadaiTheme.colors.turmeric)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        color = KadaiTheme.colors.chilliSoft,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            color = KadaiTheme.colors.chilli,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun AuthOwnerRecoveryNotice(message: String) {
    Surface(
        color = KadaiTheme.colors.turmericSoft,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_owner_recovery_only_notice")
    ) {
        Text(
            text = message,
            color = KadaiTheme.colors.filterCoffee,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(12.dp)
        )
    }
}
