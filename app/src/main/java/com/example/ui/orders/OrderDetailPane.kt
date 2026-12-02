package com.example.ui.orders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp
import com.example.data.model.ChairState
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.LinkSeatsBottomSheet
import com.example.ui.components.LinkedChairActionDialog
import com.example.ui.components.QuantityStepper
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Turmeric
import com.example.ui.theme.TurmericSoft
import com.example.util.BusinessDayUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderDetailPane(
    order: RestaurantOrder,
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    viewModel: MainViewModel,
    onTakePayment: () -> Unit,
    onAfterCancel: () -> Unit,
    onBack: (() -> Unit)? = null,
    onOpenOrder: ((String) -> Unit)? = null
) {
    val isActive = order.statusEnum == OrderStatus.ORDERED
    val isTakeaway = order.typeEnum == OrderType.TAKEAWAY
    val tableOrderNum = remember(snapshot.orders, order.id, isActive, isTakeaway) {
        if (!isTakeaway && isActive) {
            snapshot.activeOrderLabelsForTable(order.tableId)[order.id]
        } else {
            null
        }
    }
    val chairStatesByTable = remember(snapshot.tables, snapshot.orders, isActive, isTakeaway) {
        if (isActive && !isTakeaway) {
            snapshot.tables.associate { it.id to snapshot.deriveChairStatesForTable(it) }
        } else {
            emptyMap()
        }
    }

    var showCancelDialog by remember { mutableStateOf(false) }
    var showAddItemsDialog by remember { mutableStateOf(false) }
    var showLinkSeatsSheet by remember { mutableStateOf(false) }
    var tappedOtherLinkedChair by remember { mutableStateOf<ChairState?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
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
                            color = FilterCoffee,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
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

                    if (!isTakeaway && order.isMergedTableOrder) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            order.effectiveAllocations().forEach { alloc ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = BananaLeafSoft,
                                    border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "${alloc.tableName.ifBlank { alloc.tableId }} (${alloc.seatsCount})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BananaLeaf,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!isTakeaway && order.linkedSeats.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            order.linkedSeats.forEach { seat ->
                                key(seat.chairId) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = TurmericSoft,
                                        border = BorderStroke(1.dp, Turmeric),
                                        modifier = Modifier.then(
                                            if (isActive) {
                                                Modifier.clickable {
                                                    viewModel.unlinkSingleSeat(order, seat.chairId) { res ->
                                                        res.onFailure { actionError = it.localizedMessage }
                                                    }
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                    ) {
                                        Text(
                                            text = if (isActive) {
                                                "${seat.tableName} · ${seat.chairLabel} ×"
                                            } else {
                                                "${seat.tableName} · ${seat.chairLabel}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FilterCoffee,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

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
                val canLinkSeats = remember(isTakeaway, snapshot.tables, order.tableId, order.linkedSeats) {
                    !isTakeaway && (snapshot.tables.any { it.id != order.tableId } || order.linkedSeats.isNotEmpty())
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { showAddItemsDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_add_items_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addItems)
                    }
                    if (canLinkSeats) {
                        OutlinedButton(
                            onClick = { showLinkSeatsSheet = true },
                            border = BorderStroke(1.dp, BananaLeaf),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_link_seats_button")
                        ) {
                            Icon(
                                imageVector = AppIcons.TableRestaurant,
                                contentDescription = null,
                                tint = BananaLeaf,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.linkSeatsButton, color = BananaLeaf)
                        }
                    }
                }
            }

            order.lines.forEachIndexed { idx, line ->
                key("${line.itemId}_${line.unitPricePaise}_$idx") {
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

    if (showLinkSeatsSheet && isActive && !isTakeaway) {
        LinkSeatsBottomSheet(
            primaryTableId = order.tableId,
            primaryTableName = order.primaryTableNameOnly().ifBlank { order.tableName },
            primarySeatsCount = order.primarySeatsCount().toInt().coerceAtLeast(1),
            otherTables = snapshot.tables,
            chairStatesByTable = chairStatesByTable,
            currentOrderId = order.id,
            initialLinkedSeats = order.linkedSeats,
            strings = strings,
            onDismiss = { showLinkSeatsSheet = false },
            onApply = { nextLinkedSeats ->
                viewModel.updateLinkedSeats(order, nextLinkedSeats) { res ->
                    res.onSuccess { showLinkSeatsSheet = false }
                    res.onFailure { err ->
                        showLinkSeatsSheet = false
                        actionError = err.localizedMessage ?: strings.seatConflictMsg
                    }
                }
            },
            onTapOtherLinkedChair = { chairState ->
                showLinkSeatsSheet = false
                tappedOtherLinkedChair = chairState
            }
        )
    }

    tappedOtherLinkedChair?.let { chairState ->
        LinkedChairActionDialog(
            chairState = chairState,
            strings = strings,
            onDismiss = { tappedOtherLinkedChair = null },
            onOpenPrimaryBill = if (onOpenOrder != null) {
                { ownerOrder ->
                    tappedOtherLinkedChair = null
                    onOpenOrder(ownerOrder.id)
                }
            } else {
                null
            },
            onUnlinkSeat = { ownerOrder, chairId ->
                tappedOtherLinkedChair = null
                viewModel.unlinkSingleSeat(ownerOrder, chairId) { res ->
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
                    items(filtered, key = { it.id }, contentType = { "add_item_row" }) { item ->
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
