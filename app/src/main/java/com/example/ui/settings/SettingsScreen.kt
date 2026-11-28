package com.example.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import com.example.ui.theme.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.DiningTable
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItem
import com.example.data.model.OrderType
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.ItemEditorDialog
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.PasscodeTextField
import com.example.ui.components.QuantityStepper
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.ChilliSoft
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TurmericSoft
import com.example.util.BackgroundLockGuard
import com.example.util.BiometricHelper
import com.example.util.BusinessDayUtils
import com.example.util.ImageEncodeResult
import com.example.util.ImageUtils
import com.example.util.QrCodeUtils
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class SettingsSection {
    LIST,
    ACCOUNT,
    SECURITY,
    MENU,
    TABLES,
    PAYMENTS,
    LANGUAGE,
    BUSINESS_DAY,
    BACKUP,
    ABOUT,
    DELETE_ACCOUNT
}

@Composable
fun SettingsScreen(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    isUnlocked: Boolean,
    isAppLocked: Boolean = false,
    viewModel: MainViewModel,
    onLogOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val profile = snapshot.profile
    val existingPinHash = profile?.settingsPinHash.orEmpty()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    var section by remember { mutableStateOf(SettingsSection.LIST) }

    if (!isUnlocked) {
        SettingsPasscodeGate(
            hasExistingPin = existingPinHash.isNotBlank(),
            expectedPinHash = existingPinHash,
            biometricEnabled = profile?.biometricEnabled != false,
            isAppLocked = isAppLocked,
            strings = strings,
            onSetNewPin = { hash ->
                viewModel.updateSettingsPasscode(hash) { res ->
                    res.onSuccess {
                        viewModel.unlockSettings()
                        onShowMessage(strings.passcodeUpdatedMsg)
                    }
                }
            },
            onUnlockSuccess = { viewModel.unlockSettings() }
        )
        return
    }

    if (section != SettingsSection.LIST) {
        BackHandler { section = SettingsSection.LIST }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            if (section != SettingsSection.LIST) {
                Surface(color = SurfaceWhite, border = BorderStroke(1.dp, Steel)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { section = SettingsSection.LIST }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                        Text(
                            text = sectionTitle(section, strings),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            when (section) {
                SettingsSection.LIST -> {
                    SettingsMenuList(strings = strings, onSelect = { section = it })
                }
                SettingsSection.ACCOUNT -> {
                    AccountSettingsPane(snapshot, strings, viewModel, onShowMessage)
                }
                SettingsSection.SECURITY -> {
                    SecuritySettingsPane(snapshot, strings, viewModel, onShowMessage)
                }
                SettingsSection.MENU -> {
                    MenuSettingsPane(snapshot, strings, viewModel)
                }
                SettingsSection.TABLES -> {
                    TablesSettingsPane(snapshot, strings, viewModel)
                }
                SettingsSection.PAYMENTS -> {
                    PaymentsSettingsPane(snapshot, strings, viewModel, onShowMessage)
                }
                SettingsSection.LANGUAGE -> {
                    LanguageSettingsPane(snapshot, strings, viewModel)
                }
                SettingsSection.BUSINESS_DAY -> {
                    BusinessDaySettingsPane(snapshot, strings, viewModel, onShowMessage)
                }
                SettingsSection.BACKUP -> {
                    BackupSettingsPane(snapshot, isOnline, strings, viewModel, onShowMessage)
                }
                SettingsSection.ABOUT -> {
                    AboutSettingsPane(strings, onLogOut)
                }
                SettingsSection.DELETE_ACCOUNT -> {
                    DeleteAccountPane(snapshot, strings, viewModel, onLogOut)
                }
            }
        }
    }
}

private fun sectionTitle(section: SettingsSection, strings: UiStrings): String = when (section) {
    SettingsSection.LIST -> strings.navSettings
    SettingsSection.ACCOUNT -> strings.settingsAccount
    SettingsSection.SECURITY -> strings.settingsSecurity
    SettingsSection.MENU -> strings.settingsMenu
    SettingsSection.TABLES -> strings.settingsTables
    SettingsSection.PAYMENTS -> strings.settingsPayments
    SettingsSection.LANGUAGE -> strings.settingsLanguage
    SettingsSection.BUSINESS_DAY -> strings.settingsBusinessDay
    SettingsSection.BACKUP -> strings.settingsBackup
    SettingsSection.ABOUT -> strings.settingsAbout
    SettingsSection.DELETE_ACCOUNT -> strings.settingsDeleteAccount
}

@Composable
private fun SettingsPasscodeGate(
    hasExistingPin: Boolean,
    expectedPinHash: String,
    biometricEnabled: Boolean,
    isAppLocked: Boolean,
    strings: UiStrings,
    onSetNewPin: (String) -> Unit,
    onUnlockSuccess: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val biometricAvailable = remember(context) { BiometricHelper.isBiometricAvailable(context) }
    val canUseBiometric = hasExistingPin && biometricAvailable && biometricEnabled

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

    LaunchedEffect(canUseBiometric, isResumed, isAppLocked, hasPromptedThisCycle) {
        if (canUseBiometric && isResumed && !isAppLocked && !hasPromptedThisCycle) {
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = BananaLeaf, modifier = Modifier.size(32.dp))
                Text(
                    text = if (hasExistingPin) strings.unlockSettingsTitle else strings.setPasscodeTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (hasExistingPin) strings.unlockSettingsPrompt else strings.setPasscodePrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FilterCoffeeMuted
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
                    Text(errorMsg.orEmpty(), color = Chilli, style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = {
                        if (hasExistingPin) {
                            if (BusinessDayUtils.hashPin(input) == expectedPinHash) {
                                onUnlockSuccess()
                            } else {
                                errorMsg = strings.wrongPasscodeError
                            }
                        } else {
                            val trimmed = input.trim()
                            when {
                                input != trimmed || trimmed.length !in 4..20 -> errorMsg = strings.errPasscodeRule
                                input != confirmInput -> errorMsg = strings.errPasscodeMismatch
                                else -> onSetNewPin(BusinessDayUtils.hashPin(trimmed))
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("unlock_settings_button")
                ) {
                    Text(if (hasExistingPin) strings.unlockButton else strings.save)
                }

                if (hasExistingPin && biometricAvailable && biometricEnabled) {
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
                        Icon(AppIcons.Fingerprint, contentDescription = null, tint = BananaLeaf)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.unlockWithFingerprint, color = BananaLeaf)
                    }
                }

                if (hasExistingPin) {
                    TextButton(
                        enabled = !isVerifyingReset,
                        onClick = {
                            errorMsg = null
                            isVerifyingReset = true
                            scope.launch {
                                try {
                                    val activity = context as? Activity
                                        ?: throw IllegalStateException("Activity required")
                                    val clientId = context.getString(R.string.default_web_client_id)
                                    val credentialManager = CredentialManager.create(context)
                                    val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                                    val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
                                    BackgroundLockGuard.suppressNextStopLock = true
                                    val cred = credentialManager.getCredential(activity, req).credential
                                    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                                        val currentUser = Firebase.auth.currentUser
                                            ?: throw IllegalStateException("Not signed in")
                                        currentUser.reauthenticate(GoogleAuthProvider.getCredential(token, null)).await()
                                        resetPinInput = ""
                                        resetPinConfirm = ""
                                        resetPinError = null
                                        showResetPinDialog = true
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
                        Text(strings.forgotPasscode, color = BananaLeaf)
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
                        Text(resetPinError.orEmpty(), color = Chilli, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = resetPinInput.trim()
                        when {
                            resetPinInput != trimmed || trimmed.length !in 4..20 ->
                                resetPinError = strings.errPasscodeRule
                            resetPinInput != resetPinConfirm ->
                                resetPinError = strings.errPasscodeMismatch
                            else -> {
                                showResetPinDialog = false
                                onSetNewPin(BusinessDayUtils.hashPin(trimmed))
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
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

@Composable
private fun SettingsMenuList(
    strings: UiStrings,
    onSelect: (SettingsSection) -> Unit
) {
    val rows = listOf(
        Triple(SettingsSection.ACCOUNT, strings.settingsAccount, Icons.Rounded.Person),
        Triple(SettingsSection.SECURITY, strings.settingsSecurity, AppIcons.Security),
        Triple(SettingsSection.MENU, strings.settingsMenu, AppIcons.RestaurantMenu),
        Triple(SettingsSection.TABLES, strings.settingsTables, AppIcons.TableRestaurant),
        Triple(SettingsSection.PAYMENTS, strings.settingsPayments, AppIcons.QrCode2),
        Triple(SettingsSection.LANGUAGE, strings.settingsLanguage, AppIcons.Language),
        Triple(SettingsSection.BUSINESS_DAY, strings.settingsBusinessDay, AppIcons.Schedule),
        Triple(SettingsSection.BACKUP, strings.settingsBackup, AppIcons.CloudDone),
        Triple(SettingsSection.ABOUT, strings.settingsAbout, Icons.Rounded.Info),
        Triple(SettingsSection.DELETE_ACCOUNT, strings.settingsDeleteAccount, AppIcons.DeleteForever)
    )
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(rows) { (sec, label, icon) ->
            val isDanger = sec == SettingsSection.DELETE_ACCOUNT
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Steel),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(sec) }
                    .testTag("settings_row_${sec.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDanger) Chilli else BananaLeaf
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDanger) Chilli else FilterCoffee,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = FilterCoffeeMuted
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val profile = snapshot.profile
    val scope = rememberCoroutineScope()
    var ownerName by remember(profile?.ownerName) { mutableStateOf(profile?.ownerName.orEmpty()) }
    var restaurantName by remember(profile?.restaurantName) { mutableStateOf(profile?.restaurantName.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val ownerRequester = remember { BringIntoViewRequester() }
    val restRequester = remember { BringIntoViewRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedTextField(
            value = ownerName,
            onValueChange = { if (it.length <= 60) ownerName = it; errorMsg = null },
            label = { Text(strings.ownerNameLabel) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(ownerRequester)
                .onFocusEvent { if (it.isFocused) scope.launch { ownerRequester.bringIntoView() } }
        )
        OutlinedTextField(
            value = restaurantName,
            onValueChange = { if (it.length <= 80) restaurantName = it; errorMsg = null },
            label = { Text(strings.restaurantNameLabel) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(restRequester)
                .onFocusEvent { if (it.isFocused) scope.launch { restRequester.bringIntoView() } }
        )
        OutlinedTextField(
            value = profile?.mobileNumber.orEmpty(),
            onValueChange = {},
            enabled = false,
            label = { Text(strings.mobileNumberLabel) },
            supportingText = { Text(strings.mobileLockedNote) },
            modifier = Modifier.fillMaxWidth()
        )
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = Chilli)
        Button(
            onClick = {
                val o = ownerName.trim()
                val r = restaurantName.trim()
                when {
                    o.length !in 2..60 -> errorMsg = strings.errOwnerName
                    r.length !in 2..80 -> errorMsg = strings.errRestaurantName
                    else -> viewModel.updateAccountDetails(o, r) { res ->
                        res.onSuccess { onShowMessage(strings.save) }
                        res.onFailure { errorMsg = it.localizedMessage }
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(strings.save)
        }
    }
}

@Composable
private fun SecuritySettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val biometricAvailable = remember(context) { BiometricHelper.isBiometricAvailable(context) }
    val profile = snapshot.profile
    val currentHash = profile?.settingsPinHash.orEmpty()
    val biometricEnabled = profile?.biometricEnabled ?: true
    val appLockEnabled = profile?.effectiveAppLockEnabled ?: true

    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (biometricAvailable) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Steel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(AppIcons.Fingerprint, contentDescription = null, tint = BananaLeaf)
                            Text(
                                text = strings.useFingerprintLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { checked ->
                                viewModel.updateSecurityPreferences(
                                    biometricEnabled = checked,
                                    appLockEnabled = appLockEnabled
                                ) { res ->
                                    res.onSuccess { onShowMessage(strings.save) }
                                }
                            },
                            modifier = Modifier.testTag("switch_biometric_enabled")
                        )
                    }

                    HorizontalDivider(color = Steel)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = strings.appLockOnLaunchLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.appLockSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = FilterCoffeeMuted
                            )
                        }
                        Switch(
                            checked = appLockEnabled,
                            onCheckedChange = { checked ->
                                viewModel.updateSecurityPreferences(
                                    biometricEnabled = biometricEnabled,
                                    appLockEnabled = checked
                                ) { res ->
                                    res.onSuccess { onShowMessage(strings.save) }
                                }
                            },
                            modifier = Modifier.testTag("switch_app_lock_enabled")
                        )
                    }
                }
            }
        }

        if (currentHash.isNotBlank()) {
            PasscodeTextField(
                value = currentPin,
                onValueChange = { currentPin = it; errorMsg = null },
                label = strings.currentPasscodeLabel,
                strings = strings,
                modifier = Modifier.fillMaxWidth()
            )
        }
        PasscodeTextField(
            value = newPin,
            onValueChange = { newPin = it; errorMsg = null },
            label = strings.newPasscodeLabel,
            strings = strings,
            modifier = Modifier.fillMaxWidth()
        )
        PasscodeTextField(
            value = confirmPin,
            onValueChange = { confirmPin = it; errorMsg = null },
            label = strings.confirmPasscodeLabel,
            strings = strings,
            modifier = Modifier.fillMaxWidth()
        )
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = Chilli)
        Button(
            onClick = {
                val trimmedNew = newPin.trim()
                when {
                    currentHash.isNotBlank() && BusinessDayUtils.hashPin(currentPin) != currentHash ->
                        errorMsg = strings.wrongPasscodeError
                    newPin != trimmedNew || trimmedNew.length !in 4..20 ->
                        errorMsg = strings.errPasscodeRule
                    newPin != confirmPin ->
                        errorMsg = strings.errPasscodeMismatch
                    else -> viewModel.updateSettingsPasscode(BusinessDayUtils.hashPin(trimmedNew)) { res ->
                        res.onSuccess {
                            currentPin = ""
                            newPin = ""
                            confirmPin = ""
                            onShowMessage(strings.passcodeUpdatedMsg)
                        }
                        res.onFailure { errorMsg = it.localizedMessage }
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(strings.save)
        }
    }
}

@Composable
private fun MenuSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var catInput by remember { mutableStateOf("") }
    var catError by remember { mutableStateOf<String?>(null) }
    var editingCategory by remember { mutableStateOf<MenuCategory?>(null) }
    var renameCatText by remember { mutableStateOf("") }

    var searchQuery by remember { mutableStateOf("") }
    var showItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex, containerColor = SurfaceWhite, contentColor = BananaLeaf) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(strings.itemsTab) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(strings.categoriesTab) })
        }

        if (tabIndex == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchMenuHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            editingItem = null
                            showItemDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.add)
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    snapshot.categories.forEach { cat ->
                        val catItems = snapshot.items.filter {
                            it.categoryId == cat.id &&
                                (searchQuery.isBlank() || it.name.contains(searchQuery.trim(), ignoreCase = true))
                        }
                        if (catItems.isNotEmpty()) {
                            item(key = "header_${cat.id}") {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BananaLeaf,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(catItems, key = { it.id }) { item ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, Steel),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingItem = item
                                            showItemDialog = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ItemThumbnail(item.name, item.photoBase64, size = 48.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(BusinessDayUtils.formatRupees(item.pricePaise), color = BananaLeaf)
                                        }
                                        Switch(
                                            checked = item.active,
                                            onCheckedChange = { viewModel.toggleItemActive(item.id, it) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = catInput,
                        onValueChange = { if (it.length <= 40) catInput = it; catError = null },
                        label = { Text(strings.categoryNameLabel) },
                        singleLine = true,
                        isError = catError != null,
                        supportingText = { if (catError != null) Text(catError.orEmpty(), color = Chilli) },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val trimmed = catInput.trim()
                            when {
                                trimmed.isEmpty() -> catError = strings.errCategoryEmpty
                                snapshot.categories.any { it.name.equals(trimmed, ignoreCase = true) } ->
                                    catError = strings.errCategoryDuplicate
                                else -> viewModel.addCategory(trimmed, snapshot.categories.size.toLong()) { res ->
                                    res.onSuccess { catInput = "" }
                                    res.onFailure { catError = it.localizedMessage }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .height(52.dp)
                    ) {
                        Text(strings.add)
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(snapshot.categories, key = { it.id }) { cat ->
                        val idx = snapshot.categories.indexOfFirst { it.id == cat.id }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Steel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val ids = snapshot.categories.map { it.id }.toMutableList()
                                            val moved = ids.removeAt(idx)
                                            ids.add(idx - 1, moved)
                                            viewModel.reorderCategories(ids)
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(AppIcons.ArrowUpward, contentDescription = "Move up")
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < snapshot.categories.lastIndex) {
                                            val ids = snapshot.categories.map { it.id }.toMutableList()
                                            val moved = ids.removeAt(idx)
                                            ids.add(idx + 1, moved)
                                            viewModel.reorderCategories(ids)
                                        }
                                    },
                                    enabled = idx < snapshot.categories.lastIndex
                                ) {
                                    Icon(AppIcons.ArrowDownward, contentDescription = "Move down")
                                }
                                IconButton(onClick = {
                                    editingCategory = cat
                                    renameCatText = cat.name
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = {
                                    val hasItems = snapshot.items.any { it.categoryId == cat.id }
                                    if (hasItems) {
                                        catError = strings.moveOrDeleteItemsFirst
                                    } else {
                                        viewModel.deleteCategory(cat.id) { res ->
                                            res.onFailure { catError = it.localizedMessage }
                                        }
                                    }
                                }) {
                                    Icon(AppIcons.DeleteOutline, contentDescription = strings.delete, tint = Chilli)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showItemDialog) {
        ItemEditorDialog(
            existingItem = editingItem,
            categories = snapshot.categories,
            allItems = snapshot.items,
            strings = strings,
            onAddInlineCategory = { name, onCreated ->
                viewModel.addCategory(name, snapshot.categories.size.toLong()) { res ->
                    res.onSuccess { onCreated(it) }
                }
            },
            onDismiss = { showItemDialog = false },
            onSave = { name, pricePaise, categoryId, active, photoBase64 ->
                viewModel.saveItem(editingItem?.id, categoryId, name, pricePaise, active, photoBase64) { res ->
                    res.onSuccess { showItemDialog = false }
                }
            },
            onDelete = editingItem?.let { item ->
                {
                    viewModel.archiveItem(item.id) { res ->
                        res.onSuccess { showItemDialog = false }
                    }
                }
            }
        )
    }

    editingCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text(strings.edit) },
            text = {
                OutlinedTextField(
                    value = renameCatText,
                    onValueChange = { if (it.length <= 40) renameCatText = it },
                    label = { Text(strings.categoryNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameCatText.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.renameCategory(cat.id, trimmed, cat.sortOrder) { res ->
                                res.onSuccess { editingCategory = null }
                            }
                        }
                    },
                    enabled = renameCatText.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun TablesSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel
) {
    var nameInput by remember { mutableStateOf("") }
    var seatsInput by remember { mutableIntStateOf(4) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var editingTable by remember { mutableStateOf<DiningTable?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = nameInput,
            onValueChange = { if (it.length <= 20) nameInput = it; errorMsg = null },
            label = { Text(strings.tableNameLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(strings.seatsLabel, style = MaterialTheme.typography.titleMedium)
            QuantityStepper(
                quantity = seatsInput,
                onDecrement = { if (seatsInput > 1) seatsInput -= 1 },
                onIncrement = { if (seatsInput < 20) seatsInput += 1 },
                canDecrement = seatsInput > 1,
                canIncrement = seatsInput < 20
            )
        }
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = Chilli)
        Button(
            onClick = {
                val trimmed = nameInput.trim()
                when {
                    trimmed.isEmpty() -> errorMsg = strings.errTableName
                    snapshot.tables.any { it.name.equals(trimmed, ignoreCase = true) } ->
                        errorMsg = strings.errTableDuplicate
                    else -> viewModel.saveTable(null, trimmed, seatsInput.toLong()) { res ->
                        res.onSuccess { nameInput = "" }
                        res.onFailure { errorMsg = it.localizedMessage }
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(strings.addTable)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(snapshot.tables, key = { it.id }) { table ->
                val activeForTable = snapshot.activeOrders
                    .filter { it.typeEnum == OrderType.DINE_IN && it.tableId == table.id }
                val usedSeats = activeForTable.sumOf { it.peopleCount.toInt() }.coerceAtLeast(table.occupiedSeats.toInt())
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, Steel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(table.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${table.totalSeats} ${strings.seatsLabel} · ${strings.freeLabel.format(snapshot.freeSeatsForTable(table))}", color = FilterCoffeeMuted)
                        }
                        IconButton(onClick = { editingTable = table }) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                        }
                        IconButton(onClick = {
                            if (activeForTable.isNotEmpty() || usedSeats > 0) {
                                errorMsg = strings.tableInUseNoDelete
                            } else {
                                viewModel.deleteTable(table.id) { res ->
                                    res.onFailure { errorMsg = it.localizedMessage }
                                }
                            }
                        }) {
                            Icon(AppIcons.DeleteOutline, contentDescription = strings.delete, tint = Chilli)
                        }
                    }
                }
            }
        }
    }

    editingTable?.let { tbl ->
        val usedSeats = snapshot.activeOrders
            .filter { it.typeEnum == OrderType.DINE_IN && it.tableId == tbl.id }
            .sumOf { it.peopleCount.toInt() }
            .coerceAtLeast(tbl.occupiedSeats.toInt())
        var editName by remember(tbl) { mutableStateOf(tbl.name) }
        var editSeats by remember(tbl) { mutableIntStateOf(tbl.totalSeats.toInt()) }
        var dialogError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingTable = null },
            title = { Text(strings.edit) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { if (it.length <= 20) editName = it; dialogError = null },
                        label = { Text(strings.tableNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.seatsLabel)
                        QuantityStepper(
                            quantity = editSeats,
                            onDecrement = {
                                if (editSeats - 1 < usedSeats) {
                                    dialogError = strings.seatsBelowInUse.format(usedSeats)
                                } else if (editSeats > 1) {
                                    editSeats -= 1
                                    dialogError = null
                                }
                            },
                            onIncrement = { if (editSeats < 20) editSeats += 1 },
                            canDecrement = editSeats > maxOf(1, usedSeats),
                            canIncrement = editSeats < 20
                        )
                    }
                    if (dialogError != null) Text(dialogError.orEmpty(), color = Chilli)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = editName.trim()
                        when {
                            trimmed.isEmpty() -> dialogError = strings.errTableName
                            snapshot.tables.any { it.id != tbl.id && it.name.equals(trimmed, ignoreCase = true) } ->
                                dialogError = strings.errTableDuplicate
                            editSeats < usedSeats -> dialogError = strings.seatsBelowInUse.format(usedSeats)
                            else -> viewModel.saveTable(tbl.id, trimmed, editSeats.toLong()) { res ->
                                res.onSuccess { editingTable = null }
                                res.onFailure { dialogError = it.localizedMessage }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTable = null }) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PaymentsSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedUpiId = snapshot.profile?.upiId.orEmpty()
    var upiIdInput by remember(savedUpiId) { mutableStateOf(savedUpiId) }
    var upiIdError by remember { mutableStateOf<String?>(null) }
    val upiRequester = remember { BringIntoViewRequester() }

    val qrBase64 = snapshot.profile?.upiQrBase64.orEmpty()
    val qrBitmap = remember(qrBase64) { ImageUtils.decodeCachedBitmap(qrBase64) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                errorMsg = null
                when (val result = ImageUtils.processQrImage(context, uri)) {
                    is ImageEncodeResult.Success -> {
                        viewModel.updateUpiQr(result.base64) { res ->
                            res.onSuccess { onShowMessage(strings.save) }
                            res.onFailure { errorMsg = it.localizedMessage }
                        }
                    }
                    ImageEncodeResult.TooLarge -> errorMsg = strings.errImageTooLarge
                    ImageEncodeResult.InvalidImage -> errorMsg = strings.errImageInvalid
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.upiIdHelperText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FilterCoffeeMuted
                )
                OutlinedTextField(
                    value = upiIdInput,
                    onValueChange = { if (it.length <= 100) upiIdInput = it; upiIdError = null },
                    label = { Text(strings.upiIdLabel) },
                    placeholder = { Text(strings.upiIdPlaceholder) },
                    singleLine = true,
                    isError = upiIdError != null,
                    supportingText = {
                        if (upiIdError != null) Text(upiIdError.orEmpty(), color = Chilli)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(upiRequester)
                        .onFocusEvent { if (it.isFocused) scope.launch { upiRequester.bringIntoView() } }
                        .testTag("settings_upi_id_input")
                )
                Button(
                    onClick = {
                        val cleaned = upiIdInput.trim()
                        if (cleaned.isNotEmpty() && !QrCodeUtils.isValidUpiId(cleaned)) {
                            upiIdError = strings.errUpiIdInvalid
                        } else {
                            viewModel.updateUpiId(cleaned) { res ->
                                res.onSuccess { onShowMessage(strings.save) }
                                res.onFailure { upiIdError = it.localizedMessage }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_save_upi_id_button")
                ) {
                    Text(strings.saveUpiIdButton)
                }
            }
        }

        HorizontalDivider(color = Steel)

        Text(strings.qrHelperText, style = MaterialTheme.typography.bodyMedium, color = FilterCoffeeMuted)
        if (qrBitmap != null) {
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = strings.upiLabel,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(200.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        }
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = Chilli)
        OutlinedButton(
            onClick = {
                BackgroundLockGuard.suppressNextStopLock = true
                qrPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(if (qrBitmap == null) strings.uploadQrButton else strings.replaceQrButton)
        }
        if (qrBitmap != null) {
            OutlinedButton(
                onClick = { viewModel.updateUpiQr("") {} },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Chilli),
                border = BorderStroke(1.dp, Chilli),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(strings.removeQrButton)
            }
        }
    }
}

@Composable
private fun LanguageSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel
) {
    val currentLang = snapshot.profile?.appLanguage ?: AppLanguage.ENGLISH
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LanguageOptionCard("English", "New order · Take payment", currentLang == AppLanguage.ENGLISH) {
            viewModel.saveLanguage(snapshot.profile, AppLanguage.ENGLISH)
        }
        LanguageOptionCard("தங்கிலீஷ்", "நியூ ஆர்டர் · டேக் பேமெண்ட்", currentLang == AppLanguage.TANGLISH) {
            viewModel.saveLanguage(snapshot.profile, AppLanguage.TANGLISH)
        }
        LanguageOptionCard("हिंग्लिश", "न्यू ऑर्डर · टेक पेमेंट", currentLang == AppLanguage.HINGLISH) {
            viewModel.saveLanguage(snapshot.profile, AppLanguage.HINGLISH)
        }
    }
}

@Composable
private fun LanguageOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) BananaLeafSoft else SurfaceWhite,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BananaLeaf else Steel),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FilterCoffeeMuted)
            }
            if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BananaLeaf)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BusinessDaySettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val effectiveMinutes = BusinessDayUtils.effectiveBusinessDayEndMinutes(snapshot.profile)
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(strings.bizDayNextDayNote, style = MaterialTheme.typography.bodyLarge, color = FilterCoffeeMuted)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showPicker = true }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(strings.businessDayEndsAt, style = MaterialTheme.typography.bodyMedium, color = FilterCoffeeMuted)
                    Text(
                        text = BusinessDayUtils.formatEndTimeOfDay(effectiveMinutes),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = BananaLeaf
                    )
                }
                Icon(AppIcons.Schedule, contentDescription = null, tint = BananaLeaf)
            }
        }
    }

    if (showPicker) {
        val state = rememberTimePickerState(
            initialHour = effectiveMinutes / 60,
            initialMinute = effectiveMinutes % 60,
            is24Hour = false
        )
        Dialog(onDismissRequest = { showPicker = false }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = SurfaceWhite) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    TimePicker(state = state)
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showPicker = false }) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                val mins = state.hour * 60 + state.minute
                                viewModel.scheduleBusinessDayEndTime(mins.toLong()) { res ->
                                    res.onSuccess {
                                        showPicker = false
                                        onShowMessage(strings.bizDayNextDayNote)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupSettingsPane(
    snapshot: RestaurantSnapshot,
    isOnline: Boolean,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val accountEmail = remember { Firebase.auth.currentUser?.email.orEmpty() }
    var isVerifying by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = if (isOnline) BananaLeafSoft else TurmericSoft,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isOnline) AppIcons.CloudDone else AppIcons.CloudOff,
                            contentDescription = null,
                            tint = if (isOnline) BananaLeaf else FilterCoffee,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isOnline) strings.syncedStatusLabel else strings.pendingSyncStatusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isOnline) BananaLeaf else FilterCoffee
                        )
                    }
                }

                Text(
                    text = strings.cloudBackupActiveMsg,
                    style = MaterialTheme.typography.bodyLarge,
                    color = FilterCoffee
                )
                if (accountEmail.isNotBlank()) {
                    Text(
                        text = accountEmail,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = BananaLeaf
                    )
                }
                HorizontalDivider(color = Steel)
                Text(
                    text = strings.backupStatsSummary.format(
                        snapshot.categories.size,
                        snapshot.items.size,
                        snapshot.tables.size,
                        snapshot.orders.size
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FilterCoffeeMuted
                )
            }
        }

        if (statusError != null) {
            Text(statusError.orEmpty(), color = Chilli, style = MaterialTheme.typography.bodyMedium)
        }

        Button(
            enabled = !isVerifying,
            onClick = {
                isVerifying = true
                statusError = null
                viewModel.verifyCloudSync { res ->
                    isVerifying = false
                    res.onSuccess { onShowMessage(strings.syncVerifiedMsg) }
                    res.onFailure { statusError = it.localizedMessage ?: "Sync check failed" }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("verify_cloud_backup_button")
        ) {
            Icon(AppIcons.Sync, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.verifySyncButton)
        }

        OutlinedButton(
            onClick = {
                val backupJson = buildBackupJson(snapshot)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_SUBJECT, "${snapshot.profile?.restaurantName ?: "KadaiOrder"} Backup")
                    putExtra(Intent.EXTRA_TEXT, backupJson)
                }
                runCatching {
                    BackgroundLockGuard.suppressNextStopLock = true
                    context.startActivity(Intent.createChooser(sendIntent, strings.settingsBackup))
                }.onFailure {
                    statusError = it.localizedMessage
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("export_json_backup_button")
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, tint = BananaLeaf)
            Spacer(Modifier.width(8.dp))
            Text("Export JSON Backup", color = BananaLeaf)
        }
    }
}

