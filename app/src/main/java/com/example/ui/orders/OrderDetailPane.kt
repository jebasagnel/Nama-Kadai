package com.example.ui.orders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.COMBOS_CATEGORY_ID
import com.example.data.model.ChairState
import com.example.data.model.MenuCombo
import com.example.data.model.MenuItem
import com.example.data.model.OrderLine
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.i18n.UiStrings
import com.example.kds.SettlementGuardResult
import com.example.kds.TicketItemStatus
import com.example.kds.TicketStatus
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.DietaryMark
import com.example.ui.components.FloatingDetailActionClearance
import com.example.ui.components.FloatingOrderActionPill
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.components.LinkSeatsBottomSheet
import com.example.ui.components.LinkedChairActionDialog
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.QuantityStepper
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.SlidingSegmentedControl
import com.example.ui.kds.ChefCancelledAckDialog
import com.example.ui.kds.ChefCancelledBanner
import com.example.ui.kds.KitchenLiveStatusToggleCard
import com.example.ui.kds.KitchenRemovedItemsCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import com.example.util.TrackScreenJankState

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
    val tableManagementEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
    val combosEnabled by viewModel.combosEnabled.collectAsStateWithLifecycle()
    val dietaryBadgesEnabled by viewModel.dietaryBadgesEnabled.collectAsStateWithLifecycle()
    val kdsConfig by viewModel.kdsConfig.collectAsStateWithLifecycle()
    val kitchenTickets by viewModel.kitchenTickets.collectAsStateWithLifecycle()
    val linkedKitchenTicket = remember(kdsConfig.kdsEnabled, kitchenTickets, order.id) {
        if (kdsConfig.kdsEnabled) kitchenTickets.firstOrNull { it.orderId == order.id } else null
    }
    val allCombos by viewModel.combos.collectAsStateWithLifecycle()
    val activeCombos = remember(combosEnabled, allCombos) {
        if (combosEnabled) allCombos.filter { it.active } else emptyList()
    }
    val menuPriceByItemId = remember(snapshot.items, allCombos) {
        snapshot.items.associate { it.id to it.pricePaise } +
            allCombos.associate { it.id to it.customPricePaise }
    }
    val isActive = order.statusEnum == OrderStatus.ORDERED
    val isCancelled = order.statusEnum == OrderStatus.CANCELLED
    val isTakeaway = order.typeEnum == OrderType.TAKEAWAY
    val tableOrderNum = remember(snapshot.orders, order.id, order.tableId, isActive, isTakeaway) {
        if (!isTakeaway && isActive && order.tableId.isNotBlank()) {
            snapshot.activeOrderLabelsForTable(order.tableId)[order.id]
        } else {
            null
        }
    }
    val chairStatesByTable = remember(snapshot.tables, snapshot.orders, isActive, isTakeaway, tableManagementEnabled) {
        if (tableManagementEnabled && isActive && !isTakeaway) {
            snapshot.tables.associate { it.id to snapshot.deriveChairStatesForTable(it) }
        } else {
            emptyMap()
        }
    }

    var showCancelDialog by remember { mutableStateOf(false) }
    var showAddItemsDialog by remember { mutableStateOf(false) }
    var showLinkSeatsSheet by remember { mutableStateOf(false) }
    var showChefCancelAckDialog by remember { mutableStateOf(false) }
    var tappedOtherLinkedChair by remember { mutableStateOf<ChairState?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var isMutatingOrder by remember(order.id) { mutableStateOf(false) }
    var isSubmittingAdd by remember(order.id, showAddItemsDialog) { mutableStateOf(false) }
    val isStalePastCutoff = remember(isActive, order.id, order.businessDate, order.createdAt, snapshot.profile) {
        isActive && BusinessDayUtils.isOrderPastBusinessDayCutoff(order, snapshot.profile)
    }

    LaunchedEffect(tableManagementEnabled) {
        if (!tableManagementEnabled) {
            showLinkSeatsSheet = false
            tappedOtherLinkedChair = null
        }
    }

    val isOrderEditingActive = showAddItemsDialog ||
        showLinkSeatsSheet ||
        showCancelDialog ||
        isMutatingOrder ||
        isSubmittingAdd
    LaunchedEffect(isOrderEditingActive) {
        viewModel.setOrderEditDialogActive(isOrderEditingActive)
    }
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.setOrderEditDialogActive(false)
        }
    }

    TrackScreenJankState("OrderDetail", order.lines.size)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        if (onBack != null) {
            Surface(color = KadaiTheme.colors.surfaceWhite, border = BorderStroke(1.dp, KadaiTheme.colors.steel)) {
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
                        text = order.displayOrderTitle(
                            dineInFallback = strings.dineInLabel,
                            takeawayFallback = strings.takeawayLabel
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        val floatingBottomInset = LocalFloatingBottomBarInset.current
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = FloatingDetailActionClearance + floatingBottomInset
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isStalePastCutoff) {
                val staleDate = BusinessDayUtils.formatDisplayDate(
                    BusinessDayUtils.effectiveOrderBusinessDate(order, snapshot.profile)
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = KadaiTheme.colors.chilliSoft,
                    border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_detail_stale_warning")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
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
                            text = strings.staleOrderDetailWarning.format(staleDate),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = KadaiTheme.colors.chilli,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (linkedKitchenTicket != null && linkedKitchenTicket.hasUnackedChefCancellation) {
                ChefCancelledBanner(
                    ticket = linkedKitchenTicket,
                    strings = strings,
                    onAcknowledge = {
                        viewModel.acknowledgeChefCancellation(linkedKitchenTicket.ticketId)
                    },
                    unitPriceLookupPaise = { id -> menuPriceByItemId[id] }
                )
            } else if (linkedKitchenTicket != null && isActive) {
                KitchenLiveStatusToggleCard(
                    ticket = linkedKitchenTicket,
                    strings = strings
                )
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = KadaiTheme.colors.surfaceWhite,
                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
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
                        val headerTitle = order.displayOrderTitle(
                            dineInFallback = strings.dineInLabel,
                            takeawayFallback = strings.takeawayLabel,
                            tableOrderLabel = tableOrderNum?.let { strings.orderLabel.format(it) }
                        )
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                isActive -> KadaiTheme.colors.bananaLeafSoft
                                isCancelled -> KadaiTheme.colors.chilliSoft
                                else -> KadaiTheme.colors.steel
                            },
                            modifier = Modifier.testTag("order_detail_status_badge")
                        ) {
                            Text(
                                text = when {
                                    isActive -> strings.statusOrdered
                                    isCancelled -> strings.statusCancelled
                                    else -> strings.statusCompleted
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isCancelled) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isActive -> KadaiTheme.colors.bananaLeaf
                                    isCancelled -> KadaiTheme.colors.chilli
                                    else -> KadaiTheme.colors.filterCoffee
                                },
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
                        color = KadaiTheme.colors.filterCoffeeMuted
                    )

                    if (tableManagementEnabled && !isTakeaway && order.isMergedTableOrder) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            order.effectiveAllocations().forEach { alloc ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = KadaiTheme.colors.bananaLeafSoft,
                                    border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "${alloc.tableName.ifBlank { alloc.tableId }} (${alloc.seatsCount})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KadaiTheme.colors.bananaLeaf,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (tableManagementEnabled && !isTakeaway && order.linkedSeats.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            order.linkedSeats.forEach { seat ->
                                key(seat.chairId) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = KadaiTheme.colors.turmericSoft,
                                        border = BorderStroke(1.dp, KadaiTheme.colors.turmeric),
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
                                            color = KadaiTheme.colors.filterCoffee,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isActive) {
                        if (isCancelled) {
                            Text(
                                text = strings.cancelledExcludedBanner,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = KadaiTheme.colors.chilli
                            )
                        } else {
                            val paidMethodText = if (order.isSplitPayment()) {
                                order.splitBreakdownText()
                            } else {
                                when (order.paymentEnum) {
                                    PaymentMethod.CASH -> strings.paidViaCash
                                    PaymentMethod.UPI -> strings.paidViaUpi
                                    PaymentMethod.SPLIT -> strings.paidViaSplit
                                    PaymentMethod.NONE -> ""
                                }
                            }
                            val paidTime = order.paidAt?.toDate()?.time?.let { BusinessDayUtils.formatTime(it) }.orEmpty()
                            Text(
                                text = listOf(paidMethodText, paidTime).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = KadaiTheme.colors.bananaLeaf,
                                modifier = Modifier.testTag("order_detail_payment_label")
                            )
                        }
                    }
                }
            }

            if (isActive) {
                val canLinkSeats = remember(
                    tableManagementEnabled,
                    isTakeaway,
                    snapshot.tables,
                    order.tableId,
                    order.linkedSeats
                ) {
                    tableManagementEnabled &&
                        !isTakeaway &&
                        order.tableId.isNotBlank() &&
                        (snapshot.tables.any { it.id != order.tableId } || order.linkedSeats.isNotEmpty())
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { showAddItemsDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_add_items_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.addItems,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (canLinkSeats) {
                        OutlinedButton(
                            onClick = { showLinkSeatsSheet = true },
                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("detail_link_seats_button")
                        ) {
                            Icon(
                                imageVector = AppIcons.TableRestaurant,
                                contentDescription = null,
                                tint = KadaiTheme.colors.bananaLeaf,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.linkSeatsButton,
                                color = KadaiTheme.colors.bananaLeaf,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            order.lines.forEachIndexed { idx, line ->
                key("${line.categoryId}_${line.itemId}_${line.unitPricePaise}_$idx") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = KadaiTheme.colors.surfaceWhite,
                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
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
                            if (line.comboBreakdown.isNotBlank()) {
                                Text(
                                    text = line.comboBreakdown,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KadaiTheme.colors.filterCoffeeMuted
                                )
                            }
                            Text(
                                text = "${BusinessDayUtils.formatRupees(line.unitPricePaise)} × ${line.quantity} = ${BusinessDayUtils.formatRupees(line.lineTotalPaise)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = KadaiTheme.colors.filterCoffeeMuted
                            )
                        }
                        if (isActive) {
                            QuantityStepper(
                                quantity = line.quantity.toInt(),
                                onDecrement = {
                                    if (isMutatingOrder) return@QuantityStepper
                                    val updated = order.lines.toMutableList()
                                    val q = line.quantity.toInt()
                                    if (q <= 1) {
                                        if (updated.size > 1) updated.removeAt(idx)
                                    } else {
                                        updated[idx] = line.copy(quantity = (q - 1).toLong())
                                    }
                                    isMutatingOrder = true
                                    viewModel.updateOrderLines(order.id, updated) { res ->
                                        isMutatingOrder = false
                                        res.onFailure { actionError = it.localizedMessage }
                                    }
                                },
                                onIncrement = {
                                    if (isMutatingOrder) return@QuantityStepper
                                    val updated = order.lines.toMutableList()
                                    val q = (line.quantity.toInt() + 1).coerceAtMost(99)
                                    updated[idx] = line.copy(quantity = q.toLong())
                                    isMutatingOrder = true
                                    viewModel.updateOrderLines(order.id, updated) { res ->
                                        isMutatingOrder = false
                                        res.onFailure { actionError = it.localizedMessage }
                                    }
                                },
                                canDecrement = !isMutatingOrder && (line.quantity > 1 || order.lines.size > 1),
                                canIncrement = !isMutatingOrder && line.quantity < 99,
                                testTagPrefix = "detail_line_$idx"
                            )
                            if (order.lines.size > 1) {
                                IconButton(
                                    onClick = {
                                        if (isMutatingOrder) return@IconButton
                                        val updated = order.lines.toMutableList().apply { removeAt(idx) }
                                        isMutatingOrder = true
                                        viewModel.updateOrderLines(order.id, updated) { res ->
                                            isMutatingOrder = false
                                            res.onFailure { actionError = it.localizedMessage }
                                        }
                                    },
                                    enabled = !isMutatingOrder,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(AppIcons.DeleteOutline, contentDescription = strings.remove, tint = KadaiTheme.colors.chilli)
                                }
                            }
                        }
                    }
                }
                }
            }

            val removedTicketItems = remember(linkedKitchenTicket) {
                linkedKitchenTicket?.items
                    ?.filter { it.status == TicketItemStatus.OUT_OF_STOCK }
                    .orEmpty()
            }
            if (removedTicketItems.isNotEmpty()) {
                KitchenRemovedItemsCard(
                    removedItems = removedTicketItems,
                    strings = strings,
                    unitPriceLookupPaise = { id -> menuPriceByItemId[id] }
                )
            }

            if (actionError != null) {
                Text(actionError.orEmpty(), color = KadaiTheme.colors.chilli, style = MaterialTheme.typography.bodyMedium)
            }
        }

        FloatingOrderActionPill(
            containerColor = if (KadaiTheme.colors.isDark) {
                KadaiTheme.colors.surfaceMuted.copy(alpha = 0.97f)
            } else {
                KadaiTheme.colors.surfaceWhite.copy(alpha = 0.97f)
            },
            borderColor = KadaiTheme.colors.steel.copy(alpha = 0.9f),
            shape = RoundedCornerShape(if (isActive) 28.dp else 34.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = floatingBottomInset)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.totalLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = BusinessDayUtils.formatRupees(order.totalPaise),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.bananaLeaf
                    )
                }
                if (isActive) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KadaiTheme.colors.chilli),
                            border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.85f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("cancel_order_button")
                        ) {
                            Text(
                                text = strings.cancelOrder,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = {
                                val guard = viewModel.checkSettlementGuardForOrder(order.id)
                                when {
                                    guard is SettlementGuardResult.BlockedChefCancellation -> {
                                        showChefCancelAckDialog = true
                                    }
                                    linkedKitchenTicket?.status == TicketStatus.CANCELLED -> {
                                        actionError = strings.kdsOrderCancelledByKitchenMsg
                                    }
                                    else -> {
                                        onTakePayment()
                                    }
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.bananaLeaf),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("take_payment_button")
                        ) {
                            Text(
                                text = strings.takePayment,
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
    }

    if (showChefCancelAckDialog && linkedKitchenTicket != null) {
        ChefCancelledAckDialog(
            ticket = linkedKitchenTicket,
            strings = strings,
            onAcknowledge = {
                showChefCancelAckDialog = false
                val canSettleAfterAck = linkedKitchenTicket.status != TicketStatus.CANCELLED &&
                    linkedKitchenTicket.items.any { it.isCookable }
                viewModel.acknowledgeChefCancellation(linkedKitchenTicket.ticketId) {
                    if (canSettleAfterAck) {
                        onTakePayment()
                    } else {
                        onAfterCancel()
                    }
                }
            },
            onDismiss = { showChefCancelAckDialog = false },
            unitPriceLookupPaise = { id -> menuPriceByItemId[id] }
        )
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { if (!isMutatingOrder) showCancelDialog = false },
            title = { Text(strings.cancelOrderConfirmTitle) },
            text = { Text(strings.cancelOrderConfirmMsg) },
            confirmButton = {
                Button(
                    onClick = {
                        if (isMutatingOrder) return@Button
                        isMutatingOrder = true
                        showCancelDialog = false
                        viewModel.cancelOrder(order) { res ->
                            isMutatingOrder = false
                            res.onSuccess { onAfterCancel() }
                            res.onFailure { actionError = it.localizedMessage }
                        }
                    },
                    enabled = !isMutatingOrder,
                    colors = ButtonDefaults.buttonColors(containerColor = KadaiTheme.colors.chilli)
                ) {
                    Text(strings.cancelOrder)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCancelDialog = false },
                    enabled = !isMutatingOrder
                ) {
                    Text(strings.stay)
                }
            }
        )
    }

    if (showAddItemsDialog) {
        AddItemsDialog(
            snapshot = snapshot,
            combosEnabled = combosEnabled,
            activeCombos = activeCombos,
            dietaryBadgesEnabled = dietaryBadgesEnabled,
            isSubmitting = isSubmittingAdd,
            strings = strings,
            onDismiss = { if (!isSubmittingAdd) showAddItemsDialog = false },
            onAddSelected = { itemAdditions, comboAdditions ->
                if (isSubmittingAdd) return@AddItemsDialog
                val merged = order.lines.toMutableList()
                val catNames = snapshot.categories.associate { it.id to it.name }
                itemAdditions.forEach { (itemId, addQty) ->
                    val item = snapshot.items.firstOrNull { it.id == itemId } ?: return@forEach
                    val existingIdx = merged.indexOfFirst {
                        it.categoryId != COMBOS_CATEGORY_ID &&
                            it.itemId == itemId &&
                            it.unitPricePaise == item.pricePaise
                    }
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
                comboAdditions.forEach { (comboId, addQty) ->
                    val combo = activeCombos.firstOrNull { it.id == comboId } ?: return@forEach
                    val breakdown = combo.formattedBreakdown()
                    val existingIdx = merged.indexOfFirst {
                        it.categoryId == COMBOS_CATEGORY_ID &&
                            it.itemId == combo.id &&
                            it.unitPricePaise == combo.customPricePaise &&
                            it.comboBreakdown == breakdown
                    }
                    if (existingIdx >= 0) {
                        val curr = merged[existingIdx]
                        merged[existingIdx] = curr.copy(quantity = (curr.quantity + addQty).coerceAtMost(99L))
                    } else {
                        merged.add(combo.toOrderLine(categoryLabel = strings.combosLabel, quantity = addQty))
                    }
                }
                isSubmittingAdd = true
                viewModel.updateOrderLines(order.id, merged) { res ->
                    isSubmittingAdd = false
                    res.onSuccess { showAddItemsDialog = false }
                    res.onFailure { actionError = it.localizedMessage }
                }
            }
        )
    }

    if (showLinkSeatsSheet && tableManagementEnabled && isActive && !isTakeaway) {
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

    if (tableManagementEnabled) {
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
}

internal fun filterAddItemsCatalog(
    activeItems: List<MenuItem>,
    activeCombos: List<MenuCombo>,
    combosEnabled: Boolean,
    selectedCategoryId: String?,
    searchQuery: String
): Pair<List<MenuItem>, List<MenuCombo>> {
    val trimmed = searchQuery.trim()
    val items = if (selectedCategoryId == COMBOS_CATEGORY_ID) {
        emptyList()
    } else {
        activeItems.filter { item ->
            val matchesCat = selectedCategoryId == null || item.categoryId == selectedCategoryId
            val matchesSearch = trimmed.isEmpty() || item.name.contains(trimmed, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }
    val combos = if (!combosEnabled) {
        emptyList()
    } else if (selectedCategoryId == null || selectedCategoryId == COMBOS_CATEGORY_ID) {
        activeCombos.filter { it.matchesSearch(trimmed) }
    } else {
        emptyList()
    }
    return items to combos
}

@Composable
private fun AddItemsDialog(
    snapshot: RestaurantSnapshot,
    combosEnabled: Boolean,
    activeCombos: List<MenuCombo>,
    isSubmitting: Boolean,
    strings: UiStrings,
    onDismiss: () -> Unit,
    onAddSelected: (Map<String, Int>, Map<String, Int>) -> Unit,
    dietaryBadgesEnabled: Boolean = true
) {
    val activeItems = remember(snapshot.items) { snapshot.items.filter { it.active && !it.archived } }
    val visibleCategories = remember(snapshot.categories) {
        snapshot.categories.filterNot { it.id == COMBOS_CATEGORY_ID }
    }
    val categoryNameById = remember(visibleCategories) {
        visibleCategories.associate { it.id to it.name }
    }

    var search by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    val itemQtyMap = remember { mutableStateMapOf<String, Int>() }
    val comboQtyMap = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(combosEnabled) {
        if (!combosEnabled && selectedCategoryId == COMBOS_CATEGORY_ID) {
            selectedCategoryId = null
        }
    }

    val filteredCatalog = remember(activeItems, activeCombos, combosEnabled, selectedCategoryId, search) {
        filterAddItemsCatalog(
            activeItems = activeItems,
            activeCombos = activeCombos,
            combosEnabled = combosEnabled,
            selectedCategoryId = selectedCategoryId,
            searchQuery = search
        )
    }
    val filteredItems = filteredCatalog.first
    val filteredCombos = filteredCatalog.second

    val selectedCount by remember {
        derivedStateOf {
            itemQtyMap.values.sum() + comboQtyMap.values.sum()
        }
    }
    val selectedTotalPaise by remember(activeItems, activeCombos) {
        derivedStateOf {
            val itemPriceById = activeItems.associate { it.id to it.pricePaise }
            val comboPriceById = activeCombos.associate { it.id to it.customPricePaise }
            val itemsSum = itemQtyMap.entries.sumOf { (id, qty) -> (itemPriceById[id] ?: 0L) * qty }
            val combosSum = comboQtyMap.entries.sumOf { (id, qty) -> (comboPriceById[id] ?: 0L) * qty }
            itemsSum + combosSum
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = KadaiTheme.colors.surfaceWhite,
            border = BorderStroke(1.dp, KadaiTheme.colors.steel),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 540.dp)
                .heightIn(max = 640.dp)
                .imePadding()
                .testTag("add_items_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.addItems,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = KadaiTheme.colors.filterCoffee,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = KadaiTheme.colors.bananaLeafSoft,
                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "$selectedCount · ${BusinessDayUtils.formatRupees(selectedTotalPaise)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = KadaiTheme.colors.bananaLeaf,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("add_items_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = KadaiTheme.colors.filterCoffeeMuted
                        )
                    }
                }

                KadaiPillSearchBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = strings.searchMenuHint,
                    clearDescription = strings.clearSearchDesc,
                    inputTestTag = "add_items_search_input",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )

                val addItemCategoryIds = buildList<String?> {
                    add(null)
                    if (combosEnabled) add(COMBOS_CATEGORY_ID)
                    visibleCategories.forEach { add(it.id) }
                }
                val addItemCategoryOptions = buildList {
                    add(SegmentedTabOption(label = strings.allChip, testTag = "add_items_chip_all"))
                    if (combosEnabled) {
                        add(SegmentedTabOption(label = strings.combosLabel, testTag = "add_items_chip_combos"))
                    }
                    visibleCategories.forEach { cat ->
                        add(SegmentedTabOption(label = cat.name, testTag = "add_items_chip_${cat.id}"))
                    }
                }
                SlidingSegmentedControl(
                    options = addItemCategoryOptions,
                    selectedIndex = addItemCategoryIds.indexOf(selectedCategoryId).coerceAtLeast(0),
                    onSelect = { idx -> selectedCategoryId = addItemCategoryIds.getOrNull(idx) },
                    scrollable = true,
                    labelPrefix = "addItemsCat",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredItems.isEmpty() && filteredCombos.isEmpty()) {
                        item(key = "add_items_empty") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("add_items_empty_state")
                            ) {
                                Text(
                                    text = strings.addItemsEmptySearchMsg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KadaiTheme.colors.filterCoffeeMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredItems, key = { it.id }, contentType = { "add_item_card" }) { item ->
                            val q = itemQtyMap[item.id] ?: 0
                            AddItemPickerCard(
                                cardId = item.id,
                                title = item.name,
                                subtitle = categoryNameById[item.categoryId].orEmpty(),
                                pricePaise = item.pricePaise,
                                photoBase64 = item.photoBase64,
                                quantity = q,
                                enabled = !isSubmitting,
                                isVeg = if (dietaryBadgesEnabled) item.isVeg else null,
                                onDecrement = {
                                    if (q <= 1) itemQtyMap.remove(item.id) else itemQtyMap[item.id] = q - 1
                                },
                                onIncrement = {
                                    itemQtyMap[item.id] = (q + 1).coerceAtMost(99)
                                }
                            )
                        }
                        items(filteredCombos, key = { "combo_${it.id}" }, contentType = { "add_combo_card" }) { combo ->
                            val q = comboQtyMap[combo.id] ?: 0
                            AddItemPickerCard(
                                cardId = "combo_${combo.id}",
                                title = combo.name,
                                subtitle = combo.formattedBreakdown(),
                                pricePaise = combo.customPricePaise,
                                photoBase64 = combo.photoBase64,
                                quantity = q,
                                enabled = !isSubmitting,
                                isVeg = null,
                                subtitleMaxLines = 2,
                                onDecrement = {
                                    if (q <= 1) comboQtyMap.remove(combo.id) else comboQtyMap[combo.id] = q - 1
                                },
                                onIncrement = {
                                    comboQtyMap[combo.id] = (q + 1).coerceAtMost(99)
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = KadaiTheme.colors.steel,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_items_cancel_button")
                    ) {
                        Text(
                            text = strings.cancel,
                            color = KadaiTheme.colors.filterCoffee,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onAddSelected(itemQtyMap.toMap(), comboQtyMap.toMap()) },
                        enabled = selectedCount > 0 && !isSubmitting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KadaiTheme.colors.bananaLeaf,
                            contentColor = KadaiTheme.colors.onBananaLeaf,
                            disabledContainerColor = KadaiTheme.colors.steel,
                            disabledContentColor = KadaiTheme.colors.filterCoffeeMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 48.dp)
                            .testTag("add_items_confirm_button")
                    ) {
                        Text(
                            text = strings.add,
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

@Composable
private fun AddItemPickerCard(
    cardId: String,
    title: String,
    subtitle: String,
    pricePaise: Long,
    photoBase64: String,
    quantity: Int,
    enabled: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    isVeg: Boolean? = null,
    subtitleMaxLines: Int = 1
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (quantity > 0) KadaiTheme.colors.bananaLeafSoft.copy(alpha = 0.55f) else KadaiTheme.colors.surfaceWhite,
        border = BorderStroke(
            width = if (quantity > 0) 1.5.dp else 1.dp,
            color = if (quantity > 0) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("add_item_card_$cardId")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ItemThumbnail(
                name = title,
                photoBase64 = photoBase64,
                size = 44.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isVeg != null) {
                        DietaryMark(
                            isVeg = isVeg,
                            size = 14.dp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KadaiTheme.colors.filterCoffee,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadaiTheme.colors.filterCoffeeMuted,
                        maxLines = subtitleMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = BusinessDayUtils.formatRupees(pricePaise),
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.bananaLeaf
                )
            }
            AddItemStepperPill(
                cardId = cardId,
                quantity = quantity,
                enabled = enabled,
                onDecrement = onDecrement,
                onIncrement = onIncrement
            )
        }
    }
}

@Composable
private fun AddItemStepperPill(
    cardId: String,
    quantity: Int,
    enabled: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val active = quantity > 0
    Surface(
        shape = CircleShape,
        color = if (active) KadaiTheme.colors.bananaLeaf else com.example.ui.theme.KadaiTheme.colors.surfaceMuted,
        border = BorderStroke(1.dp, if (active) KadaiTheme.colors.bananaLeaf else KadaiTheme.colors.steel),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                enabled = enabled && active,
                modifier = Modifier
                    .width(38.dp)
                    .height(48.dp)
                    .testTag("add_item_${cardId}_dec")
            ) {
                Icon(
                    imageVector = AppIcons.Remove,
                    contentDescription = "Decrease quantity",
                    tint = when {
                        active -> KadaiTheme.colors.onBananaLeaf
                        else -> KadaiTheme.colors.filterCoffeeMuted.copy(alpha = 0.4f)
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = quantity.toString(),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = if (active) KadaiTheme.colors.onBananaLeaf else KadaiTheme.colors.filterCoffee,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 24.dp)
            )
            IconButton(
                onClick = onIncrement,
                enabled = enabled && quantity < 99,
                modifier = Modifier
                    .width(38.dp)
                    .height(48.dp)
                    .testTag("add_item_${cardId}_inc")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase quantity",
                    tint = if (active) KadaiTheme.colors.onBananaLeaf else KadaiTheme.colors.bananaLeaf,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
