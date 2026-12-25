package com.example.ui.settings

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.ui.components.LocalFloatingBottomBarInset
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.preferences.BillAdjustmentMode
import com.example.i18n.UiStrings
import com.example.security.AuthEnvironmentGuard
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.SlidingSegmentedControl
import com.example.ui.components.SmartAlertsSettingsCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.BuildConfig
import com.example.util.BusinessDayUtils
import com.example.util.ExportFileUtils
import com.example.util.ImageEncodeResult
import com.example.util.ImageUtils
import com.example.util.QrCodeUtils
import com.example.util.StoreBackupCodec
import com.example.util.StoreBackupPlan
import com.example.util.StoreBackupPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun BillingAndBusinessDaySettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val billAdjustMode by viewModel.billAdjustmentMode.collectAsStateWithLifecycle()

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PaymentsSettingsContent(
            snapshot = snapshot,
            strings = strings,
            viewModel = viewModel,
            onShowMessage = onShowMessage
        )

        HorizontalDivider(color = KadaiTheme.colors.steel)

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_default_adjust_mode_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.settingsDefaultAdjustModeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee
                )
                Text(
                    text = strings.settingsDefaultAdjustModeSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = KadaiTheme.colors.filterCoffeeMuted
                )
                SlidingSegmentedControl(
                    options = listOf(
                        SegmentedTabOption(
                            label = strings.adjustDiscountRupeesChip,
                            testTag = "settings_default_adjust_amount"
                        ),
                        SegmentedTabOption(
                            label = strings.adjustDiscountPercentChip,
                            testTag = "settings_default_adjust_percent"
                        )
                    ),
                    selectedIndex = if (billAdjustMode == BillAdjustmentMode.AMOUNT) 0 else 1,
                    onSelect = { idx ->
                        viewModel.setBillAdjustmentMode(
                            if (idx == 0) BillAdjustmentMode.AMOUNT else BillAdjustmentMode.PERCENT
                        )
                    },
                    labelPrefix = "settingsDefaultAdjust",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        HorizontalDivider(color = KadaiTheme.colors.steel)

        BusinessDaySettingsContent(
            snapshot = snapshot,
            strings = strings,
            viewModel = viewModel,
            onShowMessage = onShowMessage
        )

        HorizontalDivider(color = KadaiTheme.colors.steel)

        SmartAlertsSettingsCard(
            viewModel = viewModel,
            strings = strings,
            onShowMessage = onShowMessage
        )
    }
}

@Composable
internal fun PaymentsSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PaymentsSettingsContent(
            snapshot = snapshot,
            strings = strings,
            viewModel = viewModel,
            onShowMessage = onShowMessage
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PaymentsSettingsContent(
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
    val qrBitmap by produceState<Bitmap?>(
        initialValue = ImageUtils.getCachedBitmapIfPresent(qrBase64),
        qrBase64
    ) {
        value = if (qrBase64.isBlank()) {
            null
        } else {
            ImageUtils.decodeCachedBitmapAsync(qrBase64)
        }
    }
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
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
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
                    color = KadaiTheme.colors.filterCoffeeMuted
                )
                OutlinedTextField(
                    value = upiIdInput,
                    onValueChange = { if (it.length <= 100) upiIdInput = it; upiIdError = null },
                    label = { Text(strings.upiIdLabel) },
                    placeholder = { Text(strings.upiIdPlaceholder) },
                    singleLine = true,
                    isError = upiIdError != null,
                    supportingText = {
                        if (upiIdError != null) Text(upiIdError.orEmpty(), color = KadaiTheme.colors.chilli)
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
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_save_upi_id_button")
                ) {
                    Text(strings.saveUpiIdButton)
                }
            }
        }

        HorizontalDivider(color = KadaiTheme.colors.steel)

        Text(strings.qrHelperText, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
        val currentQrBitmap = qrBitmap
        if (currentQrBitmap != null) {
            Image(
                bitmap = currentQrBitmap.asImageBitmap(),
                contentDescription = strings.upiLabel,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(200.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        }
        if (errorMsg != null) Text(errorMsg.orEmpty(), color = KadaiTheme.colors.chilli)
        OutlinedButton(
            onClick = {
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
                colors = ButtonDefaults.outlinedButtonColors(contentColor = KadaiTheme.colors.chilli),
                border = BorderStroke(1.dp, KadaiTheme.colors.chilli),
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
internal fun LanguageSettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel
) {
    val currentLang = snapshot.profile?.appLanguage ?: AppLanguage.ENGLISH
    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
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
        color = if (selected) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel),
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
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
            }
            if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf)
        }
    }
}

