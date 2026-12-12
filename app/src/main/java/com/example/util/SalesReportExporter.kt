package com.example.util

import com.example.data.model.DailyAnalytics
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.RestaurantOrder
import com.example.data.model.RestaurantProfile
import java.util.Locale

enum class SalesOrderTypeFilter {
    ALL,
    DINE_IN,
    TAKEAWAY
}

enum class SalesPaymentFilter {
    ALL,
    CASH,
    UPI
}

data class SalesGrossBreakdown(
    val grossSubtotalPaise: Long,
    val discountPaise: Long,
    val finalTotalPaise: Long
)

data class SalesSummaryLabels(
    val title: String,
    val totalSales: String,
    val orders: String,
    val avgBill: String,
    val discount: String,
    val paymentSplit: String,
    val orderTypeSplit: String,
    val cash: String,
    val upi: String,
    val dineIn: String,
    val takeaway: String,
    val topItems: String,
    val filters: String,
    val noOrders: String
)

object SalesReportExporter {

    fun filterOrdersByCriteria(
        orders: List<RestaurantOrder>,
        orderTypeFilter: SalesOrderTypeFilter,
        paymentFilter: SalesPaymentFilter
    ): List<RestaurantOrder> {
        if (orderTypeFilter == SalesOrderTypeFilter.ALL && paymentFilter == SalesPaymentFilter.ALL) {
            return orders
        }
        return orders.filter { order ->
            val typeMatch = when (orderTypeFilter) {
                SalesOrderTypeFilter.ALL -> true
                SalesOrderTypeFilter.DINE_IN -> order.typeEnum == OrderType.DINE_IN
                SalesOrderTypeFilter.TAKEAWAY -> order.typeEnum == OrderType.TAKEAWAY
            }
            val payMatch = when (paymentFilter) {
                SalesPaymentFilter.ALL -> true
                SalesPaymentFilter.CASH -> order.paymentEnum == PaymentMethod.CASH
                SalesPaymentFilter.UPI -> order.paymentEnum == PaymentMethod.UPI
            }
            typeMatch && payMatch
        }
    }

    fun matchingCompletedOrdersInRange(
        orders: List<RestaurantOrder>,
        profile: RestaurantProfile?,
        startDate: String,
        endDate: String,
        orderTypeFilter: SalesOrderTypeFilter,
        paymentFilter: SalesPaymentFilter
    ): List<RestaurantOrder> {
        val from = minOf(startDate, endDate)
        val to = maxOf(startDate, endDate)
        return filterOrdersByCriteria(orders, orderTypeFilter, paymentFilter)
            .filter { order ->
                if (order.statusEnum != OrderStatus.COMPLETED) return@filter false
                val bizDate = BusinessDayUtils.effectiveOrderBusinessDate(order, profile)
                bizDate in from..to
            }
            .sortedWith(
                compareBy<RestaurantOrder> { BusinessDayUtils.effectiveOrderBusinessDate(it, profile) }
                    .thenBy { it.createdAt?.seconds ?: 0L }
                    .thenBy { it.takeawayNumber }
                    .thenBy { it.id }
            )
    }

    fun computeGrossBreakdown(completedOrders: List<RestaurantOrder>): SalesGrossBreakdown {
        var gross = 0L
        var finalTotal = 0L
        for (order in completedOrders) {
            val lineSum = order.lines.sumOf { it.lineTotalPaise }
            gross += if (order.lines.isNotEmpty()) lineSum else order.totalPaise
            finalTotal += order.totalPaise
        }
        val discount = (gross - finalTotal).coerceAtLeast(0L)
        return SalesGrossBreakdown(
            grossSubtotalPaise = gross,
            discountPaise = discount,
            finalTotalPaise = finalTotal
        )
    }

