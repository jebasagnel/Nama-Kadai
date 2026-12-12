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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Share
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.preferences.BillAdjustmentMode
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TurmericSoft
import com.example.util.BusinessDayUtils
import com.example.util.ImageEncodeResult
import com.example.util.ImageUtils
import com.example.util.QrCodeUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Composable
internal fun BillingAndBusinessDaySettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val billAdjustMode by viewModel.billAdjustmentMode.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PaymentsSettingsContent(
            snapshot = snapshot,
            strings = strings,
            viewModel = viewModel,
            onShowMessage = onShowMessage
        )

        HorizontalDivider(color = Steel)

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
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
                    color = FilterCoffee
                )
                Text(
                    text = strings.settingsDefaultAdjustModeSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = FilterCoffeeMuted
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = billAdjustMode == BillAdjustmentMode.AMOUNT,
                        onClick = { viewModel.setBillAdjustmentMode(BillAdjustmentMode.AMOUNT) },
                        label = {
                            Text(
                                text = strings.adjustDiscountRupeesChip,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BananaLeafSoft,
                            selectedLabelColor = BananaLeaf
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_default_adjust_amount")
                    )
                    FilterChip(
                        selected = billAdjustMode == BillAdjustmentMode.PERCENT,
                        onClick = { viewModel.setBillAdjustmentMode(BillAdjustmentMode.PERCENT) },
                        label = {
                            Text(
                                text = strings.adjustDiscountPercentChip,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BananaLeafSoft,
                            selectedLabelColor = BananaLeaf
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_default_adjust_percent")
                    )
                }
            }
        }

        HorizontalDivider(color = Steel)

        BusinessDaySettingsContent(
            snapshot = snapshot,
            strings = strings,
            viewModel = viewModel,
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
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
                bitmap = qrBitmap!!.asImageBitmap(),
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
internal fun LanguageSettingsPane(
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

@Composable
internal fun BusinessDaySettingsPane(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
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
        val isLaggingToday = remember(snapshot.profile, effectiveMinutes) {
            BusinessDayUtils.isTodayLaggingCalendarDate(snapshot.profile)
        }
        if (BusinessDayUtils.isDaytimeCutoffWarning(effectiveMinutes)) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = TurmericSoft,
                border = BorderStroke(1.dp, Chilli.copy(alpha = 0.35f)),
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
                            tint = Chilli,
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
                            color = FilterCoffee,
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
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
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
            Surface(shape = MaterialTheme.shapes.extraLarge, color = SurfaceWhite) {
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
    val accountEmail = remember(currentUser?.uid) { currentUser?.email.orEmpty() }
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val hasPendingWrites by viewModel.hasPendingWrites.collectAsStateWithLifecycle()
    var isVerifying by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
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
                    color = if (allSynced) BananaLeafSoft else TurmericSoft,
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
                            tint = if (allSynced) BananaLeaf else FilterCoffee,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (allSynced) BananaLeaf else FilterCoffee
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
                Text(
                    text = strings.settingsLocalBackupNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = FilterCoffeeMuted
                )
            }
        }

        if (statusError != null) {
            Text(statusError.orEmpty(), color = Chilli, style = MaterialTheme.typography.bodyMedium)
        }

        Button(
            enabled = !isVerifying && !isCloudSyncing,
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
            enabled = !isExporting,
            onClick = {
                if (isExporting) return@OutlinedButton
                isExporting = true
                statusError = null
                scope.launch {
                    try {
                        val backupJson = withContext(Dispatchers.Default) {
                            buildBackupJson(snapshot)
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "${snapshot.profile?.restaurantName ?: "KadaiOrder"} Backup")
                            putExtra(Intent.EXTRA_TEXT, backupJson)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, strings.settingsBackup))
                        }.onFailure {
                            statusError = it.localizedMessage
                        }
                    } finally {
                        isExporting = false
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("export_json_backup_button")
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, tint = BananaLeaf)
            Spacer(Modifier.width(8.dp))
            Text(strings.exportStoreBackup, color = BananaLeaf)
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
