package com.example.ui.orders

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import com.example.ui.theme.AppIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.OrderSummaryCard
import com.example.ui.components.QuantityStepper
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.ChilliSoft
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.KolamWhite
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.util.BackgroundLockGuard
import com.example.util.BusinessDayUtils
import com.example.util.ImageEncodeResult
import com.example.util.ImageUtils
import com.example.util.QrCodeUtils
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun OrdersScreen(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    initialTabCompleted: Boolean,
    selectedOrderId: String?,
    onSelectOrder: (String?) -> Unit,
    onOpenPayment: (String) -> Unit
) {
    val context = LocalContext.current
    val currentBizDate = remember(snapshot.profile) { BusinessDayUtils.currentBusinessDate(snapshot.profile) }

    var selectedTab by remember(initialTabCompleted) { mutableIntStateOf(if (initialTabCompleted) 1 else 0) }
    var searchQuery by remember { mutableStateOf("") }
    var completedDate by remember(currentBizDate) { mutableStateOf(currentBizDate) }

    val ordersForTab = remember(snapshot.orders, selectedTab, searchQuery, completedDate) {
        val base = if (selectedTab == 0) {
            snapshot.activeOrders
        } else {
            snapshot.completedOrders.filter { it.businessDate == completedDate }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) base else base.filter { ord ->
            ord.tableName.contains(q, ignoreCase = true) ||
                ord.takeawayCode.contains(q, ignoreCase = true) ||
                ord.customerName.contains(q, ignoreCase = true)
        }
    }

    val selectedOrder = remember(snapshot.orders, selectedOrderId) {
        snapshot.orders.firstOrNull { it.id == selectedOrderId }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= 600.dp

        if (twoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                ) {
                    OrdersListContent(
                        snapshot = snapshot,
                        orders = ordersForTab,
                        selectedTab = selectedTab,
                        onTabChange = { selectedTab = it },
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        completedDate = completedDate,
                        onPickCompletedDate = {
                            showDatePicker(context, completedDate) { completedDate = it }
                        },
                        selectedOrderId = selectedOrderId,
                        strings = strings,
                        onOrderClick = { onSelectOrder(it) }
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                ) {
                    HorizontalDivider(color = Steel)
                }
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                ) {
                    if (selectedOrder != null) {
                        OrderDetailPane(
                            order = selectedOrder,
                            snapshot = snapshot,
                            strings = strings,
                            viewModel = viewModel,
                            onTakePayment = { onOpenPayment(selectedOrder.id) },
                            onAfterCancel = { onSelectOrder(null) }
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = strings.selectOrderPrompt,
                                style = MaterialTheme.typography.bodyLarge,
                                color = FilterCoffeeMuted
                            )
                        }
                    }
                }
            }
        } else {
            if (selectedOrder != null) {
                BackHandler { onSelectOrder(null) }
                OrderDetailPane(
                    order = selectedOrder,
                    snapshot = snapshot,
                    strings = strings,
                    viewModel = viewModel,
                    onTakePayment = { onOpenPayment(selectedOrder.id) },
                    onAfterCancel = { onSelectOrder(null) },
                    onBack = { onSelectOrder(null) }
                )
            } else {
                OrdersListContent(
                    snapshot = snapshot,
                    orders = ordersForTab,
                    selectedTab = selectedTab,
                    onTabChange = { selectedTab = it },
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    completedDate = completedDate,
                    onPickCompletedDate = {
                        showDatePicker(context, completedDate) { completedDate = it }
                    },
                    selectedOrderId = null,
                    strings = strings,
                    onOrderClick = { onSelectOrder(it) }
                )
            }
        }
    }
}

