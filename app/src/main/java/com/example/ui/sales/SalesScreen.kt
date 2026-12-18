package com.example.ui.sales

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Share
import com.example.ui.theme.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CategorySalesStat
import com.example.data.model.DailyAnalytics
import com.example.data.model.DayBarStat
import com.example.data.model.ItemSalesStat
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.orders.showDatePicker
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Turmeric
import com.example.ui.theme.TurmericSoft
import com.example.data.model.RestaurantOrder
import com.example.util.BusinessDayUtils
import com.example.util.ExportFileUtils
import com.example.util.SalesOrderTypeFilter
import com.example.util.SalesPaymentFilter
import com.example.util.SalesReportExporter
import com.example.util.SalesSummaryLabels
import com.example.util.TrackScreenJankState
import com.example.util.TrackScrollJankState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SalesScreen(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val todayBizDate by viewModel.currentBusinessDate.collectAsStateWithLifecycle()
    val tableManagementEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
    val quickPayNowEnabled by viewModel.quickPayNowEnabled.collectAsStateWithLifecycle()
    val yesterdayBizDate = remember(todayBizDate) { BusinessDayUtils.previousBusinessDate(todayBizDate) }

    var trackedTodayBizDate by remember { mutableStateOf(todayBizDate) }
    var selectedDate by remember { mutableStateOf(todayBizDate) }
    var isCustomRange by remember { mutableStateOf(false) }
    var hasPickedCustomRange by remember { mutableStateOf(false) }
    var rangeStartDate by remember {
        mutableStateOf(BusinessDayUtils.shiftBusinessDate(todayBizDate, -6))
    }
    var rangeEndDate by remember { mutableStateOf(todayBizDate) }

    LaunchedEffect(todayBizDate) {
        if (todayBizDate != trackedTodayBizDate) {
            if (selectedDate == trackedTodayBizDate) {
                selectedDate = todayBizDate
            }
            if (rangeEndDate == trackedTodayBizDate) {
                rangeEndDate = todayBizDate
            }
            if (!hasPickedCustomRange) {
                rangeStartDate = BusinessDayUtils.shiftBusinessDate(todayBizDate, -6)
            }
            trackedTodayBizDate = todayBizDate
        }
    }

    val effectiveStart = if (isCustomRange) minOf(rangeStartDate, rangeEndDate) else selectedDate
    val effectiveEnd = if (isCustomRange) maxOf(rangeStartDate, rangeEndDate) else selectedDate
    val isSingleDay = effectiveStart == effectiveEnd
    val deltaSuffix = if (isSingleDay) strings.vsYesterday else strings.vsPreviousPeriod

    var orderTypeFilter by rememberSaveable { mutableStateOf(SalesOrderTypeFilter.ALL) }
    var paymentFilter by rememberSaveable { mutableStateOf(SalesPaymentFilter.ALL) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var isExportingReport by remember { mutableStateOf(false) }
    var exportStatusText by remember { mutableStateOf<String?>(null) }
    var exportStatusIsError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    var cachedReportData by remember {
        mutableStateOf(
            DailyAnalytics(
                businessDate = effectiveEnd,
                totalSalesPaise = 0L,
                previousSalesPaise = 0L,
                ordersCompleted = 0,
                previousOrdersCompleted = 0,
                guestsServed = 0,
                previousGuestsServed = 0,
                averageBillPaise = 0L,
                previousAverageBillPaise = 0L,
                cashSalesPaise = 0L,
                cashOrdersCount = 0,
                upiSalesPaise = 0L,
                upiOrdersCount = 0,
                dineInSalesPaise = 0L,
                dineInOrdersCount = 0,
                takeawaySalesPaise = 0L,
                takeawayOrdersCount = 0,
                last7Days = emptyList(),
                categorySales = emptyList(),
                itemSales = emptyList()
            ) to emptyList<RestaurantOrder>()
        )
    }
    val reportData by produceState(
        initialValue = cachedReportData,
        snapshot.orders,
        snapshot.profile,
        effectiveStart,
        effectiveEnd,
        orderTypeFilter,
        paymentFilter
    ) {
        val computed = withContext(Dispatchers.Default) {
            val criteriaOrders = SalesReportExporter.filterOrdersByCriteria(
                orders = snapshot.orders,
                orderTypeFilter = orderTypeFilter,
                paymentFilter = paymentFilter
            )
            val daily = viewModel.computeAnalyticsForRange(
                orders = criteriaOrders,
                startDate = effectiveStart,
                endDate = effectiveEnd,
                profile = snapshot.profile
            )
            val matching = SalesReportExporter.matchingCompletedOrdersInRange(
                orders = snapshot.orders,
                profile = snapshot.profile,
                startDate = effectiveStart,
                endDate = effectiveEnd,
                orderTypeFilter = orderTypeFilter,
                paymentFilter = paymentFilter
            )
            daily to matching
        }
        cachedReportData = computed
        value = computed
    }
    val analytics = reportData.first
    val matchingCompletedOrders = reportData.second

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isExportingReport = true
        exportStatusText = null
        scope.launch {
            try {
                val csv = withContext(Dispatchers.Default) {
                    SalesReportExporter.buildSalesCsv(matchingCompletedOrders, snapshot.profile)
                }
                val res = withContext(Dispatchers.IO) {
                    ExportFileUtils.writeTextToUri(context, uri, csv)
                }
                res.onSuccess {
                    exportStatusIsError = false
                    exportStatusText = strings.salesCsvSavedMsg
                }.onFailure { err ->
                    exportStatusIsError = true
                    exportStatusText = err.localizedMessage ?: "Failed to save CSV."
                }
            } finally {
                isExportingReport = false
            }
        }
    }

    var hideTotalSales by rememberSaveable { mutableStateOf(false) }
    val totalSalesDisplay = remember(hideTotalSales, analytics.totalSalesPaise, strings) {
        if (hideTotalSales) strings.salesHiddenMask
        else BusinessDayUtils.formatRupees(analytics.totalSalesPaise)
    }
    val listState = rememberLazyListState()
    TrackScreenJankState("Sales", analytics.ordersCompleted)
    TrackScrollJankState("sales_list", listState)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 700.dp

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "sales_date_filters", contentType = "date_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = !isCustomRange && selectedDate == todayBizDate,
                            onClick = {
                                isCustomRange = false
                                selectedDate = todayBizDate
                            },
                            shape = CircleShape,
                            label = { Text(strings.todayLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BananaLeaf,
                                selectedLabelColor = Color.White,
                                containerColor = SurfaceWhite
                            ),
                            modifier = Modifier.testTag("sales_chip_today")
                        )
                        FilterChip(
                            selected = !isCustomRange && selectedDate == yesterdayBizDate,
                            onClick = {
                                isCustomRange = false
                                selectedDate = yesterdayBizDate
                            },
                            shape = CircleShape,
                            label = { Text(strings.yesterdayLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BananaLeaf,
                                selectedLabelColor = Color.White,
                                containerColor = SurfaceWhite
                            ),
                            modifier = Modifier.testTag("sales_chip_yesterday")
                        )
                        FilterChip(
                            selected = !isCustomRange && selectedDate != todayBizDate && selectedDate != yesterdayBizDate,
                            onClick = {
                                showDatePicker(context, selectedDate) {
                                    isCustomRange = false
                                    selectedDate = it
                                }
                            },
                            shape = CircleShape,
                            leadingIcon = { Icon(AppIcons.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = {
                                Text(
                                    if (!isCustomRange && selectedDate != todayBizDate && selectedDate != yesterdayBizDate) {
                                        BusinessDayUtils.formatDisplayDate(selectedDate)
                                    } else {
                                        strings.pickDateLabel
                                    }
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BananaLeaf,
                                selectedLabelColor = Color.White,
                                containerColor = SurfaceWhite
                            ),
                            modifier = Modifier.testTag("sales_chip_pick_date")
                        )
                        FilterChip(
                            selected = isCustomRange,
                            onClick = { isCustomRange = true },
                            shape = CircleShape,
                            leadingIcon = { Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(strings.customRangeLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BananaLeaf,
                                selectedLabelColor = Color.White,
                                containerColor = SurfaceWhite
                            ),
                            modifier = Modifier.testTag("sales_chip_custom_range")
                        )
                        Spacer(Modifier.width(16.dp))
                    }

                    if (isCustomRange) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showDatePicker(context, rangeStartDate) { picked ->
                                        hasPickedCustomRange = true
                                        rangeStartDate = picked
                                        if (picked > rangeEndDate) rangeEndDate = picked
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sales_range_from_button")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = strings.fromDateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FilterCoffeeMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = BusinessDayUtils.formatDisplayDate(effectiveStart),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BananaLeaf,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    showDatePicker(context, rangeEndDate) { picked ->
                                        hasPickedCustomRange = true
                                        rangeEndDate = picked
                                        if (picked < rangeStartDate) rangeStartDate = picked
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sales_range_to_button")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = strings.toDateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FilterCoffeeMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = BusinessDayUtils.formatDisplayDate(effectiveEnd),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BananaLeaf,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("sales_secondary_filter_row")
                    ) {
                        val chipColors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BananaLeafSoft,
                            selectedLabelColor = BananaLeaf,
                            containerColor = SurfaceWhite,
                            labelColor = FilterCoffee
                        )
                        val chipBorder = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = Steel,
                            selectedBorderColor = BananaLeaf.copy(alpha = 0.5f)
                        )
                        FilterChip(
                            selected = orderTypeFilter == SalesOrderTypeFilter.ALL,
                            onClick = { orderTypeFilter = SalesOrderTypeFilter.ALL; exportStatusText = null },
                            shape = CircleShape,
                            label = { Text(strings.salesFilterAll, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.testTag("sales_filter_type_all")
                        )
                        FilterChip(
                            selected = orderTypeFilter == SalesOrderTypeFilter.DINE_IN,
                            onClick = { orderTypeFilter = SalesOrderTypeFilter.DINE_IN; exportStatusText = null },
                            shape = CircleShape,
                            label = { Text(strings.dineInLabel, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.testTag("sales_filter_type_dine_in")
                        )
                        FilterChip(
                            selected = orderTypeFilter == SalesOrderTypeFilter.TAKEAWAY,
                            onClick = { orderTypeFilter = SalesOrderTypeFilter.TAKEAWAY; exportStatusText = null },
                            shape = CircleShape,
                            label = { Text(strings.takeawayLabel, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.testTag("sales_filter_type_takeaway")
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(Steel)
                        )
                        FilterChip(
                            selected = paymentFilter == SalesPaymentFilter.CASH,
                            onClick = {
                                paymentFilter = if (paymentFilter == SalesPaymentFilter.CASH) {
                                    SalesPaymentFilter.ALL
                                } else {
                                    SalesPaymentFilter.CASH
                                }
                                exportStatusText = null
                            },
                            shape = CircleShape,
                            label = { Text(strings.salesFilterCash, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.testTag("sales_filter_pay_cash")
                        )
                        FilterChip(
                            selected = paymentFilter == SalesPaymentFilter.UPI,
                            onClick = {
                                paymentFilter = if (paymentFilter == SalesPaymentFilter.UPI) {
                                    SalesPaymentFilter.ALL
                                } else {
                                    SalesPaymentFilter.UPI
                                }
                                exportStatusText = null
                            },
                            shape = CircleShape,
                            label = { Text(strings.salesFilterUpi, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.testTag("sales_filter_pay_upi")
                        )
                        Spacer(Modifier.width(16.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            enabled = !isExportingReport,
                            onClick = {
                                if (matchingCompletedOrders.isEmpty()) {
                                    exportStatusIsError = true
                                    exportStatusText = strings.salesNoMatchingToExport
                                    return@OutlinedButton
                                }
                                isExportingReport = true
                                exportStatusText = null
                                scope.launch {
                                    try {
                                        val summaryText = withContext(Dispatchers.Default) {
                                            SalesReportExporter.buildClosingSummaryText(
                                                restaurantName = snapshot.profile?.restaurantName.orEmpty(),
                                                startDate = effectiveStart,
                                                endDate = effectiveEnd,
                                                analytics = analytics,
                                                matchingOrders = matchingCompletedOrders,
                                                orderTypeFilter = orderTypeFilter,
                                                paymentFilter = paymentFilter,
                                                labels = SalesSummaryLabels(
                                                    title = strings.salesSummaryTitle,
                                                    totalSales = strings.totalSalesLabel,
                                                    orders = strings.navOrders,
                                                    avgBill = strings.averageBillLabel,
                                                    discount = strings.salesSummaryDiscount,
                                                    paymentSplit = strings.salesSummaryPaymentSplit,
                                                    orderTypeSplit = strings.salesSummaryOrderTypeSplit,
                                                    cash = strings.salesFilterCash,
                                                    upi = strings.salesFilterUpi,
                                                    dineIn = strings.dineInLabel,
                                                    takeaway = strings.takeawayLabel,
                                                    topItems = strings.salesSummaryTopItems,
                                                    filters = strings.salesSummaryFilters,
                                                    noOrders = strings.salesNoMatchingToExport
                                                )
                                            )
                                        }
                                        ExportFileUtils.sharePlainText(
                                            context = context,
                                            text = summaryText,
                                            subject = "${snapshot.profile?.restaurantName?.ifBlank { "KadaiOrder" } ?: "KadaiOrder"} ${strings.salesSummaryTitle}",
                                            chooserTitle = strings.salesShareSummaryButton
                                        ).onFailure { err ->
                                            exportStatusIsError = true
                                            exportStatusText = err.localizedMessage ?: "No app available to share."
                                        }
                                    } finally {
                                        isExportingReport = false
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sales_share_summary_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = BananaLeaf, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.salesShareSummaryButton,
                                style = MaterialTheme.typography.labelLarge,
                                color = BananaLeaf,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            enabled = !isExportingReport,
                            onClick = {
                                if (matchingCompletedOrders.isEmpty()) {
                                    exportStatusIsError = true
                                    exportStatusText = strings.salesNoMatchingToExport
                                    return@OutlinedButton
                                }
                                exportStatusText = null
                                showCsvDialog = true
                            },
                            border = BorderStroke(1.dp, Steel),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sales_export_csv_button")
                        ) {
                            Icon(AppIcons.ArrowDownward, contentDescription = null, tint = FilterCoffee, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.salesExportCsvButton,
                                style = MaterialTheme.typography.labelLarge,
                                color = FilterCoffee,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (exportStatusText != null) {
                        Text(
                            text = exportStatusText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (exportStatusIsError) Chilli else BananaLeaf,
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .testTag("sales_export_status_text")
                        )
                    }

                    if (showCsvDialog) {
                        AlertDialog(
                            onDismissRequest = { showCsvDialog = false },
                            containerColor = SurfaceWhite,
                            title = {
                                Text(
                                    text = strings.salesExportCsvTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = FilterCoffee
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val dateRangeDisplay = if (isSingleDay) {
                                        BusinessDayUtils.formatDisplayDate(effectiveStart)
                                    } else {
                                        "${BusinessDayUtils.formatDisplayDate(effectiveStart)} – ${BusinessDayUtils.formatDisplayDate(effectiveEnd)}"
                                    }
                                    Text(
                                        text = "$dateRangeDisplay · ${matchingCompletedOrders.size} ${strings.navOrders}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FilterCoffeeMuted
                                    )
                                    Button(
                                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("sales_save_csv_dialog_button"),
                                        onClick = {
                                            showCsvDialog = false
                                            val fileName = SalesReportExporter.buildSalesCsvFileName(
                                                restaurantName = snapshot.profile?.restaurantName.orEmpty(),
                                                startDate = effectiveStart,
                                                endDate = effectiveEnd
                                            )
                                            saveCsvLauncher.launch(fileName)
                                        }
                                    ) {
                                        Icon(AppIcons.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = strings.salesSaveCsvButton,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        border = BorderStroke(1.dp, Steel),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("sales_share_csv_dialog_button"),
                                        onClick = {
                                            showCsvDialog = false
                                            isExportingReport = true
                                            exportStatusText = null
                                            scope.launch {
                                                try {
                                                    val fileName = SalesReportExporter.buildSalesCsvFileName(
                                                        restaurantName = snapshot.profile?.restaurantName.orEmpty(),
                                                        startDate = effectiveStart,
                                                        endDate = effectiveEnd
                                                    )
                                                    val csv = withContext(Dispatchers.Default) {
                                                        SalesReportExporter.buildSalesCsv(matchingCompletedOrders, snapshot.profile)
                                                    }
                                                    val uri = withContext(Dispatchers.IO) {
                                                        ExportFileUtils.writeExportFileToCache(context, fileName, csv)
                                                    }
                                                    ExportFileUtils.shareExportFile(
                                                        context = context,
                                                        uri = uri,
                                                        mimeType = "text/csv",
                                                        subject = "${snapshot.profile?.restaurantName?.ifBlank { "KadaiOrder" } ?: "KadaiOrder"} CSV ($dateRangeDisplay)",
                                                        chooserTitle = strings.salesShareCsvButton
                                                    ).onFailure { err ->
                                                        exportStatusIsError = true
                                                        exportStatusText = err.localizedMessage ?: "No app available to share CSV."
                                                    }
                                                } catch (e: Exception) {
                                                    exportStatusIsError = true
                                                    exportStatusText = e.localizedMessage ?: "Failed to export CSV."
                                                } finally {
                                                    isExportingReport = false
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, tint = BananaLeaf, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = strings.salesShareCsvButton,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = BananaLeaf,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            confirmButton = {},
                            dismissButton = {
                                TextButton(onClick = { showCsvDialog = false }) {
                                    Text(
                                        text = strings.cancel,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        )
                    }

                    val cutoffMins = remember(snapshot.profile, todayBizDate) {
                        BusinessDayUtils.effectiveBusinessDayEndMinutes(snapshot.profile)
                    }
                    val isTodayLagging = remember(snapshot.profile, todayBizDate, cutoffMins) {
                        BusinessDayUtils.isTodayLaggingCalendarDate(snapshot.profile)
                    }
                    val businessDaySummary = remember(todayBizDate, cutoffMins, strings) {
                        val base = strings.businessDayActiveLabel.format(
                            BusinessDayUtils.formatDisplayDate(todayBizDate)
                        )
                        if (cutoffMins > 0) {
                            "$base · ${strings.businessDayEndsAt}: ${BusinessDayUtils.formatEndTimeOfDay(cutoffMins)}"
                        } else {
                            base
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                            .testTag("sales_business_day_label")
                    ) {
                        Icon(
                            imageVector = AppIcons.Schedule,
                            contentDescription = null,
                            tint = BananaLeaf,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = businessDaySummary,
                            style = MaterialTheme.typography.labelMedium,
                            color = FilterCoffeeMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isTodayLagging) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = TurmericSoft,
                            border = BorderStroke(1.dp, Chilli.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sales_date_lag_warning_card")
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
                                        tint = Chilli,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = strings.dateLagWarningMessage.format(
                                            BusinessDayUtils.formatEndTimeOfDay(cutoffMins)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FilterCoffee,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Button(
                                    onClick = {
                                        viewModel.scheduleBusinessDayEndTime(0L, applyImmediately = true) {}
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                                    modifier = Modifier.testTag("sales_fix_date_lag_button")
                                ) {
                                    Text(strings.fixToMidnightNowButton)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "sales_kpi_grid", contentType = "kpi_grid") {
                val salesDelta = analytics.totalSalesPaise - analytics.previousSalesPaise
                val ordersDelta = analytics.ordersCompleted - analytics.previousOrdersCompleted
                val guestsDelta = analytics.guestsServed - analytics.previousGuestsServed
                val avgDelta = analytics.averageBillPaise - analytics.previousAverageBillPaise

                val salesDeltaDisplay = if (hideTotalSales) {
                    null
                } else {
                    formatRupeeDelta(salesDelta, analytics.previousSalesPaise, deltaSuffix)
                }
                val ordersDeltaDisplay = formatIntDelta(ordersDelta, analytics.previousOrdersCompleted, deltaSuffix)
                val guestsDeltaDisplay = formatIntDelta(guestsDelta, analytics.previousGuestsServed, deltaSuffix)
                val avgDeltaDisplay = formatRupeeDelta(avgDelta, analytics.previousAverageBillPaise, deltaSuffix)
                val totalItemsSoldCount = remember(analytics.itemSales) {
                    analytics.itemSales.sumOf { it.quantity }
                }
                val avgItemsPerOrderText = remember(totalItemsSoldCount, analytics.ordersCompleted) {
                    if (analytics.ordersCompleted > 0) {
                        String.format(Locale.US, "%.1f", totalItemsSoldCount.toDouble() / analytics.ordersCompleted)
                    } else {
                        "0"
                    }
                }
                val visibilityDesc = if (hideTotalSales) strings.showSalesDesc else strings.hideSalesDesc

                if (isWide) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                    ) {
                        SalesKpiCard(
                            label = strings.totalSalesLabel,
                            value = totalSalesDisplay,
                            deltaText = salesDeltaDisplay,
                            isPositive = salesDelta >= 0,
                            showVisibilityToggle = true,
                            isValueHidden = hideTotalSales,
                            visibilityToggleDesc = visibilityDesc,
                            onToggleVisibility = { hideTotalSales = !hideTotalSales },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        SalesKpiCard(
                            label = strings.kpiOrdersCompleted,
                            value = analytics.ordersCompleted.toString(),
                            deltaText = ordersDeltaDisplay,
                            isPositive = ordersDelta >= 0,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        if (tableManagementEnabled) {
                            SalesKpiCard(
                                label = strings.guestsServedLabel,
                                value = analytics.guestsServed.toString(),
                                deltaText = guestsDeltaDisplay,
                                isPositive = guestsDelta >= 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        } else {
                            SalesKpiCard(
                                label = strings.itemsSoldCountLabel,
                                value = totalItemsSoldCount.toString(),
                                deltaText = null,
                                isPositive = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("sales_kpi_items_sold")
                            )
                        }
                        SalesKpiCard(
                            label = strings.averageBillLabel,
                            value = BusinessDayUtils.formatRupees(analytics.averageBillPaise),
                            deltaText = avgDeltaDisplay,
                            isPositive = avgDelta >= 0,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            SalesKpiCard(
                                label = strings.totalSalesLabel,
                                value = totalSalesDisplay,
                                deltaText = salesDeltaDisplay,
                                isPositive = salesDelta >= 0,
                                showVisibilityToggle = true,
                                isValueHidden = hideTotalSales,
                                visibilityToggleDesc = visibilityDesc,
                                onToggleVisibility = { hideTotalSales = !hideTotalSales },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            SalesKpiCard(
                                label = strings.kpiOrdersCompleted,
                                value = analytics.ordersCompleted.toString(),
                                deltaText = ordersDeltaDisplay,
                                isPositive = ordersDelta >= 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            if (tableManagementEnabled) {
                                SalesKpiCard(
                                    label = strings.guestsServedLabel,
                                    value = analytics.guestsServed.toString(),
                                    deltaText = guestsDeltaDisplay,
                                    isPositive = guestsDelta >= 0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            } else {
                                SalesKpiCard(
                                    label = strings.itemsSoldCountLabel,
                                    value = totalItemsSoldCount.toString(),
                                    deltaText = null,
                                    isPositive = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("sales_kpi_items_sold")
                                )
                            }
                            SalesKpiCard(
                                label = strings.averageBillLabel,
                                value = BusinessDayUtils.formatRupees(analytics.averageBillPaise),
                                deltaText = avgDeltaDisplay,
                                isPositive = avgDelta >= 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            item(key = "sales_split_cards", contentType = "split_cards") {
                val totalItemsSoldCount = remember(analytics.itemSales) {
                    analytics.itemSales.sumOf { it.quantity }
                }
                val avgItemsPerOrderText = remember(totalItemsSoldCount, analytics.ordersCompleted) {
                    if (analytics.ordersCompleted > 0) {
                        String.format(Locale.US, "%.1f", totalItemsSoldCount.toDouble() / analytics.ordersCompleted)
                    } else {
                        "0"
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SplitCard(
                        title = strings.paymentSplitTitle,
                        leftLabel = strings.cashLabel,
                        leftAmount = BusinessDayUtils.formatRupees(analytics.cashSalesPaise),
                        leftCount = analytics.cashOrdersCount,
                        rightLabel = strings.upiLabel,
                        rightAmount = BusinessDayUtils.formatRupees(analytics.upiSalesPaise),
                        rightCount = analytics.upiOrdersCount
                    )
                    if (tableManagementEnabled) {
                        SplitCard(
                            title = strings.typeSplitTitle,
                            leftLabel = strings.dineInLabel,
                            leftAmount = BusinessDayUtils.formatRupees(analytics.dineInSalesPaise),
                            leftCount = analytics.dineInOrdersCount,
                            rightLabel = strings.takeawayLabel,
                            rightAmount = BusinessDayUtils.formatRupees(analytics.takeawaySalesPaise),
                            rightCount = analytics.takeawayOrdersCount
                        )
                    } else {
                        QuickBillingSummaryCard(
                            title = strings.quickSalesSummaryTitle,
                            modeSubtitle = strings.quickModeSalesSubtitle.format(
                                if (quickPayNowEnabled) strings.quickModePayNowPill else strings.quickModePayLaterPill
                            ),
                            leftLabel = strings.directBillsLabel,
                            leftValue = totalSalesDisplay,
                            leftCount = analytics.ordersCompleted,
                            rightLabel = strings.avgItemsPerOrderLabel,
                            rightValue = avgItemsPerOrderText,
                            rightSub = "$totalItemsSoldCount ${strings.itemsTab}"
                        )
                    }
                }
            }

            item(key = "sales_bar_chart", contentType = "bar_chart") {
                Last7DaysBarChartCard(
                    title = if (isSingleDay) {
                        strings.last7DaysTitle
                    } else {
                        strings.selectedRangeDaysTitle.format(analytics.last7Days.size)
                    },
                    bars = analytics.last7Days,
                    selectedDate = if (isCustomRange) "" else selectedDate,
                    onSelectBarDate = { picked ->
                        isCustomRange = false
                        selectedDate = picked
                    }
                )
            }

            if (analytics.ordersCompleted == 0) {
                item(key = "sales_empty_day", contentType = "empty_notice") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, Steel),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.noSalesForDay,
                            style = MaterialTheme.typography.bodyLarge,
                            color = FilterCoffeeMuted,
                            modifier = Modifier.padding(20.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (analytics.categorySales.isNotEmpty()) {
                item(key = "sales_category_share", contentType = "category_share") {
                    CategoryShareGraphCard(
                        title = strings.salesByCategoryTitle,
                        categories = analytics.categorySales
                    )
                }
            }

            if (analytics.itemSales.isNotEmpty()) {
                item(key = "sales_top_items", contentType = "top_items") {
                    TopItemsBarGraphCard(
                        title = strings.itemsSoldTitle,
                        items = analytics.itemSales
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun SalesKpiCard(
    label: String,
    value: String,
    deltaText: String?,
    isPositive: Boolean,
    modifier: Modifier = Modifier,
    showVisibilityToggle: Boolean = false,
    isValueHidden: Boolean = false,
    visibilityToggleDesc: String = "",
    onToggleVisibility: (() -> Unit)? = null
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FilterCoffeeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (showVisibilityToggle && onToggleVisibility != null) {
                    IconButton(
                        onClick = onToggleVisibility,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sales_visibility_toggle")
                    ) {
                        Icon(
                            imageVector = if (isValueHidden) AppIcons.VisibilityOff else AppIcons.Visibility,
                            contentDescription = visibilityToggleDesc,
                            tint = FilterCoffeeMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = FilterCoffee,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (deltaText != null) {
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (isPositive) BananaLeaf else Chilli,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun Last7DaysBarChartCard(
    title: String,
    bars: List<DayBarStat>,
    selectedDate: String,
    onSelectBarDate: (String) -> Unit
) {
    val maxSales = (bars.maxOfOrNull { it.totalSalesPaise } ?: 0L).coerceAtLeast(1L)
    val useHorizontalScroll = bars.size > 7

    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = FilterCoffee
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (useHorizontalScroll) Modifier.horizontalScroll(rememberScrollState())
                        else Modifier
                    ),
                horizontalArrangement = Arrangement.spacedBy(if (useHorizontalScroll) 6.dp else 4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { bar ->
                    val isSelected = selectedDate.isNotEmpty() && bar.businessDate == selectedDate
                    val ratio = (bar.totalSalesPaise.toFloat() / maxSales.toFloat()).coerceIn(0f, 1f)
                    val colModifier = if (useHorizontalScroll) {
                        Modifier.width(52.dp)
                    } else {
                        Modifier.weight(1f)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = colModifier
                            .clickable { onSelectBarDate(bar.businessDate) }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = if (bar.totalSalesPaise > 0) formatCompactBarRupees(bar.totalPaiseForDisplay) else "₹0",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isSelected) BananaLeaf else FilterCoffeeMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                        ) {
                            val barWidth = size.width * 0.56f
                            val x = (size.width - barWidth) / 2f
                            val minBarHeight = 6.dp.toPx()
                            val barHeight = (size.height * ratio).coerceAtLeast(minBarHeight)
                            drawRoundRect(
                                color = if (isSelected) BananaLeaf else Turmeric,
                                topLeft = Offset(x, size.height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                        Text(
                            text = bar.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) BananaLeaf else FilterCoffee,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun formatCompactBarRupees(paise: Long): String {
    val rupees = paise / 100.0
    return when {
        rupees >= 100_000.0 -> {
            val lakhs = rupees / 100_000.0
            if (lakhs >= 10.0) String.format(Locale.US, "₹%.0fL", lakhs)
            else String.format(Locale.US, "₹%.1fL", lakhs).replace(".0L", "L")
        }
        rupees >= 1_000.0 -> {
            val k = rupees / 1_000.0
            if (k >= 100.0) String.format(Locale.US, "₹%.0fk", k)
            else String.format(Locale.US, "₹%.1fk", k).replace(".0k", "k")
        }
        rupees > 0.0 -> "₹${rupees.toLong()}"
        else -> "₹0"
    }
}

private val DayBarStat.totalPaiseForDisplay: Long
    get() = totalSalesPaise

@Composable
private fun SplitCard(
    title: String,
    leftLabel: String,
    leftAmount: String,
    leftCount: Int,
    rightLabel: String,
    rightAmount: String,
    rightCount: Int
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BananaLeafSoft,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("$leftLabel ($leftCount)", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = FilterCoffeeMuted)
                        Text(
                            leftAmount,
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = BananaLeaf
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BananaLeafSoft.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("$rightLabel ($rightCount)", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = FilterCoffeeMuted)
                        Text(
                            rightAmount,
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = FilterCoffee
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickBillingSummaryCard(
    title: String,
    modeSubtitle: String,
    leftLabel: String,
    leftValue: String,
    leftCount: Int,
    rightLabel: String,
    rightValue: String,
    rightSub: String
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sales_quick_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Surface(
                shape = CircleShape,
                color = TurmericSoft
            ) {
                Text(
                    text = modeSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FilterCoffee,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BananaLeafSoft,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("$leftLabel ($leftCount)", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = FilterCoffeeMuted)
                        Text(
                            leftValue,
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = BananaLeaf
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BananaLeafSoft.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(rightLabel, style = MaterialTheme.typography.bodyMedium, color = FilterCoffeeMuted)
                        Text(
                            rightValue,
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = FilterCoffee
                        )
                        Text(rightSub, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = FilterCoffeeMuted)
                    }
                }
            }
        }
    }
}

private val GraphPalette = listOf(
    BananaLeaf,
    Turmeric,
    FilterCoffee,
    Chilli,
    Color(0xFF3E7B8C),
    Color(0xFF7B5EA7)
)

@Composable
private fun CategoryShareGraphCard(
    title: String,
    categories: List<CategorySalesStat>
) {
    val totalPaise = categories.sumOf { it.totalPaise }.coerceAtLeast(1L)
    val maxCatPaise = (categories.maxOfOrNull { it.totalPaise } ?: 1L).coerceAtLeast(1L)
    val topCategory = categories.firstOrNull()
    val topSharePct = if (topCategory != null) {
        ((topCategory.totalPaise.toDouble() / totalPaise.toDouble()) * 100.0).roundToInt()
    } else {
        0
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sales_category_graph_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = FilterCoffee
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(124.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 18.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        var startAngle = -90f
                        categories.forEachIndexed { idx, cat ->
                            val sweep = (cat.totalPaise.toFloat() / totalPaise.toFloat()) * 360f
                            val gap = if (categories.size > 1) 2.5f else 0f
                            if (sweep > 0f) {
                                drawArc(
                                    color = GraphPalette[idx % GraphPalette.size],
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - gap).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$topSharePct%",
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = BananaLeaf
                        )
                        Text(
                            text = topCategory?.categoryName.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = FilterCoffeeMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(72.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    categories.forEachIndexed { idx, cat ->
                        val color = GraphPalette[idx % GraphPalette.size]
                        val sharePct = ((cat.totalPaise.toDouble() / totalPaise.toDouble()) * 100.0).roundToInt()
                        val barFraction = (cat.totalPaise.toFloat() / maxCatPaise.toFloat()).coerceIn(0.04f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Text(
                                        text = "${cat.categoryName} (${cat.quantity})",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                        color = FilterCoffee,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "$sharePct% · ${BusinessDayUtils.formatRupees(cat.totalPaise)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = FilterCoffee
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                            ) {
                                drawRoundRect(
                                    color = Steel.copy(alpha = 0.45f),
                                    size = size,
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                drawRoundRect(
                                    color = color,
                                    size = Size(size.width * barFraction, size.height),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopItemsBarGraphCard(
    title: String,
    items: List<ItemSalesStat>
) {
    val displayed = items.take(8)
    val maxPaise = (displayed.maxOfOrNull { it.totalPaise } ?: 1L).coerceAtLeast(1L)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sales_items_graph_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = FilterCoffee
            )

            displayed.forEachIndexed { idx, item ->
                val barColor = if (idx == 0) BananaLeaf else if (idx == 1) Turmeric else FilterCoffee.copy(alpha = 0.78f)
                val fraction = (item.totalPaise.toFloat() / maxPaise.toFloat()).coerceIn(0.05f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.itemName} × ${item.quantity}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = if (idx < 3) FontWeight.SemiBold else FontWeight.Normal,
                            color = FilterCoffee,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = BusinessDayUtils.formatRupees(item.totalPaise),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = if (idx == 0) BananaLeaf else FilterCoffee
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    ) {
                        drawRoundRect(
                            color = Steel.copy(alpha = 0.45f),
                            size = size,
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                        drawRoundRect(
                            color = barColor,
                            size = Size(size.width * fraction, size.height),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

private fun formatRupeeDelta(deltaPaise: Long, previousPaise: Long, suffix: String): String? {
    if (deltaPaise == 0L && previousPaise == 0L) return null
    val prefix = if (deltaPaise >= 0) "+" else ""
    return "$prefix${BusinessDayUtils.formatRupees(deltaPaise)} $suffix"
}

private fun formatIntDelta(delta: Int, previous: Int, suffix: String): String? {
    if (delta == 0 && previous == 0) return null
    val prefix = if (delta >= 0) "+" else ""
    return "$prefix$delta $suffix"
}
