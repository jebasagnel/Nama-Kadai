package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.OngoingOrderDraft
import com.example.data.model.ChairOccupancyStatus
import com.example.data.model.ChairState
import com.example.data.model.DiningTable
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.i18n.UiStrings
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.OrderSummaryCard
import com.example.ui.components.SectionHeaderWithAction
import com.example.ui.components.kadaiCardBorder
import com.example.ui.components.kadaiCardElevation
import com.example.ui.components.rememberKadaiHaptics
import com.example.ui.components.tactilePressScale
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import com.example.util.TrackScreenJankState
import com.example.util.TrackScrollJankState
import kotlinx.coroutines.delay

internal data class FloorTileSummary(
    val activeBillsCount: Int,
    val combinedTotalPaise: Long,
    val elapsedMinutes: Long?
)

internal fun computeFloorTileSummary(
    tableId: String,
    activeOrders: List<RestaurantOrder>,
    nowMillis: Long = System.currentTimeMillis()
): FloorTileSummary {
    val matching = activeOrders.filter { order ->
        order.typeEnum == OrderType.DINE_IN &&
            (order.tableId == tableId || order.effectiveAllocations().any { it.tableId == tableId })
    }
    if (matching.isEmpty()) {
        return FloorTileSummary(activeBillsCount = 0, combinedTotalPaise = 0L, elapsedMinutes = null)
    }
    val totalPaise = matching.sumOf { it.totalPaise.coerceAtLeast(0L) }
    val oldestCreatedMillis = matching.mapNotNull { it.createdAt?.toDate()?.time }.minOrNull()
    val elapsedMins = oldestCreatedMillis?.let { created ->
        ((nowMillis - created) / 60_000L).coerceAtLeast(0L)
    }
    return FloorTileSummary(
        activeBillsCount = matching.size,
        combinedTotalPaise = totalPaise,
        elapsedMinutes = elapsedMins
    )
}

internal fun shouldPromptSwitchTableDraft(
    activeDraft: OngoingOrderDraft?,
    targetTableId: String
): Boolean {
    if (activeDraft == null || !activeDraft.hasCartItems) return false
    return activeDraft.orderType != OrderType.DINE_IN || activeDraft.selectedTableId != targetTableId
}

