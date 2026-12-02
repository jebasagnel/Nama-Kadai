package com.example

import com.example.data.model.ChairOccupancyStatus
import com.example.data.model.DiningTable
import com.example.data.model.LinkedSeat
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.RestaurantOrder
import com.example.data.model.buildChairId
import com.example.data.model.buildChairLabel
import com.example.data.model.shortTableBadge
import com.example.ui.RestaurantSnapshot
import com.example.util.BusinessDayUtils
import com.example.util.QrCodeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class ExampleUnitTest {

    @Test
    fun `indian rupee formatting uses lakhs grouping`() {
        assertEquals("₹45", BusinessDayUtils.formatRupees(4500))
        assertEquals("₹12,340", BusinessDayUtils.formatRupees(1234000))
        assertEquals("₹1,25,600.50", BusinessDayUtils.formatRupees(12560050))
    }

    @Test
    fun `parse rupees to paise validates inputs`() {
        assertEquals(2500L, BusinessDayUtils.parseRupeesToPaise("25"))
        assertEquals(2550L, BusinessDayUtils.parseRupeesToPaise("25.5"))
        assertEquals(19999L, BusinessDayUtils.parseRupeesToPaise("199.99"))
        assertNull(BusinessDayUtils.parseRupeesToPaise("0"))
        assertNull(BusinessDayUtils.parseRupeesToPaise("-10"))
        assertNull(BusinessDayUtils.parseRupeesToPaise("abc"))
    }

    @Test
    fun `late closing counts 12_30 AM inside previous business day`() {
        val cal = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.MARCH, 15, 0, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Shop closes at 2:00 AM (120 minutes after midnight)
        val bizDate = BusinessDayUtils.computeBusinessDate(cal.timeInMillis, 120)
        assertEquals("2026-03-14", bizDate)
    }

    @Test
    fun `after closing cutoff belongs to new business day`() {
        val cal = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.MARCH, 15, 2, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val bizDate = BusinessDayUtils.computeBusinessDate(cal.timeInMillis, 120)
        assertEquals("2026-03-15", bizDate)
    }

    @Test
    fun `upi id validation accepts valid handles and rejects invalid ones`() {
        assertTrue(QrCodeUtils.isValidUpiId("saravanabhavan@okicici"))
        assertTrue(QrCodeUtils.isValidUpiId("9876543210@ybl"))
        assertFalse(QrCodeUtils.isValidUpiId("invalid-no-at"))
        assertFalse(QrCodeUtils.isValidUpiId("a@b"))
    }

    @Test
    fun `date range helpers return inclusive span and bounded list`() {
        assertEquals(5, BusinessDayUtils.daysCountInclusive("2026-03-10", "2026-03-14"))
        assertEquals(
            listOf("2026-03-10", "2026-03-11", "2026-03-12"),
            BusinessDayUtils.datesBetween("2026-03-10", "2026-03-12")
        )
    }

    @Test
    fun `shortTableBadge formats numbered and named tables cleanly`() {
        assertEquals("T1", shortTableBadge("Table 1"))
        assertEquals("T12", shortTableBadge("table 12"))
        assertEquals("Patio", shortTableBadge("Patio"))
    }

    @Test
    fun `linked seats occupy target chairs with primary badge and free together on settle or cancel`() {
        val t1 = DiningTable(id = "t1", name = "Table 1", totalSeats = 4, occupiedSeats = 2)
        val t3 = DiningTable(id = "t3", name = "Table 3", totalSeats = 4, occupiedSeats = 2)
        val t4 = DiningTable(id = "t4", name = "Table 4", totalSeats = 2, occupiedSeats = 1)

        val primaryOrder = RestaurantOrder(
            id = "ord1",
            requestId = "ord1",
            orderType = OrderType.DINE_IN.name,
            status = OrderStatus.ORDERED.name,
            tableId = "t1",
            tableName = "Table 1",
            peopleCount = 5L,
            linkedSeats = listOf(
                LinkedSeat(tableId = "t3", tableName = "Table 3", chairId = buildChairId("t3", 1), chairLabel = buildChairLabel(1)),
                LinkedSeat(tableId = "t3", tableName = "Table 3", chairId = buildChairId("t3", 3), chairLabel = buildChairLabel(3)),
                LinkedSeat(tableId = "t4", tableName = "Table 4", chairId = buildChairId("t4", 0), chairLabel = buildChairLabel(0))
            )
        )

        val allocMap = primaryOrder.effectiveAllocations().associate { it.tableId to it.seatsCount }
        assertEquals(2L, allocMap["t1"])
        assertEquals(2L, allocMap["t3"])
        assertEquals(1L, allocMap["t4"])
        assertEquals(2L, primaryOrder.primarySeatsCount())
        assertTrue(primaryOrder.isMergedTableOrder)

        val activeSnapshot = RestaurantSnapshot(
            profile = null,
            categories = emptyList(),
            items = emptyList(),
            tables = listOf(t1, t3, t4),
            orders = listOf(primaryOrder)
        )
        val t3Chairs = activeSnapshot.deriveChairStatesForTable(t3)
        assertEquals(ChairOccupancyStatus.FREE, t3Chairs[0].status)
        assertEquals(ChairOccupancyStatus.OCCUPIED_LINKED, t3Chairs[1].status)
        assertEquals("→ T1", t3Chairs[1].ownerBadge)
        assertEquals("ord1", t3Chairs[1].ownerOrder?.id)
        assertEquals(ChairOccupancyStatus.FREE, t3Chairs[2].status)
        assertEquals(ChairOccupancyStatus.OCCUPIED_LINKED, t3Chairs[3].status)
        assertEquals("→ T1", t3Chairs[3].ownerBadge)

        val t4Chairs = activeSnapshot.deriveChairStatesForTable(t4)
        assertEquals(ChairOccupancyStatus.OCCUPIED_LINKED, t4Chairs[0].status)
        assertEquals("→ T1", t4Chairs[0].ownerBadge)
        assertEquals(ChairOccupancyStatus.FREE, t4Chairs[1].status)

        val settledT1 = t1.copy(occupiedSeats = 0)
        val settledT3 = t3.copy(occupiedSeats = 0)
        val settledT4 = t4.copy(occupiedSeats = 0)
        val settledOrder = primaryOrder.copy(status = OrderStatus.COMPLETED.name)
        val settledSnapshot = activeSnapshot.copy(
            tables = listOf(settledT1, settledT3, settledT4),
            orders = listOf(settledOrder)
        )
        assertTrue(settledSnapshot.deriveChairStatesForTable(settledT3).all { it.status == ChairOccupancyStatus.FREE })
        assertTrue(settledSnapshot.deriveChairStatesForTable(settledT4).all { it.status == ChairOccupancyStatus.FREE })
        assertEquals(4, settledSnapshot.freeSeatsForTable(settledT3))
        assertEquals(2, settledSnapshot.freeSeatsForTable(settledT4))
    }
}
