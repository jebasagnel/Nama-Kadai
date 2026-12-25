package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.AppUpdatesSettingsCard
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.SmartAlertsSettingsCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.AppUpdateUiState
import com.example.util.BusinessDayUtils
import com.example.util.TrackScreenJankState
import com.example.util.TrackScrollJankState
import kotlinx.coroutines.delay

enum class SettingsSection {
    LIST,
    ACCOUNT,
    SECURITY,
    MENU,
    MENU_ITEMS_CATEGORIES,
    MENU_PREFERENCES_DATA,
    MENU_MANAGE_COMBOS,
    TABLES,
    PAYMENTS,
    KDS,
    LANGUAGE,
    BUSINESS_DAY,
    BACKUP,
    ABOUT,
    DELETE_ACCOUNT
}

internal fun parentSectionOf(section: SettingsSection): SettingsSection = when (section) {
    SettingsSection.DELETE_ACCOUNT -> SettingsSection.ACCOUNT
    SettingsSection.MENU_ITEMS_CATEGORIES,
    SettingsSection.MENU_PREFERENCES_DATA -> SettingsSection.MENU
    SettingsSection.MENU_MANAGE_COMBOS -> SettingsSection.MENU_PREFERENCES_DATA
    else -> SettingsSection.LIST
}

private data class SettingsRowModel(
    val section: SettingsSection,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconBg: Color,
    val iconTint: Color,
    val isStoreGroup: Boolean,
    val isDanger: Boolean = false
)

