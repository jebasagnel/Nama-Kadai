package com.example.ui.orders

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.i18n.UiStrings
import com.example.kds.KitchenTicket
import com.example.kds.TicketStatus
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.LocalFloatingBottomBarInset
import com.example.ui.components.OrderSummaryCard
import com.example.ui.components.SegmentedTabOption
import com.example.ui.components.kadaiCardBorder
import com.example.ui.components.kadaiCardElevation
import com.example.ui.kds.kitchenProgressSummary
import com.example.ui.theme.AppIcons
import com.example.ui.theme.KadaiTheme
import com.example.util.BusinessDayUtils
import com.example.util.TrackScreenJankState
import com.example.util.TrackScrollJankState
import java.util.Calendar
import java.util.Locale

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
    val tableManagementEnabled by viewModel.tableManagementEnabled.collectAsStateWithLifecycle()
    val currentBizDate by viewModel.currentBusinessDate.collectAsStateWithLifecycle()
    val kdsConfig by viewModel.kdsConfig.collectAsStateWithLifecycle()
    val kitchenTickets by viewModel.kitchenTickets.collectAsStateWithLifecycle()
    val ticketsByOrderId = remember(kdsConfig.kdsEnabled, kitchenTickets) {
        if (!kdsConfig.kdsEnabled) emptyMap() else kitchenTickets.associateBy { it.orderId }
    }

    var selectedTab by remember(initialTabCompleted) { mutableIntStateOf(if (initialTabCompleted) 1 else 0) }
    var searchQuery by remember { mutableStateOf("") }
    var trackedBizDate by remember { mutableStateOf(currentBizDate) }
    var completedDate by remember { mutableStateOf(currentBizDate) }

    LaunchedEffect(currentBizDate) {
        if (currentBizDate != trackedBizDate) {
            if (completedDate == trackedBizDate) {
                completedDate = currentBizDate
            }
            trackedBizDate = currentBizDate
        }
    }

    val ordersForTab = remember(snapshot.orders, snapshot.profile, selectedTab, searchQuery, completedDate, tableManagementEnabled, strings.dineInLabel) {
        val base = when (selectedTab) {
            0 -> snapshot.activeOrders
            1 -> snapshot.completedOrders.filter {
                BusinessDayUtils.effectiveOrderBusinessDate(it, snapshot.profile) == completedDate
            }
            else -> snapshot.cancelledOrders.filter {
                BusinessDayUtils.effectiveOrderBusinessDate(it, snapshot.profile) == completedDate
            }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) base else base.filter { ord ->
            ord.tableName.contains(q, ignoreCase = true) ||
                ord.takeawayCode.contains(q, ignoreCase = true) ||
                ord.customerName.contains(q, ignoreCase = true) ||
                (ord.typeEnum == OrderType.DINE_IN && ord.tableName.isBlank() && strings.dineInLabel.contains(q, ignoreCase = true)) ||
                (tableManagementEnabled && ord.linkedSeats.any { it.tableName.contains(q, ignoreCase = true) })
        }
    }

    val staleActiveIds = remember(snapshot.orders, snapshot.profile, currentBizDate) {
        snapshot.activeOrders
            .asSequence()
            .filter { BusinessDayUtils.isOrderPastBusinessDayCutoff(it, snapshot.profile, currentBizDate) }
            .map { it.id }
            .toSet()
    }

    val selectedOrder = remember(snapshot.orders, selectedOrderId) {
        snapshot.orders.firstOrNull { it.id == selectedOrderId }
    }

    TrackScreenJankState("Orders", ordersForTab.size)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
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
                            staleActiveIds = staleActiveIds,
                            selectedTab = selectedTab,
                            onTabChange = { selectedTab = it },
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            completedDate = completedDate,
                            onPickCompletedDate = {
                                showDatePicker(context, completedDate) { completedDate = it }
                            },
                            selectedOrderId = selectedOrderId,
                            tableManagementEnabled = tableManagementEnabled,
                            ticketsByOrderId = ticketsByOrderId,
                            strings = strings,
                            onOrderClick = { onSelectOrder(it) },
                            onQuickSettle = onOpenPayment
                        )
                    }
                    VerticalDivider(
                        color = KadaiTheme.colors.steel,
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 8.dp)
                    )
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
                                onAfterCancel = { onSelectOrder(null) },
                                onOpenOrder = { onSelectOrder(it) }
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = strings.selectOrderPrompt,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = KadaiTheme.colors.filterCoffeeMuted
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
                        onBack = { onSelectOrder(null) },
                        onOpenOrder = { onSelectOrder(it) }
                    )
                } else {
                    OrdersListContent(
                        snapshot = snapshot,
                        orders = ordersForTab,
                        staleActiveIds = staleActiveIds,
                        selectedTab = selectedTab,
                        onTabChange = { selectedTab = it },
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        completedDate = completedDate,
                        onPickCompletedDate = {
                            showDatePicker(context, completedDate) { completedDate = it }
                        },
                        selectedOrderId = null,
                        tableManagementEnabled = tableManagementEnabled,
                        ticketsByOrderId = ticketsByOrderId,
                        strings = strings,
                        onOrderClick = { onSelectOrder(it) },
                        onQuickSettle = onOpenPayment
                    )
                }
            }
        }
    }
}

