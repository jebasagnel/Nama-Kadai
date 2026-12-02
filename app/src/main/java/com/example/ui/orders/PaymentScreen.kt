package com.example.ui.orders

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.ChilliSoft
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.KolamWhite
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.util.BusinessDayUtils
import com.example.util.ImageEncodeResult
import com.example.util.ImageUtils
import com.example.util.QrCodeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PaymentScreen(
    order: RestaurantOrder,
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onDoneToHome: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var amountReceivedText by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var paymentDone by remember { mutableStateOf(false) }

    val savedUpiId = snapshot.profile?.upiId.orEmpty().trim()
    var quickUpiInput by remember(savedUpiId) { mutableStateOf(savedUpiId) }
    var upiInputError by remember { mutableStateOf<String?>(null) }
    var isEditingUpi by remember { mutableStateOf(false) }
    var useBackupQrImage by remember { mutableStateOf(false) }
    val paymentContext = LocalContext.current

    val backupQrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                errorMsg = null
                when (val result = ImageUtils.processQrImage(paymentContext, uri)) {
                    is ImageEncodeResult.Success -> {
                        viewModel.updateUpiQr(result.base64) { res ->
                            res.onFailure { errorMsg = it.localizedMessage }
                        }
                    }
                    ImageEncodeResult.TooLarge -> errorMsg = strings.errImageTooLarge
                    ImageEncodeResult.InvalidImage -> errorMsg = strings.errImageInvalid
                }
            }
        }
    }

    val cashBringIntoView = remember { BringIntoViewRequester() }
    val upiBringIntoView = remember { BringIntoViewRequester() }

    val receivedPaise = if (amountReceivedText.isBlank()) {
        order.totalPaise
    } else {
        BusinessDayUtils.parseRupeesToPaise(amountReceivedText) ?: -1L
    }
    val cashValid = selectedMethod != PaymentMethod.CASH || receivedPaise >= order.totalPaise
    val changePaise = if (selectedMethod == PaymentMethod.CASH && receivedPaise > order.totalPaise) {
        receivedPaise - order.totalPaise
    } else {
        0L
    }

    BackHandler(enabled = !paymentDone, onBack = onBack)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            containerColor = KolamWhite,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BananaLeaf,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                navigationIcon = {
                    if (!paymentDone) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                    }
                },
                title = { Text(strings.paymentTitle, fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            if (paymentDone) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, Steel),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = BananaLeaf,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = strings.paymentRecorded,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = FilterCoffee,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = BusinessDayUtils.formatRupees(order.totalPaise),
                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                            color = BananaLeaf
                        )
                        Button(
                            onClick = onDoneToHome,
                            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("payment_done_button")
                        ) {
                            Text(strings.done, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 540.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, Steel),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val orderTitle = if (order.typeEnum == OrderType.TAKEAWAY) order.takeawayCode else order.tableName
                            Text(orderTitle, style = MaterialTheme.typography.titleMedium, color = FilterCoffeeMuted)
                            Text(
                                text = BusinessDayUtils.formatRupees(order.totalPaise),
                                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = FilterCoffee
                            )
                            Text(
                                text = strings.itemsCountShort.format(order.totalItemsCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = FilterCoffeeMuted
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = selectedMethod == PaymentMethod.CASH,
                            onClick = { selectedMethod = PaymentMethod.CASH },
                            leadingIcon = { Icon(AppIcons.Payments, contentDescription = null) },
                            label = { Text(strings.cashLabel, style = MaterialTheme.typography.titleMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BananaLeafSoft,
                                selectedLabelColor = BananaLeaf
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pay_method_cash")
                        )
                        FilterChip(
                            selected = selectedMethod == PaymentMethod.UPI,
                            onClick = { selectedMethod = PaymentMethod.UPI },
                            leadingIcon = { Icon(AppIcons.QrCode2, contentDescription = null) },
                            label = { Text(strings.upiLabel, style = MaterialTheme.typography.titleMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BananaLeafSoft,
                                selectedLabelColor = BananaLeaf
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pay_method_upi")
                        )
                    }

                    if (selectedMethod == PaymentMethod.CASH) {
                        OutlinedTextField(
                            value = amountReceivedText,
                            onValueChange = { input ->
                                if (input.length <= 9 && input.all { it.isDigit() || it == '.' }) {
                                    amountReceivedText = input
                                }
                            },
                            label = { Text(strings.amountReceivedOptional) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = amountReceivedText.isNotBlank() && !cashValid,
                            supportingText = {
                                if (amountReceivedText.isNotBlank() && !cashValid) {
                                    Text(strings.amountLessError, color = Chilli)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(cashBringIntoView)
                                .onFocusEvent { state ->
                                    if (state.isFocused) {
                                        scope.launch { cashBringIntoView.bringIntoView() }
                                    }
                                }
                                .testTag("cash_amount_received_input")
                        )

                        if (cashValid && amountReceivedText.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = BananaLeafSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.changeToReturn, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = BusinessDayUtils.formatRupees(changePaise),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = BananaLeaf
                                    )
                                }
                            }
                        }
                    } else {
                        val orderTitle = if (order.typeEnum == OrderType.TAKEAWAY) order.takeawayCode else order.tableName
                        val merchantName = snapshot.profile?.restaurantName.orEmpty()
                        val hasValidDynamicUpi = remember(savedUpiId) { QrCodeUtils.isValidUpiId(savedUpiId) }

                        val dynamicQrBitmap by produceState<Bitmap?>(
                            initialValue = null,
                            savedUpiId,
                            order.totalPaise,
                            order.id,
                            merchantName
                        ) {
                            value = if (hasValidDynamicUpi) {
                                withContext(Dispatchers.Default) {
                                    val upiUri = QrCodeUtils.buildUpiPaymentUri(
                                        upiId = savedUpiId,
                                        merchantName = merchantName,
                                        totalPaise = order.totalPaise,
                                        orderNote = orderTitle
                                    )
                                    QrCodeUtils.generateQrBitmap(upiUri, 512)
                                }
                            } else {
                                null
                            }
                        }

                        val uploadedQrBase64 = snapshot.profile?.upiQrBase64.orEmpty()
                        val uploadedQrBitmap by produceState<Bitmap?>(
                            initialValue = ImageUtils.getCachedBitmapIfPresent(uploadedQrBase64),
                            uploadedQrBase64
                        ) {
                            value = if (uploadedQrBase64.isBlank()) {
                                null
                            } else {
                                ImageUtils.decodeCachedBitmapAsync(uploadedQrBase64)
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Steel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FilterChip(
                                        selected = !useBackupQrImage,
                                        onClick = { useBackupQrImage = false },
                                        label = {
                                            Text(
                                                text = strings.generatedQrToggle,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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
                                            .testTag("upi_toggle_generated_qr")
                                    )
                                    FilterChip(
                                        selected = useBackupQrImage,
                                        onClick = { useBackupQrImage = true },
                                        label = {
                                            Text(
                                                text = strings.backupQrImageToggle,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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
                                            .testTag("upi_toggle_backup_qr")
                                    )
                                }

                                if (useBackupQrImage) {
                                    if (uploadedQrBitmap != null) {
                                        Image(
                                            bitmap = uploadedQrBitmap!!.asImageBitmap(),
                                            contentDescription = strings.upiLabel,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(220.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .testTag("backup_upi_qr_image")
                                        )
                                    } else {
                                        Icon(
                                            imageVector = AppIcons.QrCode2,
                                            contentDescription = null,
                                            tint = BananaLeaf,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Text(
                                            text = strings.noBackupQrHint,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FilterCoffeeMuted,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            backupQrPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("pick_backup_qr_button")
                                    ) {
                                        Text(if (uploadedQrBitmap == null) strings.uploadQrButton else strings.replaceQrButton)
                                    }
                                } else if (dynamicQrBitmap != null && !isEditingUpi) {
                                    Image(
                                        bitmap = dynamicQrBitmap!!.asImageBitmap(),
                                        contentDescription = strings.upiLabel,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(220.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .testTag("dynamic_upi_qr_image")
                                    )
                                    Text(
                                        text = savedUpiId,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FilterCoffeeMuted
                                    )
                                    TextButton(onClick = { isEditingUpi = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.edit)
                                    }
                                } else {
                                    Icon(
                                        imageVector = AppIcons.QrCode2,
                                        contentDescription = null,
                                        tint = BananaLeaf,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = strings.enterUpiIdQuickPrompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FilterCoffeeMuted,
                                        textAlign = TextAlign.Center
                                    )
                                    OutlinedTextField(
                                        value = quickUpiInput,
                                        onValueChange = { if (it.length <= 100) quickUpiInput = it; upiInputError = null },
                                        label = { Text(strings.upiIdLabel) },
                                        placeholder = { Text(strings.upiIdPlaceholder) },
                                        singleLine = true,
                                        isError = upiInputError != null,
                                        supportingText = {
                                            if (upiInputError != null) Text(upiInputError.orEmpty(), color = Chilli)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bringIntoViewRequester(upiBringIntoView)
                                            .onFocusEvent { state ->
                                                if (state.isFocused) {
                                                    scope.launch { upiBringIntoView.bringIntoView() }
                                                }
                                            }
                                            .testTag("quick_upi_id_input")
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (isEditingUpi) {
                                            OutlinedButton(
                                                onClick = { isEditingUpi = false; upiInputError = null },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(strings.cancel)
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                val cleaned = quickUpiInput.trim()
                                                if (!QrCodeUtils.isValidUpiId(cleaned)) {
                                                    upiInputError = strings.errUpiIdInvalid
                                                } else {
                                                    viewModel.updateUpiId(cleaned) { res ->
                                                        res.onSuccess { isEditingUpi = false }
                                                        res.onFailure { upiInputError = it.localizedMessage }
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("save_quick_upi_button")
                                        ) {
                                            Text(strings.saveUpiIdButton)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (errorMsg != null) {
                        Surface(color = ChilliSoft, shape = RoundedCornerShape(10.dp)) {
                            Text(errorMsg.orEmpty(), color = Chilli, modifier = Modifier.padding(12.dp))
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    Button(
                        onClick = {
                            isSaving = true
                            errorMsg = null
                            viewModel.completePayment(
                                order = order,
                                method = selectedMethod,
                                amountReceivedPaise = if (selectedMethod == PaymentMethod.CASH) receivedPaise else order.totalPaise
                            ) { res ->
                                isSaving = false
                                res.onSuccess { paymentDone = true }
                                res.onFailure { errorMsg = it.localizedMessage }
                            }
                        },
                        enabled = cashValid && !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("payment_received_button")
                    ) {
                        Text(strings.paymentReceived, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
    }
}
