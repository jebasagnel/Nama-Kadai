package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.i18n.UiStrings
import com.example.ui.RestaurantSnapshot
import com.example.ui.components.OrderSummaryCard
import com.example.ui.theme.BananaLeaf
import com.example.ui.theme.FilterCoffee
import com.example.ui.theme.FilterCoffeeMuted
import com.example.ui.theme.Steel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Turmeric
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
    val todayBizDate = BusinessDayUtils.currentBusinessDate(snapshot.profile)
    val completedToday = snapshot.completedOrders.filter { it.businessDate == todayBizDate }
    val salesTodayPaise = completedToday.sumOf { it.totalPaise }
    val activeOrders = snapshot.activeOrders
    val freeSeats = snapshot.freeSeats
    val totalSeats = snapshot.totalSeats

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                if (isWide) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KpiCard(
                            label = strings.kpiSalesToday,
                            value = BusinessDayUtils.formatRupees(salesTodayPaise),
                            onClick = onOpenSales,
                            modifier = Modifier.weight(1f),
                            testTag = "kpi_sales_today"
                        )
                        KpiCard(
                            label = strings.kpiOrdersCompleted,
                            value = completedToday.size.toString(),
                            onClick = { onOpenOrdersTab(true) },
                            modifier = Modifier.weight(1f),
                            testTag = "kpi_orders_completed"
                        )
                        KpiCard(
                            label = strings.kpiActiveOrders,
                            value = activeOrders.size.toString(),
                            onClick = { onOpenOrdersTab(false) },
                            modifier = Modifier.weight(1f),
                            testTag = "kpi_active_orders"
                        )
                        KpiCard(
                            label = strings.kpiSeatsFree,
                            value = strings.ofTotalSeats.format(freeSeats, totalSeats),
                            onClick = { onOpenOrdersTab(false) },
                            modifier = Modifier.weight(1f),
                            testTag = "kpi_seats_free"
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            KpiCard(
                                label = strings.kpiSalesToday,
                                value = BusinessDayUtils.formatRupees(salesTodayPaise),
                                onClick = onOpenSales,
                                modifier = Modifier.weight(1f),
                                testTag = "kpi_sales_today"
                            )
                            KpiCard(
                                label = strings.kpiOrdersCompleted,
                                value = completedToday.size.toString(),
                                onClick = { onOpenOrdersTab(true) },
                                modifier = Modifier.weight(1f),
                                testTag = "kpi_orders_completed"
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            KpiCard(
                                label = strings.kpiActiveOrders,
                                value = activeOrders.size.toString(),
                                onClick = { onOpenOrdersTab(false) },
                                modifier = Modifier.weight(1f),
                                testTag = "kpi_active_orders"
                            )
                            KpiCard(
                                label = strings.kpiSeatsFree,
                                value = strings.ofTotalSeats.format(freeSeats, totalSeats),
                                onClick = { onOpenOrdersTab(false) },
                                modifier = Modifier.weight(1f),
                                testTag = "kpi_seats_free"
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenNewOrder,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Turmeric,
                        contentColor = FilterCoffee
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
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

            item {
                Text(
                    text = strings.activeOrdersTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = FilterCoffee
                )
            }

            if (activeOrders.isEmpty()) {
                item {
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
                items(activeOrders, key = { it.id }) { order ->
                    val tableOrderNumber = if (order.typeEnum == OrderType.DINE_IN) {
                        snapshot.activeOrderLabelsForTable(order.tableId)[order.id]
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

@Composable
private fun KpiCard(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = SurfaceWhite,
        border = BorderStroke(1.dp, Steel),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = FilterCoffeeMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