    fun formatTokenSpan(orders: List<RestaurantOrder>, orderType: OrderType): String {
        val prefix = if (orderType == OrderType.DINE_IN) "D" else "T"
        val nums = orders
            .asSequence()
            .filter { it.typeEnum == orderType && it.takeawayNumber > 0L }
            .map { it.takeawayNumber }
            .sorted()
            .toList()
        if (nums.isEmpty()) return ""
        val first = "$prefix-%03d".format(Locale.US, nums.first())
        val last = "$prefix-%03d".format(Locale.US, nums.last())
        return if (first == last) first else "$first–$last"
    }

    fun buildSalesCsvFileName(
        restaurantName: String,
        startDate: String,
        endDate: String
    ): String {
        val slug = ExportFileUtils.sanitizeFileSegment(restaurantName, fallback = "kadaiorder", maxLength = 24)
        val from = minOf(startDate, endDate)
        val to = maxOf(startDate, endDate)
        val datePart = if (from == to) from else "${from}_to_${to}"
        return "${slug}_sales_${datePart}.csv"
    }

    fun buildClosingSummaryText(
        restaurantName: String,
        startDate: String,
        endDate: String,
        analytics: DailyAnalytics,
        matchingOrders: List<RestaurantOrder>,
        orderTypeFilter: SalesOrderTypeFilter,
        paymentFilter: SalesPaymentFilter,
        labels: SalesSummaryLabels
    ): String {
        val from = minOf(startDate, endDate)
        val to = maxOf(startDate, endDate)
        val dateText = if (from == to) {
            BusinessDayUtils.formatDisplayDate(from)
        } else {
            "${BusinessDayUtils.formatDisplayDate(from)} – ${BusinessDayUtils.formatDisplayDate(to)}"
        }
        val shopHeader = restaurantName.trim().ifBlank { "KadaiOrder" }
        val activeFilters = buildList {
            when (orderTypeFilter) {
                SalesOrderTypeFilter.DINE_IN -> add(labels.dineIn)
                SalesOrderTypeFilter.TAKEAWAY -> add(labels.takeaway)
                SalesOrderTypeFilter.ALL -> Unit
            }
            when (paymentFilter) {
                SalesPaymentFilter.CASH -> add(labels.cash)
                SalesPaymentFilter.UPI -> add(labels.upi)
                SalesPaymentFilter.ALL -> Unit
            }
        }
        val gross = computeGrossBreakdown(matchingOrders)
        val sb = StringBuilder(512)
        sb.append("*").append(shopHeader).append(" — ").append(labels.title).append("*\n")
        sb.append(dateText).append('\n')
        if (activeFilters.isNotEmpty()) {
            sb.append(labels.filters).append(": ").append(activeFilters.joinToString(" · ")).append('\n')
        }
        sb.append("--------------------\n")
        if (analytics.ordersCompleted == 0) {
            sb.append(labels.noOrders)
            return sb.toString().trimEnd()
        }
        sb.append(labels.totalSales).append(": *")
            .append(BusinessDayUtils.formatRupees(analytics.totalSalesPaise)).append("*\n")
        sb.append(labels.orders).append(": ").append(analytics.ordersCompleted).append('\n')
        sb.append(labels.avgBill).append(": ")
            .append(BusinessDayUtils.formatRupees(analytics.averageBillPaise)).append('\n')
        if (gross.discountPaise > 0L) {
            sb.append(labels.discount).append(": -")
                .append(BusinessDayUtils.formatRupees(gross.discountPaise)).append('\n')
        }

        sb.append('\n').append(labels.paymentSplit).append('\n')
        sb.append("• ").append(labels.cash).append(": ")
            .append(BusinessDayUtils.formatRupees(analytics.cashSalesPaise))
            .append(" (").append(analytics.cashOrdersCount).append(")\n")
        sb.append("• ").append(labels.upi).append(": ")
            .append(BusinessDayUtils.formatRupees(analytics.upiSalesPaise))
            .append(" (").append(analytics.upiOrdersCount).append(")\n")

        val dineSpan = formatTokenSpan(matchingOrders, OrderType.DINE_IN)
        val takeSpan = formatTokenSpan(matchingOrders, OrderType.TAKEAWAY)
        sb.append('\n').append(labels.orderTypeSplit).append('\n')
        sb.append("• ").append(labels.dineIn).append(": ")
            .append(BusinessDayUtils.formatRupees(analytics.dineInSalesPaise))
            .append(" (").append(analytics.dineInOrdersCount)
            .append(if (dineSpan.isNotEmpty()) ", $dineSpan" else "")
            .append(")\n")
        sb.append("• ").append(labels.takeaway).append(": ")
            .append(BusinessDayUtils.formatRupees(analytics.takeawaySalesPaise))
            .append(" (").append(analytics.takeawayOrdersCount)
            .append(if (takeSpan.isNotEmpty()) ", $takeSpan" else "")
            .append(")\n")

        val topItems = analytics.itemSales.take(5)
        if (topItems.isNotEmpty()) {
            sb.append('\n').append(labels.topItems).append('\n')
            topItems.forEachIndexed { idx, item ->
                sb.append(idx + 1).append(". ").append(item.itemName)
                    .append(" ×").append(item.quantity)
                    .append(" — ").append(BusinessDayUtils.formatRupees(item.totalPaise))
                    .append('\n')
            }
        }
        return sb.toString().trimEnd()
    }