@Composable
private fun OrdersListContent(
    snapshot: RestaurantSnapshot,
    orders: List<RestaurantOrder>,
    selectedTab: Int,
    onTabChange: (Int) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    completedDate: String,
    onPickCompletedDate: () -> Unit,
    selectedOrderId: String?,
    strings: UiStrings,
    onOrderClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SurfaceWhite,
            contentColor = BananaLeaf
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { onTabChange(0) },
                text = { Text(strings.tabActive, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("orders_tab_active")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { onTabChange(1) },
                text = { Text(strings.tabCompleted, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("orders_tab_completed")
            )
        }

        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchOrdersHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("orders_search_input")
            )

            if (selectedTab == 1) {
                OutlinedButton(
                    onClick = onPickCompletedDate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(AppIcons.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(BusinessDayUtils.formatDisplayDate(completedDate))
                }
            }
        }

        if (orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noOrdersFound,
                    style = MaterialTheme.typography.bodyLarge,
                    color = FilterCoffeeMuted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(orders, key = { it.id }) { order ->
                    val labelNum = if (order.typeEnum == OrderType.DINE_IN && order.statusEnum == OrderStatus.ORDERED) {
                        snapshot.activeOrderLabelsForTable(order.tableId)[order.id]
                    } else {
                        null
                    }
                    OrderSummaryCard(
                        order = order,
                        tableOrderNumber = labelNum,
                        strings = strings,
                        selected = order.id == selectedOrderId,
                        onClick = { onOrderClick(order.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun OrderDetailPane(
    order: RestaurantOrder,
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onTakePayment: () -> Unit,
    onAfterCancel: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val isActive = order.statusEnum == OrderStatus.ORDERED
    val isTakeaway = order.typeEnum == OrderType.TAKEAWAY
    val tableOrderNum = if (!isTakeaway && isActive) {
        snapshot.activeOrderLabelsForTable(order.tableId)[order.id]
    } else {
        null
    }

    var showCancelDialog by remember { mutableStateOf(false) }
    var showAddItemsDialog by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (onBack != null) {
            Surface(color = SurfaceWhite, border = BorderStroke(1.dp, Steel)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                    Text(
                        text = if (isTakeaway) order.takeawayCode else order.tableName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = SurfaceWhite,
                border = BorderStroke(1.dp, Steel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val headerTitle = if (isTakeaway) {
                            order.takeawayCode.ifBlank { strings.takeawayLabel }
                        } else {
                            val base = order.tableName
                            if (tableOrderNum != null) "$base · ${strings.orderLabel.format(tableOrderNum)}" else base
                        }
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = FilterCoffee
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) BananaLeafSoft else Steel
                        ) {
                            Text(
                                text = if (isActive) strings.statusOrdered else strings.statusCompleted,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive) BananaLeaf else FilterCoffee,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    val details = buildList {
                        add(if (isTakeaway) strings.takeawayLabel else strings.dineInLabel)
                        if (!isTakeaway && order.peopleCount > 0) {
                            add(strings.peopleCountShort.format(order.peopleCount.toInt()))
                        }
                        if (order.customerName.isNotBlank()) {
                            add(order.customerName)
                        }
                        val createdMillis = order.createdAt?.toDate()?.time
                        if (createdMillis != null) {
                            add(BusinessDayUtils.formatTime(createdMillis))
                        }
                    }
                    Text(
                        text = details.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FilterCoffeeMuted
                    )

                    if (!isActive) {
                        val paidMethodText = when (order.paymentEnum) {
                            PaymentMethod.CASH -> strings.paidViaCash
                            PaymentMethod.UPI -> strings.paidViaUpi
                            PaymentMethod.NONE -> ""
                        }
                        val paidTime = order.paidAt?.toDate()?.time?.let { BusinessDayUtils.formatTime(it) }.orEmpty()
                        Text(
                            text = listOf(paidMethodText, paidTime).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = BananaLeaf
                        )
                    }
                }
            }

            if (isActive) {
                OutlinedButton(
                    onClick = { showAddItemsDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("detail_add_items_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.addItems)
                }
            }

            order.lines.forEachIndexed { idx, line ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, Steel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = line.itemName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${BusinessDayUtils.formatRupees(line.unitPricePaise)} × ${line.quantity} = ${BusinessDayUtils.formatRupees(line.lineTotalPaise)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = FilterCoffeeMuted
                            )
                        }
                        if (isActive) {
                            QuantityStepper(
                                quantity = line.quantity.toInt(),
                                onDecrement = {
                                    val updated = order.lines.toMutableList()
                                    val q = line.quantity.toInt()
                                    if (q <= 1) {
                                        if (updated.size > 1) updated.removeAt(idx)
                                    } else {
                                        updated[idx] = line.copy(quantity = (q - 1).toLong())
                                    }
                                    viewModel.updateOrderLines(order.id, updated) { res ->
                                        res.onFailure { actionError = it.localizedMessage }
                                    }
                                },
                                onIncrement = {
                                    val updated = order.lines.toMutableList()
                                    val q = (line.quantity.toInt() + 1).coerceAtMost(99)
                                    updated[idx] = line.copy(quantity = q.toLong())
                                    viewModel.updateOrderLines(order.id, updated) { res ->
                                        res.onFailure { actionError = it.localizedMessage }
                                    }
                                },
                                canDecrement = line.quantity > 1 || order.lines.size > 1,
                                canIncrement = line.quantity < 99,
                                testTagPrefix = "detail_line_$idx"
                            )
                            if (order.lines.size > 1) {
                                IconButton(
                                    onClick = {
                                        val updated = order.lines.toMutableList().apply { removeAt(idx) }
                                        viewModel.updateOrderLines(order.id, updated) { res ->
                                            res.onFailure { actionError = it.localizedMessage }
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(AppIcons.DeleteOutline, contentDescription = strings.remove, tint = Chilli)
                                }
                            }
                        }
                    }
                }
            }

            if (actionError != null) {
                Text(actionError.orEmpty(), color = Chilli, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Surface(
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Steel),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.totalLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = BusinessDayUtils.formatRupees(order.totalPaise),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = BananaLeaf
                    )
                }
                if (isActive) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Chilli),
                            border = BorderStroke(1.dp, Chilli),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("cancel_order_button")
                        ) {
                            Text(strings.cancelOrder)
                        }
                        Button(
                            onClick = onTakePayment,
                            colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(52.dp)
                                .testTag("take_payment_button")
                        ) {
                            Text(strings.takePayment)
                        }
                    }
                }
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text(strings.cancelOrderConfirmTitle) },
            text = { Text(strings.cancelOrderConfirmMsg) },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        viewModel.cancelOrder(order) { res ->
                            res.onSuccess { onAfterCancel() }
                            res.onFailure { actionError = it.localizedMessage }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Chilli)
                ) {
                    Text(strings.cancelOrder)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text(strings.stay)
                }
            }
        )
    }

    if (showAddItemsDialog) {
        AddItemsDialog(
            snapshot = snapshot,
            strings = strings,
            onDismiss = { showAddItemsDialog = false },
            onAddSelected = { additions ->
                val merged = order.lines.toMutableList()
                val catNames = snapshot.categories.associate { it.id to it.name }
                additions.forEach { (itemId, addQty) ->
                    val item = snapshot.items.firstOrNull { it.id == itemId } ?: return@forEach
                    val existingIdx = merged.indexOfFirst { it.itemId == itemId && it.unitPricePaise == item.pricePaise }
                    if (existingIdx >= 0) {
                        val curr = merged[existingIdx]
                        merged[existingIdx] = curr.copy(quantity = (curr.quantity + addQty).coerceAtMost(99L))
                    } else {
                        merged.add(
                            OrderLine(
                                itemId = item.id,
                                itemName = item.name,
                                categoryId = item.categoryId,
                                categoryName = catNames[item.categoryId].orEmpty(),
                                unitPricePaise = item.pricePaise,
                                quantity = addQty.toLong()
                            )
                        )
                    }
                }
                viewModel.updateOrderLines(order.id, merged) { res ->
                    res.onSuccess { showAddItemsDialog = false }
                    res.onFailure { actionError = it.localizedMessage }
                }
            }
        )
    }
}

