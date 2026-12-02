package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.Chilli
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay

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
    viewModel: MainViewModel,
    onLogOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val profile = snapshot.profile
    val existingPinHash = profile?.settingsPinHash.orEmpty()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    var section by remember { mutableStateOf(SettingsSection.LIST) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSettingsAuthState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Automatically re-lock protected Settings if the fixed 15-minute window expires while open.
    LaunchedEffect(isUnlocked, viewModel) {
        while (isUnlocked) {
            val remaining = viewModel.remainingSettingsAuthMillis()
            if (remaining <= 0L) {
                viewModel.refreshSettingsAuthState()
                break
            }
            delay(minOf(remaining, 5000L))
            if (!viewModel.refreshSettingsAuthState()) {
                break
            }
        }
    }

    if (!isUnlocked) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            SettingsPasscodeGate(
                hasExistingPin = existingPinHash.isNotBlank(),
                expectedPinHash = existingPinHash,
                biometricEnabled = profile?.biometricEnabled != false,
                strings = strings,
                onVerifyPin = { input -> viewModel.verifySettingsPin(input, existingPinHash) },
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
        }
        return
    }

    if (section != SettingsSection.LIST) {
        BackHandler { section = SettingsSection.LIST }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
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
private fun SettingsMenuList(
    strings: UiStrings,
    onSelect: (SettingsSection) -> Unit
) {
    val rows = remember(strings) {
        listOf(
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
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            items = rows,
            key = { (sec, _, _) -> sec.name },
            contentType = { "settings_menu_row" }
        ) { (sec, label, icon) ->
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