    fun buildSalesCsv(
        orders: List<RestaurantOrder>,
        profile: RestaurantProfile?
    ): String {
        val sb = StringBuilder(orders.size * 96 + 160)
        sb.append("Date,Token/Bill,Order Type,Table,Customer,Payment Mode,Items Count,Items,Gross Subtotal (INR),Discount (INR),Final Total (INR),Status\r\n")
        for (order in orders) {
            val bizDate = BusinessDayUtils.effectiveOrderBusinessDate(order, profile)
            val token = when (order.typeEnum) {
                OrderType.DINE_IN -> order.dineInTokenLabel()
                OrderType.TAKEAWAY -> order.takeawayCode.trim().ifBlank {
                    if (order.takeawayNumber > 0L) "T-%03d".format(Locale.US, order.takeawayNumber) else ""
                }
            }
            val orderTypeLabel = if (order.typeEnum == OrderType.DINE_IN) "Dine-In" else "Takeaway"
            val tableLabel = if (order.typeEnum == OrderType.DINE_IN) order.formattedTableDisplay() else ""
            val itemsSummary = order.lines.joinToString("; ") { line ->
                "${line.itemName} x${line.quantity}"
            }
            val grossPaise = if (order.lines.isNotEmpty()) {
                order.lines.sumOf { it.lineTotalPaise }
            } else {
                order.totalPaise
            }
            val discountPaise = (grossPaise - order.totalPaise).coerceAtLeast(0L)

            sb.append(escapeCsvText(bizDate)).append(',')
            sb.append(escapeCsvText(token)).append(',')
            sb.append(escapeCsvText(orderTypeLabel)).append(',')
            sb.append(escapeCsvText(tableLabel)).append(',')
            sb.append(escapeCsvText(order.customerName)).append(',')
            sb.append(escapeCsvText(order.paymentEnum.wireValue)).append(',')
            sb.append(order.totalItemsCount).append(',')
            sb.append(escapeCsvText(itemsSummary)).append(',')
            sb.append(formatCsvRupees(grossPaise)).append(',')
            sb.append(formatCsvRupees(discountPaise)).append(',')
            sb.append(formatCsvRupees(order.totalPaise)).append(',')
            sb.append(escapeCsvText(order.status)).append("\r\n")
        }
        return sb.toString()
    }

    private fun formatCsvRupees(paise: Long): String {
        val rupees = paise / 100L
        val rem = kotlin.math.abs(paise % 100L)
        return String.format(Locale.US, "%d.%02d", rupees, rem)
    }

    /**
     * RFC-4180 CSV escaping with spreadsheet formula-injection neutralization for text cells.
     */
    internal fun escapeCsvText(value: String): String {
        val safe = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        val needsQuotes = safe.contains(',') || safe.contains('"') || safe.contains('\n') || safe.contains('\r')
        return if (needsQuotes) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }
}