private fun buildBackupJson(snapshot: RestaurantSnapshot): String {
    val root = JSONObject()
    snapshot.profile?.let { p ->
        root.put(
            "profile",
            JSONObject()
                .put("ownerName", p.ownerName)
                .put("restaurantName", p.restaurantName)
                .put("mobileNumber", p.mobileNumber)
                .put("upiId", p.upiId)
                .put("language", p.language)
                .put("businessDayEndMinutes", p.businessDayEndMinutes)
        )
    }
    root.put(
        "categories",
        JSONArray().apply {
            snapshot.categories.forEach { c ->
                put(JSONObject().put("id", c.id).put("name", c.name).put("sortOrder", c.sortOrder))
            }
        }
    )
    root.put(
        "menuItems",
        JSONArray().apply {
            snapshot.items.forEach { i ->
                put(
                    JSONObject()
                        .put("id", i.id)
                        .put("name", i.name)
                        .put("categoryId", i.categoryId)
                        .put("pricePaise", i.pricePaise)
                        .put("active", i.active)
                )
            }
        }
    )
    root.put(
        "tables",
        JSONArray().apply {
            snapshot.tables.forEach { t ->
                put(JSONObject().put("id", t.id).put("name", t.name).put("totalSeats", t.totalSeats))
            }
        }
    )
    root.put(
        "orders",
        JSONArray().apply {
            snapshot.orders.forEach { o ->
                put(
                    JSONObject()
                        .put("id", o.id)
                        .put("orderType", o.orderType)
                        .put("status", o.status)
                        .put("tableName", o.tableName)
                        .put("takeawayCode", o.takeawayCode)
                        .put("businessDate", o.businessDate)
                        .put("paymentMethod", o.paymentMethod)
                        .put("totalPaise", o.totalPaise)
                )
            }
        }
    )
    return root.toString(2)
}