@Composable
fun SettingsScreen(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onLogOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val profile = snapshot.profile
    val existingPinHash = profile?.settingsPinHash.orEmpty()
    val isUnlocked by viewModel.isSettingsUnlocked.collectAsStateWithLifecycle()
    var section by remember { mutableStateOf(SettingsSection.LIST) }

    TrackScreenJankState("Settings", section.ordinal)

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
        val allowBiometricOnDevice by viewModel.allowBiometricOnThisDevice.collectAsStateWithLifecycle()
        val allowForgotPinOnDevice by viewModel.allowForgotPinOnThisDevice.collectAsStateWithLifecycle()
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
                onUnlockSuccess = { viewModel.unlockSettings() },
                allowBiometricUnlock = allowBiometricOnDevice,
                allowForgotPinReset = allowForgotPinOnDevice
            )
        }
        return
    }

    val combosEnabled by viewModel.combosEnabled.collectAsStateWithLifecycle()
    LaunchedEffect(combosEnabled, section) {
        if (!combosEnabled && section == SettingsSection.MENU_MANAGE_COMBOS) {
            section = SettingsSection.MENU_PREFERENCES_DATA
        }
    }

    if (section != SettingsSection.LIST) {
        BackHandler {
            section = parentSectionOf(section)
        }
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
                if (section != SettingsSection.LIST && section != SettingsSection.MENU_MANAGE_COMBOS) {
                    Surface(color = KadaiTheme.colors.surfaceWhite, border = BorderStroke(1.dp, KadaiTheme.colors.steel)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { section = parentSectionOf(section) },
                                modifier = Modifier.testTag("settings_subpage_back_button")
                            ) {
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
                        val hasPendingWrites by viewModel.hasPendingWrites.collectAsStateWithLifecycle()
                        val tableManagementEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
                        val quickPayNowEnabled by viewModel.quickPayNowEnabled.collectAsStateWithLifecycle()
                        val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
                        val availableUpdateVersion = when (val s = appUpdateState) {
                            is AppUpdateUiState.UpdateAvailable -> s.release.latestVersionName
                            is AppUpdateUiState.Downloading -> s.release.latestVersionName
                            is AppUpdateUiState.ReadyToInstall -> s.release.latestVersionName
                            else -> null
                        }
                        val kdsConfig by viewModel.kdsConfig.collectAsStateWithLifecycle()
                        SettingsMenuList(
                            snapshot = snapshot,
                            viewModel = viewModel,
                            hasPendingWrites = hasPendingWrites,
                            tableManagementEnabled = tableManagementEnabled,
                            quickPayNowEnabled = quickPayNowEnabled,
                            kdsEnabled = kdsConfig.kdsEnabled,
                            kdsRoleKitchen = kdsConfig.deviceRole == com.example.kds.DeviceRole.KITCHEN,
                            availableUpdateVersion = availableUpdateVersion,
                            strings = strings,
                            onShowMessage = onShowMessage,
                            onSelect = { section = it }
                        )
                    }
                    SettingsSection.ACCOUNT -> {
                        ProfileSecurityAndAppHubPane(
                            snapshot = snapshot,
                            strings = strings,
                            viewModel = viewModel,
                            onLogOut = onLogOut,
                            onShowMessage = onShowMessage,
                            onOpenDeleteAccount = { section = SettingsSection.DELETE_ACCOUNT }
                        )
                    }
                    SettingsSection.SECURITY -> {
                        SecuritySettingsPane(snapshot, strings, viewModel, onShowMessage)
                    }
                    SettingsSection.MENU -> {
                        MenuCatalogHubPane(
                            snapshot = snapshot,
                            strings = strings,
                            onOpenItemsAndCategories = { section = SettingsSection.MENU_ITEMS_CATEGORIES },
                            onOpenPreferencesAndData = { section = SettingsSection.MENU_PREFERENCES_DATA }
                        )
                    }
                    SettingsSection.MENU_ITEMS_CATEGORIES -> {
                        ItemsAndCategoriesPane(snapshot, strings, viewModel, onShowMessage)
                    }
                    SettingsSection.MENU_PREFERENCES_DATA -> {
                        CatalogPreferencesDataPane(
                            snapshot = snapshot,
                            strings = strings,
                            viewModel = viewModel,
                            onOpenManageCombos = { section = SettingsSection.MENU_MANAGE_COMBOS },
                            onShowMessage = onShowMessage
                        )
                    }
                    SettingsSection.MENU_MANAGE_COMBOS -> {
                        val combos by viewModel.combos.collectAsStateWithLifecycle()
                        ManageCombosPane(
                            combos = combos,
                            categories = snapshot.categories,
                            allItems = snapshot.items,
                            strings = strings,
                            onBack = { section = SettingsSection.MENU_PREFERENCES_DATA },
                            onSaveCombo = { comboId, name, pricePaise, active, photoBase64, includedItems, onDone ->
                                viewModel.saveCombo(comboId, name, pricePaise, active, photoBase64, includedItems, onDone)
                            },
                            onToggleActive = { comboId, active -> viewModel.toggleComboActive(comboId, active) },
                            onDeleteCombo = { comboId, onDone -> viewModel.deleteCombo(comboId, onDone) }
                        )
                    }
                    SettingsSection.TABLES -> {
                        TablesSettingsPane(snapshot, strings, viewModel)
                    }
                    SettingsSection.PAYMENTS,
                    SettingsSection.BUSINESS_DAY -> {
                        BillingAndBusinessDaySettingsPane(snapshot, strings, viewModel, onShowMessage)
                    }
                    SettingsSection.KDS -> {
                        KdsSettingsPane(snapshot, strings, viewModel, onShowMessage)
                    }
                    SettingsSection.LANGUAGE -> {
                        LanguageSettingsPane(snapshot, strings, viewModel)
                    }
                    SettingsSection.BACKUP -> {
                        val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
                        BackupSettingsPane(snapshot, isOnline, strings, viewModel, onShowMessage)
                    }
                    SettingsSection.ABOUT -> {
                        AboutSettingsPane(strings, viewModel)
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
    SettingsSection.ACCOUNT -> strings.settingsAccountSecurityAppTitle
    SettingsSection.SECURITY -> strings.settingsSecurity
    SettingsSection.MENU -> strings.settingsMenuCatalogTitle
    SettingsSection.MENU_ITEMS_CATEGORIES -> strings.menuHubItemsCategoriesTitle
    SettingsSection.MENU_PREFERENCES_DATA -> strings.menuHubPrefsDataTitle
    SettingsSection.MENU_MANAGE_COMBOS -> strings.manageCombosTitle
    SettingsSection.TABLES -> strings.settingsTablesOrderFlowTitle
    SettingsSection.PAYMENTS,
    SettingsSection.BUSINESS_DAY -> strings.settingsBillingBizDayTitle
    SettingsSection.KDS -> strings.settingsKds
    SettingsSection.LANGUAGE -> strings.settingsLanguage
    SettingsSection.BACKUP -> strings.settingsDataBackupSyncTitle
    SettingsSection.ABOUT -> strings.settingsAbout
    SettingsSection.DELETE_ACCOUNT -> strings.settingsDeleteAccount
}

@Composable
private fun SettingsMenuList(
    snapshot: RestaurantSnapshot,
    viewModel: MainViewModel,
    hasPendingWrites: Boolean,
    tableManagementEnabled: Boolean,
    quickPayNowEnabled: Boolean,
    kdsEnabled: Boolean,
    kdsRoleKitchen: Boolean,
    availableUpdateVersion: String?,
    strings: UiStrings,
    onShowMessage: (String) -> Unit,
    onSelect: (SettingsSection) -> Unit
) {
    var filterIndex by remember { mutableIntStateOf(0) }
    val filterOptions = remember(strings) {
        listOf(
            SegmentedTabOption(strings.settingsFilterAll, "settings_filter_all"),
            SegmentedTabOption(strings.settingsFilterStore, "settings_filter_store"),
            SegmentedTabOption(strings.settingsFilterApp, "settings_filter_app")
        )
    }

    val profile = snapshot.profile
    val activeItemsCount = remember(snapshot.items) { snapshot.items.count { !it.archived } }
    val categoriesCount = snapshot.categories.size
    val tablesCount = snapshot.tables.size
    val totalSeats = snapshot.totalSeats
    val upiConfigured = !profile?.upiId.isNullOrBlank() || !profile?.upiQrBase64.isNullOrBlank()
    val languageLabel = when (profile?.appLanguage ?: AppLanguage.ENGLISH) {
        AppLanguage.ENGLISH -> "English"
        AppLanguage.TANGLISH -> "தங்கிலீஷ்"
        AppLanguage.HINGLISH -> "हिंग्लिश"
    }
    val endTimeLabel = BusinessDayUtils.formatEndTimeOfDay(
        BusinessDayUtils.effectiveBusinessDayEndMinutes(profile)
    )

    val colors = KadaiTheme.colors
    val allRows = remember(
        colors,
        snapshot,
        hasPendingWrites,
        tableManagementEnabled,
        quickPayNowEnabled,
        kdsEnabled,
        kdsRoleKitchen,
        availableUpdateVersion,
        strings,
        activeItemsCount,
        categoriesCount,
        tablesCount,
        totalSeats,
        upiConfigured,
        languageLabel,
        endTimeLabel
    ) {
        listOf(
            SettingsRowModel(
                section = SettingsSection.MENU,
                title = strings.settingsMenuCatalogTitle,
                subtitle = "$activeItemsCount ${strings.itemsTab} • $categoriesCount ${strings.categoriesTab}",
                icon = AppIcons.RestaurantMenu,
                iconBg = colors.bananaLeafSoft,
                iconTint = colors.bananaLeaf,
                isStoreGroup = true
            ),
            SettingsRowModel(
                section = SettingsSection.TABLES,
                title = strings.settingsTablesOrderFlowTitle,
                subtitle = when {
                    tableManagementEnabled -> "$tablesCount ${strings.tablesCountLabel} • $totalSeats ${strings.seatsLabel}"
                    quickPayNowEnabled -> strings.quickModePayNowPill
                    else -> strings.quickModePayLaterPill
                },
                icon = AppIcons.TableRestaurant,
                iconBg = colors.turmericSoft,
                iconTint = colors.filterCoffee,
                isStoreGroup = true
            ),
            SettingsRowModel(
                section = SettingsSection.PAYMENTS,
                title = strings.settingsBillingBizDayTitle,
                subtitle = "${if (upiConfigured) strings.upiConfiguredStatus else strings.upiNotConfiguredStatus} • ${strings.businessDayEndsAt}: $endTimeLabel",
                icon = AppIcons.QrCode2,
                iconBg = colors.bananaLeafSoft,
                iconTint = colors.bananaLeaf,
                isStoreGroup = true
            ),
            SettingsRowModel(
                section = SettingsSection.KDS,
                title = strings.settingsKds,
                subtitle = if (kdsEnabled) {
                    "${strings.settingsKdsDesc} • ${if (kdsRoleKitchen) strings.kdsRoleKitchen else strings.kdsRoleCounter}"
                } else {
                    strings.settingsKdsDesc
                },
                icon = AppIcons.Restaurant,
                iconBg = colors.turmericSoft,
                iconTint = colors.filterCoffee,
                isStoreGroup = true
            ),
            SettingsRowModel(
                section = SettingsSection.BACKUP,
                title = strings.settingsDataBackupSyncTitle,
                subtitle = if (hasPendingWrites) strings.pendingSyncStatusLabel else strings.syncedStatusLabel,
                icon = AppIcons.CloudDone,
                iconBg = colors.bananaLeafSoft,
                iconTint = colors.bananaLeaf,
                isStoreGroup = false
            ),
            SettingsRowModel(
                section = SettingsSection.ACCOUNT,
                title = strings.settingsAccountSecurityAppTitle,
                subtitle = if (!availableUpdateVersion.isNullOrBlank()) {
                    "${profile?.restaurantName?.ifBlank { profile.ownerName }.orEmpty()} · ${strings.appUpdateBadgeLabel.format(availableUpdateVersion)}"
                } else {
                    "${profile?.restaurantName?.ifBlank { profile.ownerName }.orEmpty()} · $languageLabel"
                },
                icon = Icons.Rounded.Person,
                iconBg = colors.turmericSoft,
                iconTint = colors.filterCoffee,
                isStoreGroup = false
            )
        )
    }

    val storeRows = remember(allRows) { allRows.filter { it.isStoreGroup } }
    val accountRows = remember(allRows) { allRows.filter { !it.isStoreGroup } }

    val listState = rememberLazyListState()
    TrackScrollJankState("settings_list", listState)

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = 16.dp + floatingBottomInset
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "settings_filter_tabs", contentType = "segmented_tabs") {
            KadaiSegmentedTabs(
                options = filterOptions,
                selectedIndex = filterIndex,
                onSelect = { filterIndex = it }
            )
        }

        if (filterIndex != 2) {
            if (filterIndex == 0) {
                item(key = "settings_group_store", contentType = "group_header") {
                    Text(
                        text = strings.settingsGroupStore,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffeeMuted,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }
            }

            items(
                items = storeRows,
                key = { it.section.name },
                contentType = { "settings_menu_row" }
            ) { row ->
                SettingsRowCard(row = row, onSelect = onSelect)
            }

            item(key = "settings_smart_alerts_card", contentType = "smart_alerts_card") {
                SmartAlertsSettingsCard(
                    viewModel = viewModel,
                    strings = strings,
                    onShowMessage = onShowMessage
                )
            }
        }

        if (filterIndex != 1) {
            if (filterIndex == 0) {
                item(key = "settings_group_account", contentType = "group_header") {
                    Text(
                        text = strings.settingsGroupAccount,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffeeMuted,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
            }

            items(
                items = accountRows,
                key = { it.section.name },
                contentType = { "settings_menu_row" }
            ) { row ->
                SettingsRowCard(row = row, onSelect = onSelect)
            }

            item(key = "settings_app_updates_card", contentType = "app_updates_card") {
                AppUpdatesSettingsCard(
                    viewModel = viewModel,
                    strings = strings
                )
            }
        }
    }
}

@Composable
private fun SettingsRowCard(
    row: SettingsRowModel,
    onSelect: (SettingsSection) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(1.dp, if (row.isDanger) KadaiTheme.colors.chilli.copy(alpha = 0.25f) else KadaiTheme.colors.steel),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(row.section) }
            .testTag("settings_row_${row.section.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(row.iconBg)
            ) {
                Icon(
                    imageVector = row.icon,
                    contentDescription = null,
                    tint = row.iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (row.isDanger) KadaiTheme.colors.chilli else KadaiTheme.colors.filterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (row.subtitle.isNotBlank()) {
                    Text(
                        text = row.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = KadaiTheme.colors.filterCoffeeMuted
            )
        }
    }
}