@Composable
private fun AddItemsDialog(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onAddSelected: (Map<String, Int>) -> Unit
) {
    val activeItems = remember(snapshot.items) { snapshot.items.filter { it.active && !it.archived } }
    var search by remember { mutableStateOf("") }
    val qtyMap = remember { mutableStateMapOf<String, Int>() }
    val filtered = remember(activeItems, search) {
        if (search.isBlank()) activeItems
        else activeItems.filter { it.name.contains(search.trim(), ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addItems) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(strings.searchMenuHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        val q = qtyMap[item.id] ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text(BusinessDayUtils.formatRupees(item.pricePaise), color = BananaLeaf)
                            }
                            QuantityStepper(
                                quantity = q,
                                onDecrement = {
                                    if (q <= 1) qtyMap.remove(item.id) else qtyMap[item.id] = q - 1
                                },
                                onIncrement = { qtyMap[item.id] = (q + 1).coerceAtMost(99) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddSelected(qtyMap.toMap()) },
                enabled = qtyMap.values.any { it > 0 },
                colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf)
            ) {
                Text(strings.add)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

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
                        val hasValidDynamicUpi = QrCodeUtils.isValidUpiId(savedUpiId)
                        val dynamicQrBitmap = remember(savedUpiId, order.totalPaise, order.id, snapshot.profile?.restaurantName) {
                            if (hasValidDynamicUpi) {
                                val upiUri = QrCodeUtils.buildUpiPaymentUri(
                                    upiId = savedUpiId,
                                    merchantName = snapshot.profile?.restaurantName.orEmpty(),
                                    totalPaise = order.totalPaise,
                                    orderNote = orderTitle
                                )
                                QrCodeUtils.generateQrBitmap(upiUri, 512)
                            } else {
                                null
                            }
                        }
                        val uploadedQrBase64 = snapshot.profile?.upiQrBase64.orEmpty()
                        val uploadedQrBitmap = remember(uploadedQrBase64) {
                            ImageUtils.decodeCachedBitmap(uploadedQrBase64)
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
                                            bitmap = uploadedQrBitmap.asImageBitmap(),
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
                                            BackgroundLockGuard.suppressNextStopLock = true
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
                                        bitmap = dynamicQrBitmap.asImageBitmap(),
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

fun showDatePicker(
    context: android.content.Context,
    currentIsoDate: String,
    onPicked: (String) -> Unit
) {
    val parts = currentIsoDate.split("-")
    val cal = Calendar.getInstance(Locale.US)
    val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
    val day = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)

    DatePickerDialog(
        context,
        { _, y, m, d ->
            onPicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
        },
        year,
        month,
        day
    ).show()
}
