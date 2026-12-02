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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OrderType
import com.example.i18n.UiStrings
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.KadaiPillSearchBar
import com.example.ui.components.OrderSummaryCard
import com.example.ui.components.SectionHeaderWithAction
import com.example.ui.theme.AppIcons
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.BananaLeafSoft
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Turmeric
import com.example.ui.theme.TurmericSoft
import com.example.util.BusinessDayUtils

@Composable
fun HomeScreen(
    snapshot: RestaurantSnapshot,
    strings: UiStrings,
    onOpenNewOrder: () -> Unit,
    onOpenSales: () -> Unit,
    onOpenOrdersTab: (completedTab: Boolean) -> Unit,
    onOpenOrderDetail: (String) -> Unit
) {
    val todayBizDate = remember(snapshot.profile) {
        BusinessDayUtils.currentBusinessDate(snapshot.profile)
    }
    val completedToday = remember(snapshot.orders, todayBizDate) {
        snapshot.completedOrders.filter { it.businessDate == todayBizDate }
    }
    val salesTodayPaise = remember(completedToday) {
        completedToday.sumOf { it.totalPaise }
    }
    val activeOrders = remember(snapshot.orders) { snapshot.activeOrders }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filteredActiveOrders = remember(activeOrders, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            activeOrders
        } else {
            activeOrders.filter { ord ->
                ord.tableName.contains(q, ignoreCase = true) ||
                    ord.takeawayCode.contains(q, ignoreCase = true) ||
                    ord.customerName.contains(q, ignoreCase = true) ||
                    ord.linkedSeats.any { it.tableName.contains(q, ignoreCase = true) }
            }
        }
    }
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

    var hideSalesToday by rememberSaveable { mutableStateOf(false) }
    val salesValueDisplay = remember(hideSalesToday, salesTodayPaise, strings) {
        if (hideSalesToday) {
            strings.salesHiddenMask
        } else {
            BusinessDayUtils.formatRupees(salesTodayPaise)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "home_quick_search_row", contentType = "quick_search_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KadaiPillSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = strings.searchOrdersHint,
                            clearDescription = strings.clearSearchDesc,
                            inputTestTag = "home_search_input",
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = Turmeric,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenNewOrder)
                                .semantics { contentDescription = strings.newOrder }
                                .testTag("home_quick_new_order_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = FilterCoffee,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                if (searchQuery.isBlank()) {
                    item(key = "home_kpi_grid", contentType = "kpi_grid") {
                        if (isWide) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max)
                            ) {
                                SalesKpiCard(
                                    label = strings.kpiSalesToday,
                                    value = salesValueDisplay,
                                    isHidden = hideSalesToday,
                                    toggleDescription = if (hideSalesToday) strings.showSalesDesc else strings.hideSalesDesc,
                                    onToggleVisibility = { hideSalesToday = !hideSalesToday },
                                    onClick = onOpenSales,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                KpiCard(
                                    label = strings.kpiOrdersCompleted,
                                    value = completedToday.size.toString(),
                                    icon = AppIcons.ReceiptLong,
                                    iconBg = BananaLeafSoft,
                                    iconTint = BananaLeaf,
                                    onClick = { onOpenOrdersTab(true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    testTag = "kpi_orders_completed"
                                )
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
                                        label = strings.kpiSalesToday,
                                        value = salesValueDisplay,
                                        isHidden = hideSalesToday,
                                        toggleDescription = if (hideSalesToday) strings.showSalesDesc else strings.hideSalesDesc,
                                        onToggleVisibility = { hideSalesToday = !hideSalesToday },
                                        onClick = onOpenSales,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                    KpiCard(
                                        label = strings.kpiOrdersCompleted,
                                        value = completedToday.size.toString(),
                                        icon = AppIcons.ReceiptLong,
                                        iconBg = BananaLeafSoft,
                                        iconTint = BananaLeaf,
                                        onClick = { onOpenOrdersTab(true) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        testTag = "kpi_orders_completed"
                                    )
                                }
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
                                }
                            }
                        }
                    }

                    item(key = "home_new_order_cta", contentType = "new_order_cta") {
                        Button(
                            onClick = onOpenNewOrder,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Turmeric,
                                contentColor = FilterCoffee
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("home_new_order_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.newOrder,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item(key = "home_section_header", contentType = "section_header") {
                    SectionHeaderWithAction(
                        title = if (searchQuery.isBlank()) {
                            strings.activeOrdersTitle
                        } else {
                            "${strings.activeOrdersTitle} (${filteredActiveOrders.size})"
                        },
                        actionLabel = strings.viewAll,
                        onActionClick = { onOpenOrdersTab(false) },
                        actionTestTag = "home_view_all_orders"
                    )
                }

                if (filteredActiveOrders.isEmpty()) {
                    item(key = "home_empty_active", contentType = "empty_active") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, Steel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (searchQuery.isBlank()) {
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
                            } else {
                                Text(
                                    text = strings.noOrdersFound,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = FilterCoffeeMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredActiveOrders,
                        key = { it.id },
                        contentType = { "active_order" }
                    ) { order ->
                        val tableOrderNumber = if (order.typeEnum == OrderType.DINE_IN) {
                            tableOrderLabels[order.tableId]?.get(order.id)
                        } else {
                            null
                        }
                        OrderSummaryCard(
                            order = order,
                            tableOrderNumber = tableOrderNumber,
                            strings = strings,
                            onClick = { onOpenOrderDetail(order.id) }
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
    isHidden: Boolean,
    toggleDescription: String,
    onToggleVisibility: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("kpi_sales_today")
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, top = 6.dp, end = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BananaLeafSoft)
                    ) {
                        Icon(
                            imageVector = AppIcons.Payments,
                            contentDescription = null,
                            tint = BananaLeaf,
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
                IconButton(
                    onClick = onToggleVisibility,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_sales_visibility_toggle")
                ) {
                    Icon(
                        imageVector = if (isHidden) AppIcons.VisibilityOff else AppIcons.Visibility,
                        contentDescription = toggleDescription,
                        tint = FilterCoffeeMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = BananaLeaf,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp)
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