@Composable
private fun AboutSettingsPane(
    strings: UiStrings,
    onLogOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.appVersionLabel, style = MaterialTheme.typography.bodyMedium, color = FilterCoffeeMuted)
                Text("1.0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = Steel)
                Text(strings.privacyPolicyLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(strings.privacyPolicyText, style = MaterialTheme.typography.bodyMedium, color = FilterCoffeeMuted)
            }
        }
        Button(
            onClick = onLogOut,
            colors = ButtonDefaults.buttonColors(containerColor = Chilli),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(AppIcons.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.navLogOut)
        }
    }
}

@Composable
private fun DeleteAccountPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onLogOut: () -> Unit
) {
    val pinHash = snapshot.profile?.settingsPinHash.orEmpty()
    var pinInput by remember { mutableStateOf("") }
    var confirmText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(color = ChilliSoft, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = strings.deleteAccountWarning,
                color = Chilli,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp)
            )
        }
        if (pinHash.isNotBlank()) {
            PasscodeTextField(
                value = pinInput,
                onValueChange = { pinInput = it; errorMsg = null },
                label = strings.enterPasscodeLabel,
                strings = strings,
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = confirmText,
            onValueChange = { confirmText = it; errorMsg = null },
            label = { Text(strings.typeDeleteHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = Chilli)
        Button(
            onClick = {
                if (pinHash.isNotBlank() && BusinessDayUtils.hashPin(pinInput) != pinHash) {
                    errorMsg = strings.wrongPasscodeError
                } else {
                    isDeleting = true
                    viewModel.deleteAllData { res ->
                        isDeleting = false
                        res.onSuccess { onLogOut() }
                        res.onFailure { errorMsg = it.localizedMessage }
                    }
                }
            },
            enabled = confirmText.trim() == strings.deleteKeyword && !isDeleting,
            colors = ButtonDefaults.buttonColors(containerColor = Chilli),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(strings.deleteAccountButton)
        }
    }
}
