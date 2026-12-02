package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.SegmentedTabOption
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.ChilliSoft
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TurmericSoft
import com.example.util.BusinessDayUtils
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
                        SettingsMenuList(snapshot = snapshot, strings = strings, onSelect = { section = it })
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
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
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

    val allRows = remember(snapshot, strings, upiConfigured, languageLabel, endTimeLabel) {
        listOf(
            SettingsRowModel(
                section = SettingsSection.PAYMENTS,
                title = strings.settingsPayments,
                subtitle = if (upiConfigured) strings.upiConfiguredStatus else strings.upiNotConfiguredStatus,
                icon = AppIcons.QrCode2,
                iconBg = BananaLeafSoft,
                iconTint = BananaLeaf,
                isStoreGroup = true
            ),
            SettingsRowModel(
                section = SettingsSection.BUSINESS_DAY,
                title = strings.settingsBusinessDay,
                subtitle = "${strings.businessDayEndsAt}: $endTimeLabel",
                icon = AppIcons.Schedule,
                iconBg = TurmericSoft,
                iconTint = FilterCoffee,
                isStoreGroup = true
            ),
            SettingsRowModel(
                section = SettingsSection.ACCOUNT,
                title = strings.settingsAccount,
                subtitle = profile?.restaurantName?.ifBlank { profile.ownerName }.orEmpty(),
                icon = Icons.Rounded.Person,
                iconBg = BananaLeafSoft,
                iconTint = BananaLeaf,
                isStoreGroup = false
            ),
            SettingsRowModel(
                section = SettingsSection.SECURITY,
                title = strings.settingsSecurity,
                subtitle = if (profile?.biometricEnabled != false) strings.useFingerprintLabel else strings.enterPasscodeLabel,
                icon = AppIcons.Security,
                iconBg = BananaLeafSoft,
                iconTint = BananaLeaf,
                isStoreGroup = false
            ),
            SettingsRowModel(
                section = SettingsSection.LANGUAGE,
                title = strings.settingsLanguage,
                subtitle = languageLabel,
                icon = AppIcons.Language,
                iconBg = TurmericSoft,
                iconTint = FilterCoffee,
                isStoreGroup = false
            ),
            SettingsRowModel(
                section = SettingsSection.BACKUP,
                title = strings.settingsBackup,
                subtitle = if (snapshot.hasPendingWrites) strings.pendingSyncStatusLabel else strings.syncedStatusLabel,
                icon = AppIcons.CloudDone,
                iconBg = BananaLeafSoft,
                iconTint = BananaLeaf,
                isStoreGroup = false
            ),
            SettingsRowModel(
                section = SettingsSection.ABOUT,
                title = strings.settingsAbout,
                subtitle = strings.privacyPolicyLabel,
                icon = Icons.Rounded.Info,
                iconBg = TurmericSoft,
                iconTint = FilterCoffee,
                isStoreGroup = false
            ),
            SettingsRowModel(
                section = SettingsSection.DELETE_ACCOUNT,
                title = strings.settingsDeleteAccount,
                subtitle = "",
                icon = AppIcons.DeleteForever,
                iconBg = ChilliSoft,
                iconTint = Chilli,
                isStoreGroup = false,
                isDanger = true
            )
        )
    }

    val visibleRows = remember(allRows, filterIndex) {
        when (filterIndex) {
            1 -> allRows.filter { it.isStoreGroup }
            2 -> allRows.filter { !it.isStoreGroup }
            else -> allRows
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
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
            item(key = "settings_quick_cards", contentType = "quick_cards") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                ) {
                    SettingsQuickTile(
                        title = strings.settingsMenu,
                        subtitle = "$activeItemsCount ${strings.itemsTab} · $categoriesCount ${strings.categoriesTab}",
                        icon = AppIcons.RestaurantMenu,
                        iconBg = BananaLeafSoft,
                        iconTint = BananaLeaf,
                        onClick = { onSelect(SettingsSection.MENU) },
                        testTag = "settings_row_menu",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    SettingsQuickTile(
                        title = strings.settingsTables,
                        subtitle = "$tablesCount ${strings.tablesCountLabel} · $totalSeats ${strings.seatsLabel}",
                        icon = AppIcons.TableRestaurant,
                        iconBg = TurmericSoft,
                        iconTint = FilterCoffee,
                        onClick = { onSelect(SettingsSection.TABLES) },
                        testTag = "settings_row_tables",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        items(
            items = visibleRows,
            key = { it.section.name },
            contentType = { "settings_menu_row" }
        ) { row ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = SurfaceWhite,
                border = BorderStroke(1.dp, if (row.isDanger) Chilli.copy(alpha = 0.25f) else Steel),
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
                            color = if (row.isDanger) Chilli else FilterCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (row.subtitle.isNotBlank()) {
                            Text(
                                text = row.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = FilterCoffeeMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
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

@Composable
private fun SettingsQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = FilterCoffeeMuted
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FilterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = FilterCoffeeMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
