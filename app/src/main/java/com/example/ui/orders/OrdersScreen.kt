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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.i18n.UiStrings
import com.example.ui.MainViewModel
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.components.KadaiSegmentedTabs
import com.example.ui.components.OrderSummaryCard
import com.example.ui.components.SegmentedTabOption
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.util.BusinessDayUtils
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
                ord.customerName.contains(q, ignoreCase = true) ||
                ord.linkedSeats.any { it.tableName.contains(q, ignoreCase = true) }
        }
    }

    val selectedOrder = remember(snapshot.orders, selectedOrderId) {
        snapshot.orders.firstOrNull { it.id == selectedOrderId }
    }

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
                                onAfterCancel = { onSelectOrder(null) },
                                onOpenOrder = { onSelectOrder(it) }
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
                        onBack = { onSelectOrder(null) },
                        onOpenOrder = { onSelectOrder(it) }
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
            SegmentedTabOption(label = strings.tabCompleted, testTag = "orders_tab_completed")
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

            if (selectedTab == 1) {
                OutlinedButton(
                    onClick = onPickCompletedDate,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Steel),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SurfaceWhite,
                        contentColor = FilterCoffee
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.CalendarMonth,
                        contentDescription = null,
                        tint = BananaLeaf,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = BusinessDayUtils.formatDisplayDate(completedDate),
                        fontWeight = FontWeight.SemiBold
                    )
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
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, Steel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noOrdersFound,
                        style = MaterialTheme.typography.bodyLarge,
                        color = FilterCoffeeMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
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
