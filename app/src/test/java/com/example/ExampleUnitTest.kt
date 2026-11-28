package com.example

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
}
