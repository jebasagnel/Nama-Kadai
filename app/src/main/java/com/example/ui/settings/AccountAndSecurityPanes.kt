package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.model.AppLanguage
import com.example.data.preferences.AppThemeController
import com.example.data.preferences.AppThemeMode
import com.example.i18n.UiStrings
import com.example.security.AuthEnvironmentGuard
import com.example.security.PinAttemptLimiter
import com.example.security.PinSecurity
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.AppUpdatesSettingsCard
import com.example.ui.components.HomeWidgetsSettingsCard
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.PasscodeTextField
import com.example.ui.components.SegmentedTabOption
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BiometricHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
internal fun ProfileSecurityAndAppHubPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onLogOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenDeleteAccount: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = remember(strings) {
        listOf(
            SegmentedTabOption(strings.settingsTabProfile, "settings_hub_tab_profile"),
            SegmentedTabOption(strings.settingsTabSecurity, "settings_hub_tab_security"),
            SegmentedTabOption(strings.settingsTabLanguageApp, "settings_hub_tab_language_app")
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        KadaiSegmentedTabs(
            options = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
        )
        when (selectedTab) {
            0 -> AccountSettingsPane(
                snapshot = snapshot,
                strings = strings,
                viewModel = viewModel,
                onLogOut = onLogOut,
                onShowMessage = onShowMessage,
                onOpenDeleteAccount = onOpenDeleteAccount
            )
            1 -> SecuritySettingsPane(
                snapshot = snapshot,
                strings = strings,
                viewModel = viewModel,
                onShowMessage = onShowMessage
            )
            else -> {
                val floatingBottomInset = LocalFloatingBottomBarInset.current
                Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val context = LocalContext.current
                val currentThemeMode by AppThemeController.themeMode.collectAsStateWithLifecycle()
                val themeOptions = remember(strings) {
                    listOf(
                        SegmentedTabOption(strings.themeModeLight, "settings_theme_light"),
                        SegmentedTabOption(strings.themeModeDark, "settings_theme_dark"),
                        SegmentedTabOption(strings.themeModeSystem, "settings_theme_system")
                    )
                }
                Text(
                    text = strings.settingsThemeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee
                )
                KadaiSegmentedTabs(
                    options = themeOptions,
                    selectedIndex = when (currentThemeMode) {
                        AppThemeMode.LIGHT -> 0
                        AppThemeMode.DARK -> 1
                        AppThemeMode.SYSTEM -> 2
                    },
                    onSelect = { idx ->
                        val nextMode = when (idx) {
                            0 -> AppThemeMode.LIGHT
                            1 -> AppThemeMode.DARK
                            else -> AppThemeMode.SYSTEM
                        }
                        AppThemeController.setThemeMode(context, nextMode)
                    },
                    modifier = Modifier.testTag("settings_theme_selector")
                )
                HorizontalDivider(color = KadaiTheme.colors.steel)
                Text(
                    text = strings.settingsLanguage,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee
                )
                val currentLang = snapshot.profile?.appLanguage ?: AppLanguage.ENGLISH
                LanguageOptionRow("English", "New order · Take payment", currentLang == AppLanguage.ENGLISH) {
                    viewModel.saveLanguage(snapshot.profile, AppLanguage.ENGLISH)
                }
                LanguageOptionRow("தங்கிலீஷ்", "நியூ ஆர்டர் · டேக் பேமெண்ட்", currentLang == AppLanguage.TANGLISH) {
                    viewModel.saveLanguage(snapshot.profile, AppLanguage.TANGLISH)
                }
                LanguageOptionRow("हिंग्लिश", "न्यू ऑर्डर · टेक पेमेंट", currentLang == AppLanguage.HINGLISH) {
                    viewModel.saveLanguage(snapshot.profile, AppLanguage.HINGLISH)
                }
                HorizontalDivider(color = KadaiTheme.colors.steel)
                val tableManagementEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
                val kdsConfig by viewModel.kdsConfig.collectAsStateWithLifecycle()
                val isDeviceKitchenLocked by viewModel.isDeviceKitchenLocked.collectAsStateWithLifecycle()
                HomeWidgetsSettingsCard(
                    strings = strings,
                    onShowMessage = onShowMessage,
                    isKitchenLocked = isDeviceKitchenLocked,
                    tableManagementEnabled = tableManagementEnabled,
                    kdsEnabled = kdsConfig.kdsEnabled
                )
                AppUpdatesSettingsCard(viewModel = viewModel, strings = strings)
                Text(
                    text = strings.settingsAbout,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee
                )
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = KadaiTheme.colors.surfaceWhite,
                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.appVersionLabel, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider(color = KadaiTheme.colors.steel)
                        Text(strings.privacyPolicyLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(strings.privacyPolicyText, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
                    }
                }
                Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
            }
            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(KadaiTheme.colors.bananaLeaf)
                ) {
                    Text("✓", color = KadaiTheme.colors.onBananaLeaf, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AccountSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onLogOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenDeleteAccount: (() -> Unit)? = null
) {
    val profile = snapshot.profile
    val scope = rememberCoroutineScope()
    val currentUser = remember { Firebase.auth.currentUser }
    val accountEmail = remember(currentUser?.uid, profile?.userId) {
        currentUser?.email.orEmpty().ifBlank {
            if (AuthEnvironmentGuard.isCurrentBuildSandboxEnabled() &&
                profile?.userId == AuthEnvironmentGuard.PREVIEW_SANDBOX_UID
            ) {
                AuthEnvironmentGuard.PREVIEW_SANDBOX_EMAIL
            } else {
                ""
            }
        }
    }
    var ownerName by remember(profile?.ownerName) { mutableStateOf(profile?.ownerName.orEmpty()) }
    var restaurantName by remember(profile?.restaurantName) { mutableStateOf(profile?.restaurantName.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val ownerRequester = remember { BringIntoViewRequester() }
    val restRequester = remember { BringIntoViewRequester() }

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (accountEmail.isNotBlank()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_account_email_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KadaiTheme.colors.bananaLeafSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = KadaiTheme.colors.bananaLeaf,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.signedInAsLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = KadaiTheme.colors.filterCoffeeMuted
                        )
                        Text(
                            text = accountEmail,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.filterCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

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
        Spacer(Modifier.height(10.dp))
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = KadaiTheme.colors.chilli)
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
            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(strings.save)
        }

        HorizontalDivider(color = KadaiTheme.colors.steel, modifier = Modifier.padding(vertical = 4.dp))

        Button(
            onClick = onLogOut,
            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.chilli),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("settings_logout_button")
        ) {
            Icon(AppIcons.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.navLogOut)
        }

        if (onOpenDeleteAccount != null) {
            OutlinedButton(
                onClick = onOpenDeleteAccount,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = KadaiTheme.colors.chilli),
                border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_open_delete_account_button")
            ) {
                Icon(AppIcons.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.settingsDeleteAccount)
            }
        }
    }
}

@Composable
internal fun SecuritySettingsPane(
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

    val attemptLimiter = remember { PinAttemptLimiter() }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (biometricAvailable) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Fingerprint, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf)
                        Text(
                            text = strings.useFingerprintLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Switch(
                        checked = biometricEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateSecurityPreferences(biometricEnabled = checked) { res ->
                                res.onSuccess { onShowMessage(strings.save) }
                            }
                        },
                        modifier = Modifier.testTag("switch_biometric_enabled")
                    )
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
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = KadaiTheme.colors.chilli)
        Button(
            onClick = {
                when {
                    currentHash.isNotBlank() && attemptLimiter.isLockedOut() ->
                        errorMsg = strings.errTooManyPinAttempts.format(
                            attemptLimiter.remainingCooldownSeconds().coerceAtLeast(1)
                        )
                    currentHash.isNotBlank() && !PinSecurity.verifyPin(currentPin, currentHash) -> {
                        val locked = attemptLimiter.recordFailure()
                        errorMsg = if (locked) {
                            strings.errTooManyPinAttempts.format(
                                attemptLimiter.remainingCooldownSeconds().coerceAtLeast(1)
                            )
                        } else {
                            strings.wrongPasscodeError
                        }
                    }
                    !PinSecurity.isValidPinFormat(newPin) ->
                        errorMsg = strings.errPasscodeRule
                    newPin != confirmPin ->
                        errorMsg = strings.errPasscodeMismatch
                    else -> {
                        attemptLimiter.reset()
                        viewModel.updateSettingsPasscode(PinSecurity.hashPin(newPin.trim())) { res ->
                            res.onSuccess {
                                currentPin = ""
                                newPin = ""
                                confirmPin = ""
                                onShowMessage(strings.passcodeUpdatedMsg)
                            }
                            res.onFailure { errorMsg = it.localizedMessage }
                        }
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(strings.save)
        }
    }
}

@Composable
internal fun AboutSettingsPane(
    strings: UiStrings,
    viewModel: MainViewModel
) {
    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AppUpdatesSettingsCard(viewModel = viewModel, strings = strings)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.appVersionLabel, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
                Text(
                    text = BuildConfig.VERSION_NAME,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = KadaiTheme.colors.steel)
                Text(strings.privacyPolicyLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(strings.privacyPolicyText, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
            }
        }
    }
}