@Composable
fun HomeScreen(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    onOpenNewOrder: () -> Unit,
    onOpenOrdersTab: (completedTab: Boolean) -> Unit,
    onOpenOrderDetail: (String) -> Unit,
    onOpenPayment: (String) -> Unit,
    tableManagementEnabled: Boolean = true,
    quickPayNowEnabled: Boolean = true,
    todayBizDate: String = BusinessDayUtils.currentBusinessDate(snapshot.profile),
    ongoingDraft: OngoingOrderDraft? = null,
    onResumeDraft: () -> Unit = {},
    onDiscardDraft: () -> Unit = {},
    onOpenTableNewOrder: (DiningTable) -> Unit = { onOpenNewOrder() }
) {
    val completedTodayCount = remember(snapshot.orders, snapshot.profile, todayBizDate) {
        snapshot.completedOrders.count {
            BusinessDayUtils.effectiveOrderBusinessDate(it, snapshot.profile) == todayBizDate
        }
    }
    val activeOrders = remember(snapshot.orders) { snapshot.activeOrders }
    val staleOrders = remember(activeOrders, snapshot.profile, todayBizDate) {
        activeOrders.filter {
            BusinessDayUtils.isOrderPastBusinessDayCutoff(it, snapshot.profile, todayBizDate)
        }
    }
    val staleOrderIds = remember(staleOrders) { staleOrders.map { it.id }.toSet() }
    val freeSeats = remember(snapshot.tables, snapshot.orders) { snapshot.freeSeats }
    val totalSeats = remember(snapshot.tables) { snapshot.totalSeats }
    val tableOrderLabels = remember(activeOrders) {
        activeOrders
            .asSequence()
            .filter { it.typeEnum == OrderType.DINE_IN && it.tableId.isNotBlank() }
            .map { it.tableId }
            .distinct()
            .associateWith { snapshot.activeOrderLabelsForTable(it) }
    }
    val primaryOrderByTableId = remember(activeOrders) {
        activeOrders
            .asSequence()
            .filter { it.typeEnum == OrderType.DINE_IN && it.tableId.isNotBlank() }
            .associateBy { it.tableId }
    }
    val chairStatesByTable = remember(snapshot.tables, activeOrders) {
        snapshot.tables.associate { it.id to snapshot.deriveChairStatesForTable(it) }
    }
    var floorClockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasDineInActiveOrders = remember(activeOrders) {
        activeOrders.any { it.typeEnum == OrderType.DINE_IN }
    }
    LaunchedEffect(hasDineInActiveOrders) {
        if (!hasDineInActiveOrders) return@LaunchedEffect
        while (true) {
            floorClockMillis = System.currentTimeMillis()
            delay(60_000L)
        }
    }
    var pendingSwitchTable by remember { mutableStateOf<DiningTable?>(null) }
    val activeDraft = ongoingDraft?.takeIf {
        it.hasMeaningfulContent(tableManagementEnabled, quickPayNowEnabled)
    }

    val listState = rememberLazyListState()
    TrackScreenJankState("Home", activeOrders.size)
    TrackScrollJankState("home_list", listState)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val floorCols = if (maxWidth >= 600.dp) 3 else 2
            val tableRows = remember(snapshot.tables, floorCols) {
                snapshot.tables.chunked(floorCols)
            }

            val floatingBottomInset = LocalFloatingBottomBarInset.current
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = 20.dp + floatingBottomInset
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (activeDraft != null) {
                    item(key = "home_unfinished_draft_card", contentType = "unfinished_draft") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = KadaiTheme.colors.turmericSoft,
                            border = BorderStroke(1.dp, KadaiTheme.colors.bananaLeaf.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onResumeDraft)
                                .testTag("home_unfinished_draft_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(KadaiTheme.colors.bananaLeafSoft)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.ReceiptLong,
                                            contentDescription = null,
                                            tint = KadaiTheme.colors.bananaLeaf,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.unfinishedOrderTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = KadaiTheme.colors.filterCoffee
                                        )
                                        val contextLabel = when {
                                            activeDraft.selectedTableName.isNotBlank() -> activeDraft.selectedTableName
                                            activeDraft.orderType == OrderType.DINE_IN -> strings.dineInLabel
                                            activeDraft.orderType == OrderType.TAKEAWAY -> strings.takeawayLabel
                                            else -> strings.newOrder
                                        }
                                        val countSummary = strings.unfinishedOrderSub.format(
                                            contextLabel,
                                            activeDraft.totalItemsCount
                                        )
                                        Text(
                                            text = countSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KadaiTheme.colors.filterCoffeeMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onDiscardDraft,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("home_discard_draft_button")
                                    ) {
                                        Text(
                                            text = strings.discardDraftButton,
                                            color = KadaiTheme.colors.chilli,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = onResumeDraft,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KadaiTheme.colors.bananaLeaf,
                                            contentColor = KadaiTheme.colors.onBananaLeaf
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("home_resume_draft_button")
                                    ) {
                                        Text(
                                            text = strings.resumeOrderButton,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "home_kpi_grid", contentType = "kpi_grid") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                    ) {
                        KpiCard(
                            label = strings.kpiActiveOrders,
                            value = activeOrders.size.toString(),
                            icon = AppIcons.Restaurant,
                            iconBg = KadaiTheme.colors.turmericSoft,
                            iconTint = KadaiTheme.colors.filterCoffee,
                            onClick = { onOpenOrdersTab(false) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            testTag = "kpi_active_orders"
                        )
                        if (tableManagementEnabled) {
                            KpiCard(
                                label = strings.kpiSeatsFree,
                                value = strings.ofTotalSeats.format(freeSeats, totalSeats),
                                icon = AppIcons.EventSeat,
                                iconBg = KadaiTheme.colors.bananaLeafSoft,
                                iconTint = KadaiTheme.colors.bananaLeaf,
                                onClick = { onOpenOrdersTab(false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                testTag = "kpi_seats_free"
                            )
                        } else {
                            KpiCard(
                                label = strings.kpiOrdersCompleted,
                                value = completedTodayCount.toString(),
                                icon = AppIcons.ReceiptLong,
                                iconBg = KadaiTheme.colors.bananaLeafSoft,
                                iconTint = KadaiTheme.colors.bananaLeaf,
                                onClick = { onOpenOrdersTab(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                testTag = "kpi_completed_today"
                            )
                        }
                    }
                }

                if (staleOrders.isNotEmpty()) {
                    item(key = "home_stale_orders_banner", contentType = "stale_banner") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = KadaiTheme.colors.chilliSoft,
                            border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenOrderDetail(staleOrders.first().id) }
                                .testTag("home_stale_orders_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
                                    text = strings.staleOrdersBannerTitle.format(staleOrders.size),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KadaiTheme.colors.chilli,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (tableManagementEnabled && tableRows.isNotEmpty()) {
                    item(key = "home_live_floor_header", contentType = "section_header") {
                        SectionHeaderWithAction(title = strings.liveFloorTitle)
                    }

                    items(
                        items = tableRows,
                        key = { row -> "floor_row_${row.joinToString("_") { it.id }}" },
                        contentType = { "floor_row" }
                    ) { rowTables ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            rowTables.forEach { table ->
                                val free = snapshot.freeSeatsForTable(table)
                                val chairStates = chairStatesByTable[table.id].orEmpty()
                                val linkedOwnerBadges = chairStates
                                    .asSequence()
                                    .filter { it.status == ChairOccupancyStatus.OCCUPIED_LINKED }
                                    .map { it.ownerBadge }
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .toList()
                                val primaryOrder = primaryOrderByTableId[table.id]
                                val fallbackLinkedOrder = chairStates
                                    .firstOrNull { it.status == ChairOccupancyStatus.OCCUPIED_LINKED && it.ownerOrder != null }
                                    ?.ownerOrder
                                val targetOrderId = primaryOrder?.id ?: fallbackLinkedOrder?.id
                                val floorSummary = remember(table.id, activeOrders, floorClockMillis) {
                                    computeFloorTileSummary(
                                        tableId = table.id,
                                        activeOrders = activeOrders,
                                        nowMillis = floorClockMillis
                                    )
                                }

                                LiveFloorTableTile(
                                    table = table,
                                    freeSeats = free,
                                    chairStates = chairStates,
                                    floorSummary = floorSummary,
                                    linkedBadges = linkedOwnerBadges,
                                    strings = strings,
                                    onClick = {
                                        if (targetOrderId != null) {
                                            onOpenOrderDetail(targetOrderId)
                                        } else if (shouldPromptSwitchTableDraft(activeDraft, table.id)) {
                                            pendingSwitchTable = table
                                        } else {
                                            onOpenTableNewOrder(table)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            repeat(floorCols - rowTables.size) {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "home_section_header", contentType = "section_header") {
                    SectionHeaderWithAction(
                        title = strings.activeOrdersTitle,
                        actionLabel = strings.viewAll,
                        onActionClick = { onOpenOrdersTab(false) },
                        actionTestTag = "home_view_all_orders",
                        badgeText = if (!tableManagementEnabled) {
                            if (quickPayNowEnabled) strings.quickModePayNowPill else strings.quickModePayLaterPill
                        } else {
                            null
                        },
                        badgeTestTag = if (!tableManagementEnabled) "home_quick_mode_pill" else null
                    )
                }

                if (activeOrders.isEmpty()) {
                    item(key = "home_empty_active", contentType = "empty_active") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = KadaiTheme.colors.surfaceWhite,
                            shadowElevation = kadaiCardElevation(isInteractive = false),
                            border = kadaiCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_orders),
                                    contentDescription = strings.emptyActiveOrders,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Text(
                                    text = strings.emptyActiveOrders,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = KadaiTheme.colors.filterCoffeeMuted,
                                    textAlign = TextAlign.Center
                                )
                                FilledTonalButton(
                                    onClick = onOpenNewOrder,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = KadaiTheme.colors.bananaLeafSoft,
                                        contentColor = KadaiTheme.colors.bananaLeaf
                                    ),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("home_empty_new_order_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.newOrder,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = activeOrders,
                        key = { it.id },
                        contentType = { "active_order" }
                    ) { order ->
                        val tableOrderNumber = if (order.typeEnum == OrderType.DINE_IN) {
                            tableOrderLabels[order.tableId]?.get(order.id)
                        } else {
                            null
                        }
                        val isStale = staleOrderIds.contains(order.id)
                        val staleDate = if (isStale) {
                            BusinessDayUtils.formatDisplayDate(
                                BusinessDayUtils.effectiveOrderBusinessDate(order, snapshot.profile)
                            )
                        } else {
                            ""
                        }
                        OrderSummaryCard(
                            order = order,
                            tableOrderNumber = tableOrderNumber,
                            strings = strings,
                            onClick = { onOpenOrderDetail(order.id) },
                            modifier = Modifier.animateItem(),
                            isStalePastCutoff = isStale,
                            staleBadgeText = if (isStale) strings.staleOrderBadge.format(staleDate) else "",
                            settleLabel = strings.settleActionLabel,
                            onQuickSettle = if (isStale) ({ onOpenPayment(order.id) }) else null,
                            tableManagementEnabled = tableManagementEnabled
                        )
                    }
                }
            }
        }
    }

    pendingSwitchTable?.let { targetTable ->
        val draftContextLabel = activeDraft?.let { draft ->
            when {
                draft.selectedTableName.isNotBlank() -> draft.selectedTableName
                draft.orderType == OrderType.DINE_IN -> strings.dineInLabel
                draft.orderType == OrderType.TAKEAWAY -> strings.takeawayLabel
                else -> strings.newOrder
            }
        }.orEmpty()
        AlertDialog(
            onDismissRequest = { pendingSwitchTable = null },
            title = {
                Text(
                    text = strings.switchTableDraftTitle.format(targetTable.name),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.switchTableDraftMessage.format(draftContextLabel, targetTable.name)
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingSwitchTable = null },
                    modifier = Modifier.testTag("home_switch_table_stay")
                ) {
                    Text(strings.stay, color = KadaiTheme.colors.filterCoffee)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingSwitchTable = null
                        onDiscardDraft()
                        onOpenTableNewOrder(targetTable)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KadaiTheme.colors.bananaLeaf,
                        contentColor = KadaiTheme.colors.onBananaLeaf
                    ),
                    modifier = Modifier.testTag("home_switch_table_confirm")
                ) {
                    Text(strings.switchTableDraftConfirm.format(targetTable.name))
                }
            }
        )
    }
}

@Composable
private fun LiveFloorTableTile(
    table: DiningTable,
    freeSeats: Int,
    chairStates: List<ChairState>,
    floorSummary: FloorTileSummary,
    linkedBadges: List<String>,
    strings: UiStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = table.totalSeats.toInt().coerceAtLeast(1)
    val isAllFree = freeSeats >= total
    val isFull = freeSeats <= 0
    val cardBg = when {
        isFull -> KadaiTheme.colors.turmericSoft
        !isAllFree -> KadaiTheme.colors.bananaLeafSoft
        else -> KadaiTheme.colors.surfaceWhite
    }
    val borderColor = when {
        isFull -> KadaiTheme.colors.turmeric
        !isAllFree -> KadaiTheme.colors.bananaLeaf.copy(alpha = 0.55f)
        else -> KadaiTheme.colors.steel
    }

    val summaryText = when {
        floorSummary.activeBillsCount > 1 ->
            strings.floorMultiBillsAndAmountShort.format(
                floorSummary.activeBillsCount,
                BusinessDayUtils.formatRupees(floorSummary.combinedTotalPaise)
            )
        floorSummary.activeBillsCount == 1 && floorSummary.elapsedMinutes != null ->
            strings.floorBillAndMinsShort.format(
                BusinessDayUtils.formatRupees(floorSummary.combinedTotalPaise),
                floorSummary.elapsedMinutes
            )
        floorSummary.activeBillsCount == 1 ->
            BusinessDayUtils.formatRupees(floorSummary.combinedTotalPaise)
        else ->
            strings.ofTotalSeats.format(freeSeats, total)
    }

    val haptics = rememberKadaiHaptics()
    val tileInteraction = remember { MutableInteractionSource() }
    val highlightColor = when {
        isFull -> KadaiTheme.colors.turmeric
        !isAllFree -> KadaiTheme.colors.bananaLeaf.copy(alpha = 0.55f)
        else -> null
    }

    Surface(
        onClick = {
            haptics.tick()
            onClick()
        },
        interactionSource = tileInteraction,
        shape = MaterialTheme.shapes.large,
        color = cardBg,
        shadowElevation = kadaiCardElevation(isSelected = !isAllFree),
        border = kadaiCardBorder(highlightColor = highlightColor, highlightWidth = 1.dp),
        modifier = modifier
            .tactilePressScale(tileInteraction)
            .testTag("home_floor_table_${table.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = table.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KadaiTheme.colors.filterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (linkedBadges.isNotEmpty()) {
                    Surface(
                        color = KadaiTheme.colors.turmericSoft,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, KadaiTheme.colors.turmeric)
                    ) {
                        Text(
                            text = linkedBadges.joinToString(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KadaiTheme.colors.filterCoffee,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (chairStates.isNotEmpty()) {
                val maxDots = 8
                val hasOverflow = chairStates.size > maxDots
                val visibleDots = if (hasOverflow) chairStates.take(maxDots - 1) else chairStates
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.testTag("home_floor_dots_${table.id}")
                ) {
                    visibleDots.forEach { state ->
                        val dotModifier = when (state.status) {
                            ChairOccupancyStatus.OCCUPIED_PRIMARY -> Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(KadaiTheme.colors.bananaLeaf)
                            ChairOccupancyStatus.OCCUPIED_LINKED -> Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(KadaiTheme.colors.turmeric)
                            ChairOccupancyStatus.FREE -> Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .border(1.2.dp, KadaiTheme.colors.steel, CircleShape)
                        }
                        Box(modifier = dotModifier)
                    }
                    if (hasOverflow) {
                        Text(
                            text = "+${chairStates.size - (maxDots - 1)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = KadaiTheme.colors.filterCoffeeMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = if (isFull) strings.fullLabel else strings.freeLabel.format(freeSeats),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = if (isFull) KadaiTheme.colors.filterCoffee else KadaiTheme.colors.bananaLeaf
            )
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = if (floorSummary.activeBillsCount > 0) KadaiTheme.colors.filterCoffee else KadaiTheme.colors.filterCoffeeMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val haptics = rememberKadaiHaptics()
    val cardInteraction = remember { MutableInteractionSource() }

    Surface(
        onClick = {
            haptics.tick()
            onClick()
        },
        interactionSource = cardInteraction,
        shape = MaterialTheme.shapes.large,
        color = KadaiTheme.colors.surfaceWhite,
        shadowElevation = kadaiCardElevation(),
        border = kadaiCardBorder(),
        modifier = modifier
            .tactilePressScale(cardInteraction)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconBg)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadaiTheme.colors.filterCoffeeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = KadaiTheme.colors.bananaLeaf,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