@Composable
internal fun BusinessDaySettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BusinessDaySettingsContent(
            snapshot = snapshot,
            strings = strings,
            viewModel = viewModel,
            onShowMessage = onShowMessage
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BusinessDaySettingsContent(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val effectiveMinutes = BusinessDayUtils.effectiveBusinessDayEndMinutes(snapshot.profile)
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(strings.bizDayNextDayNote, style = MaterialTheme.typography.bodyLarge, color = KadaiTheme.colors.filterCoffeeMuted)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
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
                    Text(strings.businessDayEndsAt, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
                    Text(
                        text = BusinessDayUtils.formatEndTimeOfDay(effectiveMinutes),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.bananaLeaf
                    )
                }
                Icon(AppIcons.Schedule, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf)
            }
        }
        val isLaggingToday = remember(snapshot.profile, effectiveMinutes) {
            BusinessDayUtils.isTodayLaggingCalendarDate(snapshot.profile)
        }
        if (BusinessDayUtils.isDaytimeCutoffWarning(effectiveMinutes)) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = KadaiTheme.colors.turmericSoft,
                border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_day_daytime_warning")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.ErrorOutline,
                            contentDescription = null,
                            tint = KadaiTheme.colors.chilli,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isLaggingToday) {
                                strings.dateLagWarningMessage.format(
                                    BusinessDayUtils.formatEndTimeOfDay(effectiveMinutes)
                                )
                            } else {
                                strings.daytimeCutoffWarning
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.scheduleBusinessDayEndTime(0L, applyImmediately = true) { res ->
                                res.onSuccess {
                                    onShowMessage(
                                        strings.daytimeCutoffImmediateNote.format(
                                            BusinessDayUtils.formatEndTimeOfDay(0)
                                        )
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                        modifier = Modifier.testTag("business_day_fix_midnight_button")
                    ) {
                        Text(strings.fixToMidnightNowButton)
                    }
                }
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
            Surface(shape = MaterialTheme.shapes.extraLarge, color = KadaiTheme.colors.surfaceWhite) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    TimePicker(state = state)
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showPicker = false }) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                val mins = state.hour * 60 + state.minute
                                val applyImmediate = BusinessDayUtils.shouldApplyBusinessDayChangeImmediately(
                                    currentEffectiveMinutes = effectiveMinutes,
                                    newMinutes = mins
                                )
                                viewModel.scheduleBusinessDayEndTime(
                                    endMinutes = mins.toLong(),
                                    applyImmediately = applyImmediate
                                ) { res ->
                                    res.onSuccess {
                                        showPicker = false
                                        onShowMessage(
                                            if (applyImmediate) {
                                                strings.daytimeCutoffImmediateNote.format(
                                                    BusinessDayUtils.formatEndTimeOfDay(mins)
                                                )
                                            } else {
                                                strings.bizDayNextDayNote
                                            }
                                        )
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf)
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
internal fun BackupSettingsPane(
    snapshot: RestaurantSnapshot,
    isOnline: Boolean,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = Firebase.auth.currentUser
    val accountEmail = remember(currentUser?.uid, snapshot.profile?.userId) {
        currentUser?.email.orEmpty().ifBlank {
            if (AuthEnvironmentGuard.isCurrentBuildSandboxEnabled() &&
                snapshot.profile?.userId == AuthEnvironmentGuard.PREVIEW_SANDBOX_UID
            ) {
                AuthEnvironmentGuard.PREVIEW_SANDBOX_EMAIL
            } else {
                ""
            }
        }
    }
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val hasPendingWrites by viewModel.hasPendingWrites.collectAsStateWithLifecycle()
    val combos by viewModel.combos.collectAsStateWithLifecycle()
    val dietaryByItemId by viewModel.dietaryByItemId.collectAsStateWithLifecycle()
    val tableManagementEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
    val quickPayNowEnabled by viewModel.quickPayNowEnabled.collectAsStateWithLifecycle()
    val combosEnabled by viewModel.combosEnabled.collectAsStateWithLifecycle()
    val dietaryBadgesEnabled by viewModel.dietaryBadgesEnabled.collectAsStateWithLifecycle()
    val billAdjustMode by viewModel.billAdjustmentMode.collectAsStateWithLifecycle()
    val currentBizDate by viewModel.currentBusinessDate.collectAsStateWithLifecycle()

    var isVerifying by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var isParsingBackup by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var pendingRestorePlan by remember { mutableStateOf<StoreBackupPlan?>(null) }
    var statusError by remember { mutableStateOf<String?>(null) }

    val buildBackupJsonSuspend: suspend () -> String = {
        val prefs = StoreBackupPreferences(
            tableManagementEnabled = tableManagementEnabled,
            quickPayNowEnabled = quickPayNowEnabled,
            combosEnabled = combosEnabled,
            dietaryBadgesEnabled = dietaryBadgesEnabled,
            billAdjustmentMode = billAdjustMode.name
        )
        withContext(Dispatchers.Default) {
            StoreBackupCodec.encode(
                profile = snapshot.profile,
                categories = snapshot.categories,
                menuItems = snapshot.items,
                tables = snapshot.tables,
                combos = combos,
                dietaryByItemId = dietaryByItemId,
                orders = snapshot.orders,
                preferences = prefs,
                appVersionName = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE,
                exportedBusinessDate = currentBizDate
            )
        }
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isExporting = true
        statusError = null
        scope.launch {
            try {
                val json = buildBackupJsonSuspend()
                val writeRes = withContext(Dispatchers.IO) {
                    ExportFileUtils.writeTextToUri(context, uri, json)
                }
                writeRes.onSuccess { onShowMessage(strings.backupSavedMsg) }
                writeRes.onFailure { statusError = it.localizedMessage ?: "Failed to save backup file." }
            } catch (e: Exception) {
                statusError = e.localizedMessage ?: "Failed to create backup."
            } finally {
                isExporting = false
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isParsingBackup = true
        statusError = null
        scope.launch {
            try {
                val readRes = withContext(Dispatchers.IO) {
                    ExportFileUtils.readTextFromUri(context, uri)
                }
                val rawJson = readRes.getOrElse { err ->
                    statusError = err.localizedMessage ?: "Unable to read backup file."
                    return@launch
                }
                val planRes = withContext(Dispatchers.Default) {
                    StoreBackupCodec.decode(rawJson, fallbackBusinessDate = currentBizDate).map { payload ->
                        StoreBackupCodec.planRestore(
                            payload = payload,
                            existingCategories = snapshot.categories,
                            existingItems = snapshot.items,
                            existingTables = snapshot.tables,
                            existingCombos = combos,
                            existingDietaryByItemId = dietaryByItemId,
                            existingOrders = snapshot.orders
                        )
                    }
                }
                planRes.onSuccess { plan ->
                    pendingRestorePlan = plan
                }.onFailure { err ->
                    statusError = err.localizedMessage ?: "Invalid backup file."
                }
            } finally {
                isParsingBackup = false
            }
        }
    }

    val busy = isExporting || isParsingBackup || isRestoring

    val floatingBottomInset = LocalFloatingBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp + floatingBottomInset),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val syncingNow = isCloudSyncing || isVerifying
                val allSynced = isOnline && !hasPendingWrites && !syncingNow
                val badgeIcon = when {
                    allSynced -> AppIcons.CloudDone
                    isOnline -> AppIcons.Sync
                    else -> AppIcons.CloudOff
                }
                val badgeText = when {
                    allSynced -> strings.syncedStatusLabel
                    isOnline -> strings.syncingChangesLabel
                    else -> strings.pendingSyncStatusLabel
                }
                Surface(
                    color = if (allSynced) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.turmericSoft,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = if (allSynced) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (allSynced) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffee
                        )
                    }
                }

                Text(
                    text = strings.cloudBackupActiveMsg,
                    style = MaterialTheme.typography.bodyLarge,
                    color = KadaiTheme.colors.filterCoffee
                )
                if (accountEmail.isNotBlank()) {
                    Text(
                        text = accountEmail,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KadaiTheme.colors.bananaLeaf
                    )
                }
                HorizontalDivider(color = KadaiTheme.colors.steel)
                Text(
                    text = strings.backupStatsSummary.format(
                        snapshot.categories.size,
                        snapshot.items.size,
                        snapshot.tables.size,
                        snapshot.orders.size
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadaiTheme.colors.filterCoffeeMuted
                )
                Text(
                    text = strings.settingsLocalBackupNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = KadaiTheme.colors.filterCoffeeMuted
                )
            }
        }

        if (statusError != null) {
            Text(statusError.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodyMedium)
        }

        Button(
            enabled = !isVerifying && !isCloudSyncing && !isRestoring,
            onClick = {
                isVerifying = true
                statusError = null
                viewModel.verifyCloudSync { res ->
                    isVerifying = false
                    res.onSuccess { onShowMessage(strings.syncVerifiedMsg) }
                    res.onFailure { statusError = it.localizedMessage ?: "Sync check failed" }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("verify_cloud_backup_button")
        ) {
            Icon(AppIcons.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.verifySyncButton,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        OutlinedButton(
            enabled = !busy,
            onClick = {
                statusError = null
                val suggestedName = StoreBackupCodec.buildBackupFileName(
                    restaurantName = snapshot.profile?.restaurantName.orEmpty(),
                    businessDate = currentBizDate
                )
                saveBackupLauncher.launch(suggestedName)
            },
            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.45f)),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("save_json_backup_button")
        ) {
            Icon(AppIcons.ArrowDownward, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.saveBackupFileButton,
                style = MaterialTheme.typography.labelLarge,
                color = KadaiTheme.colors.bananaLeaf,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        OutlinedButton(
            enabled = !busy,
            onClick = {
                if (busy) return@OutlinedButton
                isExporting = true
                statusError = null
                scope.launch {
                    try {
                        val fileName = StoreBackupCodec.buildBackupFileName(
                            restaurantName = snapshot.profile?.restaurantName.orEmpty(),
                            businessDate = currentBizDate
                        )
                        val json = buildBackupJsonSuspend()
                        val uri = withContext(Dispatchers.IO) {
                            ExportFileUtils.writeExportFileToCache(context, fileName, json)
                        }
                        ExportFileUtils.shareExportFile(
                            context = context,
                            uri = uri,
                            mimeType = "application/json",
                            subject = "${snapshot.profile?.restaurantName?.ifBlank { "KadaiOrder" } ?: "KadaiOrder"} Backup ($currentBizDate)",
                            chooserTitle = strings.shareBackupFileButton
                        ).onFailure {
                            statusError = it.localizedMessage ?: "No app available to share backup file."
                        }
                    } catch (e: Exception) {
                        statusError = e.localizedMessage ?: "Failed to export backup file."
                    } finally {
                        isExporting = false
                    }
                }
            },
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("export_json_backup_button")
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.shareBackupFileButton,
                style = MaterialTheme.typography.labelLarge,
                color = KadaiTheme.colors.bananaLeaf,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        HorizontalDivider(color = KadaiTheme.colors.steel, modifier = Modifier.padding(vertical = 2.dp))

        OutlinedButton(
            enabled = !busy,
            onClick = {
                statusError = null
                openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("restore_json_backup_button")
        ) {
            Icon(AppIcons.ArrowUpward, contentDescription = null, tint = KadaiTheme.colors.filterCoffee, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = when {
                    isParsingBackup -> strings.readingBackupLabel
                    isRestoring -> strings.restoringBackupLabel
                    else -> strings.restoreBackupButton
                },
                style = MaterialTheme.typography.labelLarge,
                color = KadaiTheme.colors.filterCoffee,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    pendingRestorePlan?.let { plan ->
        val p = plan.preview
        AlertDialog(
            onDismissRequest = { if (!isRestoring) pendingRestorePlan = null },
            containerColor = KadaiTheme.colors.surfaceWhite,
            title = {
                Text(
                    text = strings.restorePreviewTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (p.restaurantName.isNotBlank() || p.exportedBusinessDate.isNotBlank()) {
                        val shop = p.restaurantName.ifBlank { "KadaiOrder" }
                        val date = if (p.exportedBusinessDate.isNotBlank()) {
                            BusinessDayUtils.formatDisplayDate(p.exportedBusinessDate)
                        } else {
                            "v${p.schemaVersion}"
                        }
                        Text(
                            text = strings.restorePreviewMeta.format(shop, date),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = KadaiTheme.colors.bananaLeaf
                        )
                    }
                    RestoreCountRow("Categories", p.categoriesToAdd, p.categoriesSkipped, strings)
                    RestoreCountRow("Items", p.itemsToAdd, p.itemsSkipped, strings)
                    RestoreCountRow("Tables", p.tablesToAdd, p.tablesSkipped, strings)
                    if (p.combosToAdd > 0 || p.combosSkipped > 0) {
                        RestoreCountRow("Combos", p.combosToAdd, p.combosSkipped, strings)
                    }
                    if (p.dietaryTagsToAdd > 0) {
                        RestoreCountRow("Dietary tags", p.dietaryTagsToAdd, 0, strings)
                    }
                    RestoreCountRow("Orders", p.ordersToAdd, p.ordersSkipped, strings)

                    if (p.skippedInvalidRecords > 0) {
                        Text(
                            text = strings.restorePreviewInvalidSkipped.format(p.skippedInvalidRecords),
                            style = MaterialTheme.typography.bodySmall,
                            color = KadaiTheme.colors.chilli
                        )
                    }
                    HorizontalDivider(color = KadaiTheme.colors.steel)
                    Text(
                        text = if (p.totalNewRecords == 0) {
                            strings.restorePreviewNothingNew
                        } else {
                            strings.restorePreviewSafeNote
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isRestoring,
                    onClick = { pendingRestorePlan = null }
                ) {
                    Text(
                        text = strings.cancel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = p.totalNewRecords > 0 && !isRestoring,
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("confirm_restore_backup_button"),
                    onClick = {
                        isRestoring = true
                        statusError = null
                        viewModel.restoreFromBackup(plan) { res ->
                            isRestoring = false
                            pendingRestorePlan = null
                            res.onSuccess { restored ->
                                onShowMessage(strings.restoreSuccessMsg.format(restored.totalRestored))
                            }.onFailure { err ->
                                statusError = err.localizedMessage ?: "Failed to restore backup."
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (isRestoring) strings.restoringBackupLabel else strings.restoreConfirmButton,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        )
    }
}

@Composable
private fun RestoreCountRow(
    label: String,
    toAdd: Int,
    skipped: Int,
    strings: UiStrings
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = KadaiTheme.colors.filterCoffee,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = if (skipped > 0) {
                strings.restorePreviewRowNewAndSkip.format(toAdd, skipped)
            } else {
                strings.restorePreviewRowNewOnly.format(toAdd)
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (toAdd > 0) FontWeight.SemiBold else FontWeight.Normal,
            color = if (toAdd > 0) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.filterCoffeeMuted
        )
    }
}
