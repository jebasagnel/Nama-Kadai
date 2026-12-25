package com.example.ui.settings

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.i18n.UiStrings
import com.example.security.PinAttemptLimiter
import com.example.security.PinSecurity
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.PasscodeTextField
import com.example.ui.auth.findActivity
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BiometricHelper
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
internal fun SettingsPasscodeGate(
    hasExistingPin: Boolean,
    expectedPinHash: String,
    biometricEnabled: Boolean,
    strings: UiStrings,
    onVerifyPin: (String) -> Boolean,
    onSetNewPin: (String) -> Unit,
    onUnlockSuccess: () -> Unit,
    allowBiometricUnlock: Boolean = true,
    allowForgotPinReset: Boolean = true
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val biometricAvailable = remember(context, allowBiometricUnlock) {
        allowBiometricUnlock && BiometricHelper.isBiometricAvailable(context)
    }
    val canUseBiometric = hasExistingPin && expectedPinHash.isNotBlank() && biometricAvailable && biometricEnabled && allowBiometricUnlock

    val attemptLimiter = remember { PinAttemptLimiter() }
    var input by remember { mutableStateOf("") }
    var confirmInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var hasPromptedThisCycle by remember { mutableStateOf(false) }

    var isVerifyingReset by remember { mutableStateOf(false) }
    var showResetPinDialog by remember { mutableStateOf(false) }
    var resetPinInput by remember { mutableStateOf("") }
    var resetPinConfirm by remember { mutableStateOf("") }
    var resetPinError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> isResumed = false
                Lifecycle.Event.ON_STOP -> {
                    isResumed = false
                    hasPromptedThisCycle = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(canUseBiometric, isResumed, hasPromptedThisCycle) {
        if (canUseBiometric && isResumed && !hasPromptedThisCycle) {
            hasPromptedThisCycle = true
            BiometricHelper.showBiometricPrompt(
                context = context,
                title = strings.biometricPromptTitle,
                subtitle = strings.biometricPromptSubtitle,
                negativeButtonText = strings.biometricUsePasscode,
                onSuccess = onUnlockSuccess,
                onError = { errorMsg = it }
            )
        }
    }

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 20.dp + floatingBottomInset),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf, modifier = Modifier.size(32.dp))
                Text(
                    text = if (hasExistingPin) strings.unlockSettingsTitle else strings.setPasscodeTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (hasExistingPin) strings.unlockSettingsPrompt else strings.setPasscodePrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadaiTheme.colors.filterCoffeeMuted
                )
                PasscodeTextField(
                    value = input,
                    onValueChange = { input = it; errorMsg = null },
                    label = strings.enterPasscodeLabel,
                    strings = strings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_passcode_input")
                )
                if (!hasExistingPin) {
                    PasscodeTextField(
                        value = confirmInput,
                        onValueChange = { confirmInput = it; errorMsg = null },
                        label = strings.confirmPasscodeLabel,
                        strings = strings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_confirm_passcode_input")
                    )
                }
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = {
                        if (hasExistingPin) {
                            if (attemptLimiter.isLockedOut()) {
                                errorMsg = strings.errTooManyPinAttempts.format(
                                    attemptLimiter.remainingCooldownSeconds().coerceAtLeast(1)
                                )
                            } else if (onVerifyPin(input)) {
                                attemptLimiter.reset()
                                input = ""
                                onUnlockSuccess()
                            } else {
                                val triggeredLockout = attemptLimiter.recordFailure()
                                errorMsg = if (triggeredLockout) {
                                    strings.errTooManyPinAttempts.format(
                                        attemptLimiter.remainingCooldownSeconds().coerceAtLeast(1)
                                    )
                                } else {
                                    strings.wrongPasscodeError
                                }
                            }
                        } else {
                            when {
                                !PinSecurity.isValidPinFormat(input) -> errorMsg = strings.errPasscodeRule
                                input != confirmInput -> errorMsg = strings.errPasscodeMismatch
                                else -> onSetNewPin(PinSecurity.hashPin(input.trim()))
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("unlock_settings_button")
                ) {
                    Text(if (hasExistingPin) strings.unlockButton else strings.save)
                }

                if (canUseBiometric) {
                    OutlinedButton(
                        onClick = {
                            BiometricHelper.showBiometricPrompt(
                                context = context,
                                title = strings.biometricPromptTitle,
                                subtitle = strings.biometricPromptSubtitle,
                                negativeButtonText = strings.biometricUsePasscode,
                                onSuccess = onUnlockSuccess,
                                onError = { errorMsg = it }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unlock_settings_fingerprint_button")
                    ) {
                        Icon(AppIcons.Fingerprint, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.unlockWithFingerprint, color = KadaiTheme.colors.bananaLeaf)
                    }
                }

                if (hasExistingPin && allowForgotPinReset) {
                    TextButton(
                        enabled = !isVerifyingReset,
                        onClick = {
                            errorMsg = null
                            isVerifyingReset = true
                            scope.launch {
                                try {
                                    val activity = context.findActivity()
                                        ?: throw IllegalStateException("Activity required")
                                    val clientId = context.getString(R.string.default_web_client_id)
                                    val credentialManager = CredentialManager.create(context)
                                    val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                                    val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
                                    val cred = credentialManager.getCredential(activity, req).credential
                                    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                        val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                                        val currentUser = Firebase.auth.currentUser
                                            ?: throw IllegalStateException("Not signed in")
                                        val signedInEmail = currentUser.email?.trim()
                                        if (!signedInEmail.isNullOrEmpty() && !signedInEmail.equals(googleCred.id.trim(), ignoreCase = true)) {
                                            errorMsg = "Please choose the signed-in Google account ($signedInEmail)"
                                        } else {
                                            currentUser.reauthenticate(GoogleAuthProvider.getCredential(googleCred.idToken, null)).await()
                                            resetPinInput = ""
                                            resetPinConfirm = ""
                                            resetPinError = null
                                            showResetPinDialog = true
                                        }
                                    } else {
                                        errorMsg = "Verification failed"
                                    }
                                } catch (_: GetCredentialCancellationException) {
                                    // User cancelled verification
                                } catch (e: Exception) {
                                    errorMsg = e.localizedMessage ?: "Verification failed"
                                } finally {
                                    isVerifyingReset = false
                                }
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("forgot_passcode_button")
                    ) {
                        Text(strings.forgotPasscode, color = KadaiTheme.colors.bananaLeaf)
                    }
                } else if (hasExistingPin) {
                    Surface(
                        color = KadaiTheme.colors.turmericSoft,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_owner_recovery_only_notice")
                    ) {
                        Text(
                            text = strings.kdsPinRecoveryOwnerOnlyNote,
                            color = KadaiTheme.colors.filterCoffee,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }

    if (showResetPinDialog) {
        AlertDialog(
            onDismissRequest = { showResetPinDialog = false },
            title = { Text(strings.resetPasscodeViaGoogle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PasscodeTextField(
                        value = resetPinInput,
                        onValueChange = { resetPinInput = it; resetPinError = null },
                        label = strings.newPasscodeLabel,
                        strings = strings,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PasscodeTextField(
                        value = resetPinConfirm,
                        onValueChange = { resetPinConfirm = it; resetPinError = null },
                        label = strings.confirmPasscodeLabel,
                        strings = strings,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (resetPinError != null) {
                        Text(resetPinError.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            !PinSecurity.isValidPinFormat(resetPinInput) ->
                                resetPinError = strings.errPasscodeRule
                            resetPinInput != resetPinConfirm ->
                                resetPinError = strings.errPasscodeMismatch
                            else -> {
                                attemptLimiter.reset()
                                showResetPinDialog = false
                                onSetNewPin(PinSecurity.hashPin(resetPinInput.trim()))
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf)
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetPinDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
