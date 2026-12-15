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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.ui.theme.Turmeric
import com.example.ui.theme.TurmericSoft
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.BillAdjustmentMode
import com.example.util.BillAdjustmentCalculator
import com.example.util.BillAdjustmentError
import com.example.util.BusinessDayUtils
import com.example.util.ImageEncodeResult
import com.example.util.ImageUtils
import com.example.util.QrCodeUtils
import com.example.util.SplitPaymentBreakdown
import com.example.util.SplitPaymentCalculator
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
    onDoneToHome: () -> Unit,
    isQuickCheckout: Boolean = false,
    onPaymentRecordedMessage: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var amountReceivedText by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var paymentDone by remember { mutableStateOf(false) }
    val hasQueuedUpdatePrompt by viewModel.hasQueuedUpdatePrompt.collectAsStateWithLifecycle()

    LaunchedEffect(isSaving) {
        viewModel.setPaymentSettling(isSaving)
    }
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.setPaymentSettling(false)
        }
    }

    val savedAdjustMode by viewModel.billAdjustmentMode.collectAsStateWithLifecycle()
    val originalTotalPaise = order.totalPaise
    var isEditingBillAmount by remember(order.id) { mutableStateOf(false) }
    var adjustState by remember(order.id, originalTotalPaise) {
        mutableStateOf(BillAdjustmentCalculator.initialState(originalTotalPaise, savedAdjustMode))
    }
    var completedAmountPaise by remember(order.id) { mutableLongStateOf(originalTotalPaise) }

    val isBillAmountValid = adjustState.isValid
    val effectiveTotalPaise = adjustState.effectiveTotalPaise
    val isBillAdjusted = adjustState.isAdjusted

    var splitUpiInput by remember(order.id) { mutableStateOf("") }
    var splitBreakdown by remember(order.id, originalTotalPaise) {
        mutableStateOf(
            SplitPaymentBreakdown(
                totalPaise = originalTotalPaise,
                upiPaise = 0L,
                cashPaise = originalTotalPaise
            )
        )
    }
    var completedCashPaise by remember(order.id) { mutableLongStateOf(0L) }
    var completedUpiPaise by remember(order.id) { mutableLongStateOf(0L) }

    LaunchedEffect(effectiveTotalPaise) {
        val (clampedText, nextBreakdown) = SplitPaymentCalculator.clampForTotalChange(
            totalPaise = effectiveTotalPaise,
            currentUpiInput = splitUpiInput
        )
        splitUpiInput = clampedText
        splitBreakdown = nextBreakdown
    }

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
        effectiveTotalPaise
    } else {
        BillAdjustmentCalculator.parseNonNegativeRupeesToPaise(amountReceivedText) ?: -1L
    }
    val cashValid = isBillAmountValid && (selectedMethod != PaymentMethod.CASH || receivedPaise >= effectiveTotalPaise)
    val canConfirmPayment = isBillAmountValid && cashValid && !isSaving
    val changePaise = if (isBillAmountValid && selectedMethod == PaymentMethod.CASH && receivedPaise > effectiveTotalPaise) {
        receivedPaise - effectiveTotalPaise
    } else {
        0L
    }

    var isNavigatingAway by remember(order.id, isQuickCheckout) { mutableStateOf(false) }

    val triggerBack: () -> Unit = {
        if (!isNavigatingAway && !isSaving) {
            isNavigatingAway = true
            onBack()
        }
    }
    val triggerDoneToHome: () -> Unit = {
        if (!isNavigatingAway) {
            isNavigatingAway = true
            onDoneToHome()
        }
    }

    BackHandler(enabled = !paymentDone, onBack = triggerBack)
    BackHandler(enabled = paymentDone, onBack = triggerDoneToHome)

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
                        IconButton(
                            onClick = triggerBack,
                            enabled = !isNavigatingAway && !isSaving
                        ) {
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
                            text = BusinessDayUtils.formatRupees(completedAmountPaise),
                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                            color = BananaLeaf
                        )
                        val splitReceiptText = SplitPaymentCalculator.formatSplitSummary(
                            upiPaise = completedUpiPaise,
                            cashPaise = completedCashPaise
                        )
                        if (splitReceiptText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BananaLeafSoft,
                                border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("payment_receipt_split_label")
                            ) {
                                Text(
                                    text = splitReceiptText,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = BananaLeaf,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Button(
                            onClick = triggerDoneToHome,
                            enabled = !isNavigatingAway,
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
                    if (hasQueuedUpdatePrompt) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = BananaLeafSoft,
                            border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_update_queued_notice")
                        ) {
                            Text(
                                text = strings.updateQueuedNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = FilterCoffee,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, if (isEditingBillAmount && !isBillAmountValid) Chilli else Steel),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val orderTitle = if (isQuickCheckout) {
                                order.customerName.ifBlank { strings.quickCheckoutLabel }
                            } else {
                                order.displayOrderTitle(
                                    dineInFallback = strings.dineInLabel,
                                    takeawayFallback = strings.takeawayLabel
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(orderTitle, style = MaterialTheme.typography.titleMedium, color = FilterCoffeeMuted)
                                if (isBillAdjusted) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = TurmericSoft,
                                        border = BorderStroke(1.dp, Turmeric)
                                    ) {
                                        Text(
                                            text = strings.adjustedBadgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = FilterCoffee,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isBillAmountValid) {
                                    BusinessDayUtils.formatRupees(effectiveTotalPaise)
                                } else {
                                    "₹ —"
                                },
                                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (isBillAmountValid) FilterCoffee else Chilli,
                                modifier = Modifier.testTag("payment_hero_total")
                            )
                            Text(
                                text = strings.itemsCountShort.format(order.totalItemsCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = FilterCoffeeMuted
                            )

                            if (isBillAdjusted || isEditingBillAmount) {
                                Text(
                                    text = strings.calculatedSubtotalLabel.format(
                                        BusinessDayUtils.formatRupees(originalTotalPaise)
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = FilterCoffeeMuted
                                )
                            }

                            if (isBillAdjusted && adjustState.discountPaise > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = BananaLeafSoft,
                                    modifier = Modifier.testTag("payment_discount_summary")
                                ) {
                                    Text(
                                        text = strings.discountSavedSummary.format(
                                            BusinessDayUtils.formatRupees(adjustState.discountPaise),
                                            adjustState.discountPercentDisplay
                                        ),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = BananaLeaf,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { isEditingBillAmount = !isEditingBillAmount },
                                    border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.6f)),
                                    modifier = Modifier.testTag("payment_edit_amount_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = BananaLeaf,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isEditingBillAmount) strings.done else strings.editAmountButton,
                                        color = BananaLeaf,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isBillAdjusted || !isBillAmountValid) {
                                    TextButton(
                                        onClick = {
                                            adjustState = BillAdjustmentCalculator.initialState(
                                                originalTotalPaise,
                                                adjustState.mode
                                            )
                                        },
                                        modifier = Modifier.testTag("payment_reset_amount_button")
                                    ) {
                                        Text(
                                            text = strings.resetAmountButton,
                                            color = Chilli,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (isEditingBillAmount) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        FilterChip(
                                            selected = adjustState.mode == BillAdjustmentMode.AMOUNT,
                                            onClick = {
                                                adjustState = BillAdjustmentCalculator.onModeChanged(
                                                    adjustState,
                                                    BillAdjustmentMode.AMOUNT
                                                )
                                                viewModel.setBillAdjustmentMode(BillAdjustmentMode.AMOUNT)
                                            },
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
                                                .testTag("payment_adjust_mode_amount")
                                        )
                                        FilterChip(
                                            selected = adjustState.mode == BillAdjustmentMode.PERCENT,
                                            onClick = {
                                                adjustState = BillAdjustmentCalculator.onModeChanged(
                                                    adjustState,
                                                    BillAdjustmentMode.PERCENT
                                                )
                                                viewModel.setBillAdjustmentMode(BillAdjustmentMode.PERCENT)
                                            },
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
                                                .testTag("payment_adjust_mode_percent")
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val discountFieldError = adjustState.error == BillAdjustmentError.INVALID_PERCENT ||
                                            adjustState.error == BillAdjustmentError.INVALID_DISCOUNT_AMOUNT ||
                                            adjustState.error == BillAdjustmentError.DISCOUNT_EXCEEDS_SUBTOTAL
                                        OutlinedTextField(
                                            value = adjustState.discountInput,
                                            onValueChange = { input ->
                                                adjustState = BillAdjustmentCalculator.onDiscountInputChanged(
                                                    subtotalPaise = originalTotalPaise,
                                                    mode = adjustState.mode,
                                                    rawInput = input
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (adjustState.mode == BillAdjustmentMode.PERCENT) {
                                                        strings.discountPercentLabel
                                                    } else {
                                                        strings.discountAmountLabel
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            suffix = {
                                                Text(if (adjustState.mode == BillAdjustmentMode.PERCENT) "%" else "₹")
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            isError = discountFieldError,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("payment_discount_input")
                                        )
                                        OutlinedTextField(
                                            value = adjustState.finalBillInput,
                                            onValueChange = { input ->
                                                adjustState = BillAdjustmentCalculator.onFinalBillInputChanged(
                                                    subtotalPaise = originalTotalPaise,
                                                    mode = adjustState.mode,
                                                    rawInput = input
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = strings.finalBillAmountLabel,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            prefix = { Text("₹") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            isError = adjustState.error == BillAdjustmentError.INVALID_FINAL_AMOUNT,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("payment_bill_amount_input")
                                        )
                                    }

                                    val errorLabel = when (adjustState.error) {
                                        BillAdjustmentError.INVALID_PERCENT -> strings.errDiscountPercentInvalid
                                        BillAdjustmentError.DISCOUNT_EXCEEDS_SUBTOTAL -> strings.errDiscountExceedsSubtotal
                                        BillAdjustmentError.INVALID_DISCOUNT_AMOUNT,
                                        BillAdjustmentError.INVALID_FINAL_AMOUNT -> strings.errBillAmountInvalid
                                        null -> null
                                    }
                                    if (errorLabel != null) {
                                        Text(
                                            text = errorLabel,
                                            color = Chilli,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("payment_adjust_error")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = selectedMethod == PaymentMethod.CASH,
                            onClick = { selectedMethod = PaymentMethod.CASH },
                            leadingIcon = {
                                Icon(
                                    AppIcons.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = strings.cashLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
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
                            leadingIcon = {
                                Icon(
                                    AppIcons.QrCode2,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = strings.upiLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BananaLeafSoft,
                                selectedLabelColor = BananaLeaf
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pay_method_upi")
                        )
                        FilterChip(
                            selected = selectedMethod == PaymentMethod.SPLIT,
                            onClick = { selectedMethod = PaymentMethod.SPLIT },
                            leadingIcon = {
                                Icon(
                                    AppIcons.CallSplit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = strings.splitLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BananaLeafSoft,
                                selectedLabelColor = BananaLeaf
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pay_method_split")
                        )
                    }

                    if (selectedMethod == PaymentMethod.SPLIT) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("split_payment_bar")
                        ) {
                            OutlinedTextField(
                                value = splitUpiInput,
                                onValueChange = { raw ->
                                    val (nextText, nextBreakdown) = SplitPaymentCalculator.evaluateInput(
                                        totalPaise = effectiveTotalPaise,
                                        rawUpiInput = raw
                                    )
                                    splitUpiInput = nextText
                                    splitBreakdown = nextBreakdown
                                },
                                label = {
                                    Text(
                                        text = strings.splitUpiAmountLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                prefix = { Text("₹") },
                                placeholder = { Text("0") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .bringIntoViewRequester(upiBringIntoView)
                                    .onFocusEvent { state ->
                                        if (state.isFocused) {
                                            scope.launch { upiBringIntoView.bringIntoView() }
                                        }
                                    }
                                    .testTag("split_upi_amount_input")
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BananaLeafSoft,
                                border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("split_cash_badge")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = strings.splitCashBadgeFormat.format(
                                            BusinessDayUtils.formatRupees(splitBreakdown.cashPaise)
                                        ),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = BananaLeaf,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (selectedMethod == PaymentMethod.CASH) {
                        OutlinedTextField(
                            value = amountReceivedText,
                            onValueChange = { input ->
                                if (input.length <= 10 && input.all { it.isDigit() || it == '.' }) {
                                    amountReceivedText = input
                                }
                            },
                            label = { Text(strings.amountReceivedOptional) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = amountReceivedText.isNotBlank() && isBillAmountValid && !cashValid,
                            supportingText = {
                                if (amountReceivedText.isNotBlank() && isBillAmountValid && !cashValid) {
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

                        if (isBillAmountValid && cashValid && amountReceivedText.isNotBlank()) {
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
                        val orderTitle = if (isQuickCheckout) {
                            order.customerName.ifBlank { strings.quickCheckoutLabel }
                        } else {
                            order.displayOrderTitle(
                                dineInFallback = strings.dineInLabel,
                                takeawayFallback = strings.takeawayLabel
                            )
                        }
                        val merchantName = snapshot.profile?.restaurantName.orEmpty()
                        val hasValidDynamicUpi = remember(savedUpiId) { QrCodeUtils.isValidUpiId(savedUpiId) }
                        val qrAmountPaise = if (selectedMethod == PaymentMethod.SPLIT) {
                            splitBreakdown.upiPaise
                        } else {
                            effectiveTotalPaise
                        }

                        val dynamicQrBitmap by produceState<Bitmap?>(
                            initialValue = null,
                            savedUpiId,
                            qrAmountPaise,
                            isBillAmountValid,
                            order.id,
                            merchantName
                        ) {
                            value = if (hasValidDynamicUpi && isBillAmountValid && qrAmountPaise > 0L) {
                                withContext(Dispatchers.Default) {
                                    val upiUri = QrCodeUtils.buildUpiPaymentUri(
                                        upiId = savedUpiId,
                                        merchantName = merchantName,
                                        totalPaise = qrAmountPaise,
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
                                } else if (isBillAmountValid && qrAmountPaise == 0L) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = BananaLeaf,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = if (selectedMethod == PaymentMethod.SPLIT && effectiveTotalPaise > 0L) {
                                            strings.splitEnterUpiHint
                                        } else {
                                            strings.zeroBillUpiNotice
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BananaLeaf,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("upi_zero_bill_notice")
                                    )
                                } else if (!isBillAmountValid && hasValidDynamicUpi && !isEditingUpi) {
                                    Icon(
                                        imageVector = AppIcons.QrCode2,
                                        contentDescription = null,
                                        tint = Chilli,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = strings.errBillAmountInvalid,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Chilli,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("upi_invalid_amount_hint")
                                    )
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
                            if (isSaving || paymentDone || !isBillAmountValid) return@Button
                            val finalBill = effectiveTotalPaise
                            val (resolvedMethod, resolvedCashRupees, resolvedUpiRupees) =
                                SplitPaymentCalculator.resolveForMethod(
                                    method = selectedMethod,
                                    totalPaise = finalBill,
                                    splitBreakdown = splitBreakdown
                                )
                            val finalReceived = if (resolvedMethod == PaymentMethod.CASH && selectedMethod == PaymentMethod.CASH) {
                                receivedPaise
                            } else {
                                finalBill
                            }
                            completedAmountPaise = finalBill
                            completedCashPaise = if (resolvedMethod == PaymentMethod.SPLIT) splitBreakdown.cashPaise else 0L
                            completedUpiPaise = if (resolvedMethod == PaymentMethod.SPLIT) splitBreakdown.upiPaise else 0L
                            isSaving = true
                            errorMsg = null
                            val onSettlementSuccess: () -> Unit = {
                                val splitReceiptText = if (resolvedMethod == PaymentMethod.SPLIT) {
                                    SplitPaymentCalculator.formatSplitSummary(
                                        upiPaise = splitBreakdown.upiPaise,
                                        cashPaise = splitBreakdown.cashPaise
                                    )
                                } else {
                                    ""
                                }
                                val msg = if (splitReceiptText.isNotBlank()) {
                                    "${strings.paymentRecorded} · ${BusinessDayUtils.formatRupees(finalBill)} ($splitReceiptText)"
                                } else {
                                    "${strings.paymentRecorded} · ${BusinessDayUtils.formatRupees(finalBill)}"
                                }
                                onPaymentRecordedMessage(msg)
                                isSaving = false
                                triggerDoneToHome()
                            }
                            if (isQuickCheckout) {
                                viewModel.completeQuickCheckoutPayment(
                                    snapshot = snapshot,
                                    lines = order.lines,
                                    customerName = order.customerName,
                                    finalTotalPaise = finalBill,
                                    method = resolvedMethod,
                                    amountReceivedPaise = finalReceived,
                                    cashAmount = resolvedCashRupees,
                                    upiAmount = resolvedUpiRupees
                                ) { res ->
                                    res.onSuccess { onSettlementSuccess() }
                                    res.onFailure {
                                        isSaving = false
                                        errorMsg = it.localizedMessage
                                    }
                                }
                            } else {
                                viewModel.completePayment(
                                    order = order,
                                    method = resolvedMethod,
                                    amountReceivedPaise = finalReceived,
                                    editedTotalPaise = if (finalBill != order.totalPaise) finalBill else null,
                                    cashAmount = resolvedCashRupees,
                                    upiAmount = resolvedUpiRupees
                                ) { res ->
                                    res.onSuccess { onSettlementSuccess() }
                                    res.onFailure {
                                        isSaving = false
                                        errorMsg = it.localizedMessage
                                    }
                                }
                            }
                        },
                        enabled = canConfirmPayment,
                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("payment_received_button")
                    ) {
                        Text(
                            text = strings.paymentReceived,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    }
}