@Composable
internal fun DeleteAccountPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onLogOut: () -> Unit
) {
    val pinHash = snapshot.profile?.settingsPinHash.orEmpty()
    val deleteAttemptLimiter = remember { PinAttemptLimiter() }
    var pinInput by remember { mutableStateOf("") }
    var confirmText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(color = KadaiTheme.colors.chilliSoft, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = strings.deleteAccountWarning,
                color = KadaiTheme.colors.chilli,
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
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = KadaiTheme.colors.chilli)
        Button(
            onClick = {
                if (pinHash.isNotBlank() && deleteAttemptLimiter.isLockedOut()) {
                    errorMsg = strings.errTooManyPinAttempts.format(
                        deleteAttemptLimiter.remainingCooldownSeconds().coerceAtLeast(1)
                    )
                } else if (pinHash.isNotBlank() && !PinSecurity.verifyPin(pinInput, pinHash)) {
                    val locked = deleteAttemptLimiter.recordFailure()
                    errorMsg = if (locked) {
                        strings.errTooManyPinAttempts.format(
                            deleteAttemptLimiter.remainingCooldownSeconds().coerceAtLeast(1)
                        )
                    } else {
                        strings.wrongPasscodeError
                    }
                } else {
                    deleteAttemptLimiter.reset()
                    isDeleting = true
                    viewModel.deleteAllData { res ->
                        isDeleting = false
                        res.onSuccess { onLogOut() }
                        res.onFailure { errorMsg = it.localizedMessage }
                    }
                }
            },
            enabled = confirmText.trim() == strings.deleteKeyword && !isDeleting,
            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.chilli),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(strings.deleteAccountButton)
        }
    }
}