@Composable
private fun OrdersListContent(
    snapshot: RestaurantSnapshot,
    orders: List<RestaurantOrder>,
    staleActiveIds: Set<String>,
    selectedTab: Int,
    onTabChange: (Int) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    completedDate: String,
    onPickCompletedDate: () -> Unit,
    selectedOrderId: String?,
    tableManagementEnabled: Boolean,
    ticketsByOrderId: Map<String, KitchenTicket>,
    strings: UiStrings,
    onOrderClick: (String) -> Unit,
    onQuickSettle: (String) -> Unit
) {
    val activeLabelsByTable = remember(snapshot.orders) {
        snapshot.activeOrders
            .asSequence()
            .filter { it.typeEnum == OrderType.DINE_IN && it.tableId.isNotBlank() }
            .map { it.tableId }
            .distinct()
            .associateWith { snapshot.activeOrderLabelsForTable(it) }
    }

    val tabOptions = remember(strings) {
        listOf(
            SegmentedTabOption(label = strings.tabActive, testTag = "orders_tab_active"),
            SegmentedTabOption(label = strings.tabCompleted, testTag = "orders_tab_completed"),
            SegmentedTabOption(label = strings.tabCancelled, testTag = "orders_tab_cancelled")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KadaiSegmentedTabs(
                options = tabOptions,
                selectedIndex = selectedTab,
                onSelect = onTabChange
            )

            KadaiPillSearchBar(
                query = searchQuery,
                onQueryChange = onSearchChange,
                placeholder = strings.searchOrdersHint,
                clearDescription = strings.clearSearchDesc,
                inputTestTag = "orders_search_input",
                modifier = Modifier.fillMaxWidth()
            )

            if (selectedTab == 1 || selectedTab == 2) {
                OutlinedButton(
                    onClick = onPickCompletedDate,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, KadaiTheme.colors.steel),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KadaiTheme.colors.surfaceWhite,
                        contentColor = KadaiTheme.colors.filterCoffee
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("orders_date_picker_button")
                ) {
                    Icon(
                        imageVector = AppIcons.CalendarMonth,
                        contentDescription = null,
                        tint = KadaiTheme.colors.bananaLeaf,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = BusinessDayUtils.formatDisplayDate(completedDate),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (selectedTab == 2) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = KadaiTheme.colors.chilliSoft,
                    border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("orders_cancelled_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.ErrorOutline,
                            contentDescription = null,
                            tint = KadaiTheme.colors.chilli,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.cancelledExcludedBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = KadaiTheme.colors.chilli
                        )
                    }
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
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = KadaiTheme.colors.surfaceWhite,
                    shadowElevation = kadaiCardElevation(isInteractive = false),
                    border = kadaiCardBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noOrdersFound,
                        style = MaterialTheme.typography.bodyLarge,
                        color = KadaiTheme.colors.filterCoffeeMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            val listState = rememberLazyListState()
            TrackScrollJankState("orders_list", listState)
            val staleCountInTab = remember(orders, staleActiveIds, selectedTab) {
                if (selectedTab == 0) orders.count { staleActiveIds.contains(it.id) } else 0
            }

            val floatingBottomInset = LocalFloatingBottomBarInset.current
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 14.dp,
                    top = 4.dp,
                    end = 14.dp,
                    bottom = 20.dp + floatingBottomInset
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (staleCountInTab > 0) {
                    item(key = "orders_stale_banner", contentType = "stale_banner") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = KadaiTheme.colors.chilliSoft,
                            border = BorderStroke(1.dp, KadaiTheme.colors.chilli.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                    text = strings.staleOrdersBannerTitle.format(staleCountInTab),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KadaiTheme.colors.chilli,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                items(
                    items = orders,
                    key = { it.id },
                    contentType = { "order_summary" }
                ) { order ->
                    val labelNum = if (order.typeEnum == OrderType.DINE_IN && order.statusEnum == OrderStatus.ORDERED) {
                        activeLabelsByTable[order.tableId]?.get(order.id)
                    } else {
                        null
                    }
                    val isStale = selectedTab == 0 && staleActiveIds.contains(order.id)
                    val staleDate = if (isStale) {
                        BusinessDayUtils.formatDisplayDate(
                            BusinessDayUtils.effectiveOrderBusinessDate(order, snapshot.profile)
                        )
                    } else {
                        ""
                    }
                    val linkedTicket = if (selectedTab == 0) ticketsByOrderId[order.id] else null
                    val kdsBadgeAlert = linkedTicket?.hasUnackedChefCancellation == true
                    val kdsBadgeReady = linkedTicket?.status == TicketStatus.READY
                    val kdsBadgeText = when {
                        linkedTicket == null -> ""
                        kdsBadgeAlert -> strings.kdsChefCancelledTitle
                        else -> "${strings.kdsRoleKitchen}: ${kitchenProgressSummary(linkedTicket, strings)}"
                    }
                    OrderSummaryCard(
                        order = order,
                        tableOrderNumber = labelNum,
                        strings = strings,
                        selected = order.id == selectedOrderId,
                        onClick = { onOrderClick(order.id) },
                        modifier = Modifier.animateItem(),
                        isStalePastCutoff = isStale,
                        staleBadgeText = if (isStale) strings.staleOrderBadge.format(staleDate) else "",
                        settleLabel = strings.settleActionLabel,
                        onQuickSettle = if (isStale) ({ onQuickSettle(order.id) }) else null,
                        tableManagementEnabled = tableManagementEnabled,
                        isCancelled = order.statusEnum == OrderStatus.CANCELLED,
                        cancelledBadgeText = strings.statusCancelled,
                        kdsBadgeText = kdsBadgeText,
                        kdsBadgeAlert = kdsBadgeAlert,
                        kdsBadgeReady = kdsBadgeReady
                    )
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
    val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
        .filterIsInstance<android.app.Activity>()
        .firstOrNull()
    if (activity == null || activity.isFinishing || activity.isDestroyed) return

    val parts = currentIsoDate.split("-")
    val cal = Calendar.getInstance(Locale.US)
    val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
    val day = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)

    runCatching {
        DatePickerDialog(
            activity,
            { _, y, m, d ->
                onPicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
            },
            year,
            month,
            day
        ).show()
    }
}
