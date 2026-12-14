package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.data.model.DiningTable
import com.example.data.model.OrderType
import com.example.i18n.UiStrings
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.OrderSummaryCard
import com.example.ui.components.SectionHeaderWithAction
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.Chilli
import com.example.ui.theme.ChilliSoft
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Turmeric
import com.example.ui.theme.TurmericSoft
import com.example.util.BusinessDayUtils
import com.example.util.TrackScreenJankState
import com.example.util.TrackScrollJankState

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
    onDiscardDraft: () -> Unit = {}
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

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val activeDraft = ongoingDraft?.takeIf {
                    it.hasMeaningfulContent(tableManagementEnabled, quickPayNowEnabled)
                }
                if (activeDraft != null) {
                    item(key = "home_unfinished_draft_card", contentType = "unfinished_draft") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = TurmericSoft,
                            border = BorderStroke(1.dp, BananaLeaf.copy(alpha = 0.45f)),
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
                                            .background(BananaLeafSoft)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.ReceiptLong,
                                            contentDescription = null,
                                            tint = BananaLeaf,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.unfinishedOrderTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = FilterCoffee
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
                                            color = FilterCoffeeMuted,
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
                                            color = Chilli,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = onResumeDraft,
                                        colors = ButtonDefaults.buttonColors(containerColor = BananaLeaf),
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
                            iconBg = TurmericSoft,
                            iconTint = FilterCoffee,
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
                                iconBg = BananaLeafSoft,
                                iconTint = BananaLeaf,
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
                                iconBg = BananaLeafSoft,
                                iconTint = BananaLeaf,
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
                            color = ChilliSoft,
                            border = BorderStroke(1.dp, Chilli.copy(alpha = 0.4f)),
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
                                    tint = Chilli,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.staleOrdersBannerTitle.format(staleOrders.size),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Chilli,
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

                                LiveFloorTableTile(
                                    table = table,
                                    freeSeats = free,
                                    linkedBadges = linkedOwnerBadges,
                                    strings = strings,
                                    onClick = {
                                        if (targetOrderId != null) {
                                            onOpenOrderDetail(targetOrderId)
                                        } else {
                                            onOpenNewOrder()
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
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Steel),
                            modifier = Modifier.fillMaxWidth()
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
                                    color = FilterCoffeeMuted,
                                    textAlign = TextAlign.Center
                                )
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
}

@Composable
private fun LiveFloorTableTile(
    table: DiningTable,
    freeSeats: Int,
    linkedBadges: List<String>,
    strings: UiStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = table.totalSeats.toInt().coerceAtLeast(1)
    val isAllFree = freeSeats >= total
    val isFull = freeSeats <= 0
    val cardBg = when {
        isFull -> TurmericSoft
        !isAllFree -> BananaLeafSoft
        else -> SurfaceWhite
    }
    val borderColor = when {
        isFull -> Turmeric
        !isAllFree -> BananaLeaf.copy(alpha = 0.55f)
        else -> Steel
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clickable(onClick = onClick)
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
                    color = FilterCoffee,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (linkedBadges.isNotEmpty()) {
                    Surface(
                        color = TurmericSoft,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Turmeric)
                    ) {
                        Text(
                            text = linkedBadges.joinToString(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = FilterCoffee,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = if (isFull) strings.fullLabel else strings.freeLabel.format(freeSeats),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = if (isFull) FilterCoffee else BananaLeaf
            )
            Text(
                text = strings.ofTotalSeats.format(freeSeats, total),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = FilterCoffeeMuted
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
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = modifier
            .clickable(onClick = onClick)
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
                    color = FilterCoffeeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = BananaLeaf,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
