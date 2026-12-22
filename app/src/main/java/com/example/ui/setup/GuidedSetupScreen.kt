package com.example.ui.setup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import com.example.ui.theme.AppIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.i18n.AppStrings
import com.example.security.PinSecurity
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.DietaryMark
import com.example.ui.components.ItemEditorDialog
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.PasscodeTextField
import com.example.ui.components.QuantityStepper
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import com.example.util.QrCodeUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun GuidedSetupScreen(
    snapshot: RestaurantSnapshot,
    defaultOwnerName: String,
    initialLanguage: AppLanguage,
    viewModel: MainViewModel
) {
    val profile = snapshot.profile
    var step by remember { mutableIntStateOf(1) }
    var selectedLanguage by remember(profile?.language) {
        mutableStateOf(profile?.appLanguage ?: initialLanguage)
    }
    val strings = AppStrings.get(selectedLanguage)
    val dietaryBadgesEnabled by viewModel.dietaryBadgesEnabled.collectAsStateWithLifecycle()

    var ownerName by remember(profile?.ownerName) {
        mutableStateOf(profile?.ownerName?.ifBlank { defaultOwnerName } ?: defaultOwnerName)
    }
    var restaurantName by remember(profile?.restaurantName) {
        mutableStateOf(profile?.restaurantName.orEmpty())
    }
    var mobileNumber by remember(profile?.mobileNumber) {
        mutableStateOf(profile?.mobileNumber.orEmpty())
    }
    var passcode by remember { mutableStateOf("") }
    var confirmPasscode by remember { mutableStateOf("") }
    var upiIdInput by remember(profile?.upiId) {
        mutableStateOf(profile?.upiId.orEmpty())
    }
    var endMinutes by remember(profile?.businessDayEndMinutes) {
        mutableIntStateOf((profile?.businessDayEndMinutes ?: 0L).toInt())
    }
    var showTimePicker by remember { mutableStateOf(false) }

    var catInput by remember { mutableStateOf("") }
    var catError by remember { mutableStateOf<String?>(null) }

    var showItemDialog by remember { mutableStateOf(false) }

    var tableNameInput by remember { mutableStateOf("") }
    var tableSeatsInput by remember { mutableIntStateOf(4) }
    var tableError by remember { mutableStateOf<String?>(null) }

    var isSaving by remember { mutableStateOf(false) }
    var stepError by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = step > 1) {
        step -= 1
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            containerColor = KadaiTheme.colors.kolamWhite,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = KadaiTheme.colors.bananaLeafHeader,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    if (step > 1) {
                        IconButton(onClick = { step -= 1 }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                    }
                },
                title = {
                    Text(
                        text = strings.setupTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (step in 3..5) {
                        TextButton(
                            onClick = { step += 1 },
                            modifier = Modifier.testTag("setup_skip_button")
                        ) {
                            Text(strings.skip, color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        val scope = rememberCoroutineScope()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = strings.setupStepOf.format(step),
                    style = MaterialTheme.typography.labelMedium,
                    color = KadaiTheme.colors.bananaLeaf,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { step / 6f },
                    color = KadaiTheme.colors.bananaLeaf,
                    trackColor = KadaiTheme.colors.steel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
                Spacer(Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (step) {
                        1 -> {
                            Text(
                                text = strings.setupLangTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Text(
                                text = strings.setupLangWhy,
                                style = MaterialTheme.typography.bodyLarge,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                            Spacer(Modifier.height(4.dp))
                            SetupLanguageCard(
                                title = "English",
                                subtitle = "New order · Take payment",
                                selected = selectedLanguage == AppLanguage.ENGLISH,
                                onClick = {
                                    selectedLanguage = AppLanguage.ENGLISH
                                    viewModel.setLocalLanguage(AppLanguage.ENGLISH)
                                },
                                testTag = "setup_lang_english"
                            )
                            SetupLanguageCard(
                                title = "தங்கிலீஷ்",
                                subtitle = "நியூ ஆர்டர் · டேக் பேமெண்ட்",
                                selected = selectedLanguage == AppLanguage.TANGLISH,
                                onClick = {
                                    selectedLanguage = AppLanguage.TANGLISH
                                    viewModel.setLocalLanguage(AppLanguage.TANGLISH)
                                },
                                testTag = "setup_lang_tanglish"
                            )
                            SetupLanguageCard(
                                title = "हिंग्लिश",
                                subtitle = "न्यू ऑर्डर · टेक पेमेंट",
                                selected = selectedLanguage == AppLanguage.HINGLISH,
                                onClick = {
                                    selectedLanguage = AppLanguage.HINGLISH
                                    viewModel.setLocalLanguage(AppLanguage.HINGLISH)
                                },
                                testTag = "setup_lang_hinglish"
                            )
                        }

                        2 -> {
                            Text(
                                text = strings.setupBizDayTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Text(
                                text = strings.setupBizDayWhy,
                                style = MaterialTheme.typography.bodyLarge,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = KadaiTheme.colors.surfaceWhite,
                                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showTimePicker = true }
                                    .testTag("setup_biz_day_picker")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = strings.businessDayEndsAt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KadaiTheme.colors.filterCoffeeMuted
                                        )
                                        Text(
                                            text = BusinessDayUtils.formatEndTimeOfDay(endMinutes),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = KadaiTheme.colors.bananaLeaf
                                        )
                                    }
                                    Icon(AppIcons.Schedule, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf)
                                }
                            }
                            if (BusinessDayUtils.isDaytimeCutoffWarning(endMinutes)) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = KadaiTheme.colors.turmericSoft,
                                    border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_biz_day_warning")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.ErrorOutline,
                                                contentDescription = null,
                                                tint = KadaiTheme.colors.chilli,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = strings.daytimeCutoffWarning,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = KadaiTheme.colors.filterCoffee,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { endMinutes = 0 },
                                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                                            modifier = Modifier.testTag("setup_biz_day_reset_midnight")
                                        ) {
                                            Text(strings.fixToMidnightNowButton, color = KadaiTheme.colors.bananaLeaf)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.setupAccountTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Text(
                                text = strings.setupAccountWhy,
                                style = MaterialTheme.typography.bodyMedium,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                            val ownerFocusReq = remember { BringIntoViewRequester() }
                            val restFocusReq = remember { BringIntoViewRequester() }
                            val mobileFocusReq = remember { BringIntoViewRequester() }
                            val upiFocusReq = remember { BringIntoViewRequester() }

                            OutlinedTextField(
                                value = ownerName,
                                onValueChange = { if (it.length <= 60) ownerName = it },
                                label = { Text(strings.ownerNameLabel) },
                                placeholder = { Text(strings.ownerNameExample, color = KadaiTheme.colors.filterCoffeeMuted) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(ownerFocusReq)
                                    .onFocusEvent { if (it.isFocused) scope.launch { ownerFocusReq.bringIntoView() } }
                                    .testTag("setup_owner_name")
                            )
                            OutlinedTextField(
                                value = restaurantName,
                                onValueChange = { if (it.length <= 80) restaurantName = it },
                                label = { Text(strings.restaurantNameLabel) },
                                placeholder = { Text(strings.restaurantNameExample, color = KadaiTheme.colors.filterCoffeeMuted) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(restFocusReq)
                                    .onFocusEvent { if (it.isFocused) scope.launch { restFocusReq.bringIntoView() } }
                                    .testTag("setup_restaurant_name")
                            )
                            OutlinedTextField(
                                value = mobileNumber,
                                onValueChange = { input ->
                                    if (input.length <= 10 && input.all { it.isDigit() }) mobileNumber = input
                                },
                                label = { Text(strings.mobileNumberLabel) },
                                placeholder = { Text(strings.mobileNumberExample, color = KadaiTheme.colors.filterCoffeeMuted) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(mobileFocusReq)
                                    .onFocusEvent { if (it.isFocused) scope.launch { mobileFocusReq.bringIntoView() } }
                                    .testTag("setup_mobile_number")
                            )
                            OutlinedTextField(
                                value = upiIdInput,
                                onValueChange = { if (it.length <= 100) upiIdInput = it },
                                label = { Text(strings.upiIdLabel) },
                                placeholder = { Text(strings.upiIdPlaceholder, color = KadaiTheme.colors.filterCoffeeMuted) },
                                supportingText = { Text(strings.upiIdHelperText) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(upiFocusReq)
                                    .onFocusEvent { if (it.isFocused) scope.launch { upiFocusReq.bringIntoView() } }
                                    .testTag("setup_upi_id")
                            )
                            if (profile?.settingsPinHash.isNullOrBlank()) {
                                PasscodeTextField(
                                    value = passcode,
                                    onValueChange = { passcode = it },
                                    label = strings.settingsPasscodeLabel,
                                    strings = strings,
                                    supportingText = { Text(strings.settingsPasscodeHint) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_passcode")
                                )
                                PasscodeTextField(
                                    value = confirmPasscode,
                                    onValueChange = { confirmPasscode = it },
                                    label = strings.setupConfirmPasscodeLabel,
                                    strings = strings,
                                    isError = confirmPasscode.isNotEmpty() && passcode != confirmPasscode,
                                    supportingText = {
                                        if (confirmPasscode.isNotEmpty() && passcode != confirmPasscode) {
                                            Text(strings.errPasscodeMismatch, color = KadaiTheme.colors.chilli)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_confirm_passcode")
                                )
                            }
                        }

                        3 -> {
                            Text(
                                text = strings.setupCategoriesTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Text(
                                text = strings.setupCategoriesWhy,
                                style = MaterialTheme.typography.bodyLarge,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = catInput,
                                    onValueChange = {
                                        if (it.length <= 40) catInput = it
                                        catError = null
                                    },
                                    label = { Text(strings.categoryNameLabel) },
                                    placeholder = { Text(strings.categoryExample, color = KadaiTheme.colors.filterCoffeeMuted) },
                                    singleLine = true,
                                    isError = catError != null,
                                    supportingText = { if (catError != null) Text(catError.orEmpty(), color = KadaiTheme.colors.chilli) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("setup_category_input")
                                )
                                Button(
                                    onClick = {
                                        val trimmed = catInput.trim()
                                        when {
                                            trimmed.isEmpty() -> catError = strings.errCategoryEmpty
                                            snapshot.categories.any { it.name.equals(trimmed, ignoreCase = true) } ->
                                                catError = strings.errCategoryDuplicate
                                            else -> {
                                                viewModel.addCategory(trimmed, snapshot.categories.size.toLong()) { res ->
                                                    res.onSuccess { catInput = "" }
                                                    res.onFailure { catError = it.localizedMessage }
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .height(52.dp)
                                        .testTag("setup_add_category_button")
                                ) {
                                    Text(strings.add)
                                }
                            }
                            snapshot.categories.forEach { cat ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = KadaiTheme.colors.surfaceWhite,
                                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat.name, style = MaterialTheme.typography.titleMedium, color = KadaiTheme.colors.filterCoffee)
                                        IconButton(
                                            onClick = {
                                                val hasItems = snapshot.items.any { it.categoryId == cat.id }
                                                if (hasItems) {
                                                    catError = strings.moveOrDeleteItemsFirst
                                                } else {
                                                    viewModel.deleteCategory(cat.id) {}
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = strings.remove, tint = KadaiTheme.colors.chilli)
                                        }
                                    }
                                }
                            }
                        }

                        4 -> {
                            Text(
                                text = strings.setupItemsTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Text(
                                text = strings.setupItemsWhy,
                                style = MaterialTheme.typography.bodyLarge,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                            Button(
                                onClick = { showItemDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("setup_add_item_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.addItem)
                            }
                            snapshot.items.forEach { item ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = KadaiTheme.colors.surfaceWhite,
                                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ItemThumbnail(item.name, item.photoBase64, size = 48.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (dietaryBadgesEnabled) {
                                                    DietaryMark(
                                                        isVeg = item.isVeg,
                                                        size = 14.dp,
                                                        modifier = Modifier.padding(top = 3.dp)
                                                    )
                                                }
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
                                            Text(
                                                BusinessDayUtils.formatRupees(item.pricePaise),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = KadaiTheme.colors.bananaLeaf
                                            )
                                        }
                                        IconButton(onClick = { viewModel.archiveItem(item.id) {} }) {
                                            Icon(Icons.Rounded.Close, contentDescription = strings.remove, tint = KadaiTheme.colors.chilli)
                                        }
                                    }
                                }
                            }
                        }

                        5 -> {
                            Text(
                                text = strings.setupTablesTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Text(
                                text = strings.setupTablesWhy,
                                style = MaterialTheme.typography.bodyLarge,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                            OutlinedTextField(
                                value = tableNameInput,
                                onValueChange = {
                                    if (it.length <= 20) tableNameInput = it
                                    tableError = null
                                },
                                label = { Text(strings.tableNameLabel) },
                                placeholder = { Text(strings.tableExample, color = KadaiTheme.colors.filterCoffeeMuted) },
                                singleLine = true,
                                isError = tableError != null,
                                supportingText = { if (tableError != null) Text(tableError.orEmpty(), color = KadaiTheme.colors.chilli) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_table_name_input")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.seatsLabel, style = MaterialTheme.typography.titleMedium)
                                QuantityStepper(
                                    quantity = tableSeatsInput,
                                    onDecrement = { if (tableSeatsInput > 1) tableSeatsInput -= 1 },
                                    onIncrement = { if (tableSeatsInput < 20) tableSeatsInput += 1 },
                                    canDecrement = tableSeatsInput > 1,
                                    canIncrement = tableSeatsInput < 20,
                                    testTagPrefix = "setup_table_seats"
                                )
                            }
                            Button(
                                onClick = {
                                    val trimmed = tableNameInput.trim()
                                    when {
                                        trimmed.isEmpty() -> tableError = strings.errTableName
                                        snapshot.tables.any { it.name.equals(trimmed, ignoreCase = true) } ->
                                            tableError = strings.errTableDuplicate
                                        else -> {
                                            viewModel.saveTable(null, trimmed, tableSeatsInput.toLong()) { res ->
                                                res.onSuccess { tableNameInput = "" }
                                                res.onFailure { tableError = it.localizedMessage }
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("setup_add_table_button")
                            ) {
                                Text(strings.addTable)
                            }
                            snapshot.tables.forEach { table ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = KadaiTheme.colors.surfaceWhite,
                                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${table.name} · ${table.totalSeats} ${strings.seatsLabel}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        IconButton(onClick = { viewModel.deleteTable(table.id) {} }) {
                                            Icon(Icons.Rounded.Close, contentDescription = strings.remove, tint = KadaiTheme.colors.chilli)
                                        }
                                    }
                                }
                            }
                        }

                        6 -> {
                            Text(
                                text = strings.setupReviewTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.filterCoffee
                            )
                            Text(
                                text = strings.setupReviewWhy,
                                style = MaterialTheme.typography.bodyLarge,
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = KadaiTheme.colors.surfaceWhite,
                                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ReviewLine(strings.restaurantNameLabel, restaurantName.ifBlank { profile?.restaurantName.orEmpty() })
                                    ReviewLine(strings.businessDayEndsAt, BusinessDayUtils.formatEndTimeOfDay(endMinutes))
                                    ReviewLine(strings.categoriesCountLabel, snapshot.categories.size.toString())
                                    ReviewLine(strings.itemsCountLabel, snapshot.items.size.toString())
                                    ReviewLine(strings.tablesCountLabel, snapshot.tables.size.toString())
                                }
                            }
                        }
                    }

                    if (stepError != null) {
                        Text(stepError.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = { step -= 1 },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text(strings.back)
                        }
                    }
                    Button(
                        onClick = {
                            stepError = null
                            when (step) {
                                1 -> {
                                    viewModel.saveLanguage(profile, selectedLanguage) {
                                        step = 2
                                    }
                                }
                                2 -> {
                                    val trimmedOwner = ownerName.trim()
                                    val trimmedRest = restaurantName.trim()
                                    val trimmedMob = mobileNumber.trim()
                                    val trimmedUpi = upiIdInput.trim()
                                    val needsPin = profile?.settingsPinHash.isNullOrBlank()
                                    val pinTrimmed = passcode.trim()
                                    when {
                                        trimmedOwner.length !in 2..60 -> stepError = strings.errOwnerName
                                        trimmedRest.length !in 2..80 -> stepError = strings.errRestaurantName
                                        !Regex("^[6-9][0-9]{9}$").matches(trimmedMob) -> stepError = strings.errMobileNumber
                                        trimmedUpi.isNotEmpty() && !QrCodeUtils.isValidUpiId(trimmedUpi) ->
                                            stepError = strings.errUpiIdInvalid
                                        needsPin && !PinSecurity.isValidPinFormat(passcode) ->
                                            stepError = strings.errPasscodeRule
                                        needsPin && passcode != confirmPasscode ->
                                            stepError = strings.errPasscodeMismatch
                                        else -> {
                                            isSaving = true
                                            val hash = if (pinTrimmed.isNotEmpty()) PinSecurity.hashPin(pinTrimmed) else ""
                                            viewModel.saveAccountAndSetupProfile(
                                                existing = profile,
                                                ownerName = trimmedOwner,
                                                restaurantName = trimmedRest,
                                                mobileNumber = trimmedMob,
                                                language = selectedLanguage,
                                                businessDayEndMinutes = endMinutes.toLong(),
                                                settingsPinHash = hash,
                                                setupCompleted = false,
                                                upiId = trimmedUpi
                                            ) { res ->
                                                isSaving = false
                                                res.onSuccess { step = 3 }
                                                res.onFailure { stepError = it.localizedMessage }
                                            }
                                        }
                                    }
                                }
                                in 3..5 -> step += 1
                                6 -> {
                                    isSaving = true
                                    viewModel.finishGuidedSetup(profile, ownerName, selectedLanguage) { res ->
                                        isSaving = false
                                        res.onFailure { stepError = it.localizedMessage }
                                    }
                                }
                            }
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                        modifier = Modifier
                            .weight(2f)
                            .height(52.dp)
                            .testTag("setup_next_button")
                    ) {
                        Text(if (step == 6) strings.finish else strings.next)
                    }
                }
            }
        }
    }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = endMinutes / 60,
            initialMinute = endMinutes % 60,
            is24Hour = false
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = KadaiTheme.colors.surfaceWhite
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = state)
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(onClick = { showTimePicker = false }) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                endMinutes = state.hour * 60 + state.minute
                                showTimePicker = false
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

    if (showItemDialog) {
        ItemEditorDialog(
            existingItem = null,
            categories = snapshot.categories,
            allItems = snapshot.items,
            strings = strings,
            showDietarySelector = dietaryBadgesEnabled,
            onAddInlineCategory = { name, onCreated ->
                viewModel.addCategory(name, snapshot.categories.size.toLong()) { res ->
                    res.onSuccess { onCreated(it) }
                }
            },
            onDismiss = { showItemDialog = false },
            onSave = { name, pricePaise, categoryId, active, photoBase64, dietaryType ->
                viewModel.saveItem(null, categoryId, name, pricePaise, active, photoBase64, dietaryType) { res ->
                    res.onSuccess { showItemDialog = false }
                }
            }
        )
    }
}

@Composable
private fun SetupLanguageCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) KadaiTheme.colors.bananaLeafSoft else KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = KadaiTheme.colors.filterCoffee)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KadaiTheme.colors.filterCoffeeMuted)
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = KadaiTheme.colors.bananaLeaf)
            }
        }
    }
}

@Composable
private fun ReviewLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = KadaiTheme.colors.filterCoffeeMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = KadaiTheme.colors.filterCoffee)
    }
}
