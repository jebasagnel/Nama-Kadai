package com.example

import com.example.data.model.AppLanguage
import com.example.data.preferences.SmartAlertConfig
import com.example.data.preferences.SmartAlertShopMetrics
import com.example.notifications.SmartAlertKind
import com.example.notifications.SmartShiftNotificationEngine
import com.example.util.BusinessDayUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SmartShiftNotificationEngineTest {

    private val istZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    private fun millisAt(year: Int, month: Int, day: Int, hour24: Int, minute: Int): Long {
        return Calendar.getInstance(istZone).apply {
            set(year, month - 1, day, hour24, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `default 12 PM to 10 PM cadence produces pre-open, opening, 2h pulses, pre-close, and day-end wrap`() {
        val config = SmartAlertConfig() // enabled=true, 12:00 PM (720) to 10:00 PM (1320)
        val morningMillis = millisAt(2026, 6, 15, 9, 0)

        val sequence = mutableListOf<Pair<SmartAlertKind, Long>>()
        var cursor = morningMillis
        var lastSlot = ""
        repeat(8) {
            val next = SmartShiftNotificationEngine.nextBusinessTrigger(
                config = config,
                nowMillis = cursor,
                lastFiredSlotKey = lastSlot,
                timeZone = istZone
            )
            assertNotNull("Expected trigger at step $it", next)
            sequence += next!!.kind to next.triggerAtMillis
            cursor = next.triggerAtMillis
            lastSlot = next.slotKey
        }

        assertEquals(
            listOf(
                SmartAlertKind.PRE_OPEN to millisAt(2026, 6, 15, 11, 0),
                SmartAlertKind.OPENING to millisAt(2026, 6, 15, 12, 0),
                SmartAlertKind.SHIFT_PULSE to millisAt(2026, 6, 15, 14, 0),
                SmartAlertKind.SHIFT_PULSE to millisAt(2026, 6, 15, 16, 0),
                SmartAlertKind.SHIFT_PULSE to millisAt(2026, 6, 15, 18, 0),
                SmartAlertKind.SHIFT_PULSE to millisAt(2026, 6, 15, 20, 0),
                SmartAlertKind.PRE_CLOSE to millisAt(2026, 6, 15, 21, 30),
                SmartAlertKind.DAY_END_WRAP to millisAt(2026, 6, 15, 22, 15)
            ),
            sequence
        )
    }

    @Test
    fun `shift pulse is suppressed outside business hours and allowed inside`() {
        val config = SmartAlertConfig(enabled = true, openingMinutes = 12 * 60, closingMinutes = 22 * 60)
        val bizDate = BusinessDayUtils.computeBusinessDate(millisAt(2026, 6, 15, 14, 0), 0)
        val metrics = SmartAlertShopMetrics(
            shopName = "Anand Bhavan",
            language = AppLanguage.ENGLISH,
            businessDate = bizDate,
            todayOrdersCount = 12,
            openBillsCount = 2
        )

        assertNull(
            SmartShiftNotificationEngine.composeNotification(
                kind = SmartAlertKind.SHIFT_PULSE,
                config = config,
                metrics = metrics,
                nowMillis = millisAt(2026, 6, 15, 9, 30),
                timeZone = istZone
            )
        )
        assertNull(
            SmartShiftNotificationEngine.composeNotification(
                kind = SmartAlertKind.SHIFT_PULSE,
                config = config,
                metrics = metrics,
                nowMillis = millisAt(2026, 6, 15, 22, 5),
                timeZone = istZone
            )
        )

        val validPulse = SmartShiftNotificationEngine.composeNotification(
            kind = SmartAlertKind.SHIFT_PULSE,
            config = config,
            metrics = metrics,
            nowMillis = millisAt(2026, 6, 15, 14, 0),
            timeZone = istZone
        )
        assertNotNull(validPulse)
        assertTrue(validPulse!!.title.contains("Anand Bhavan"))
        assertTrue(validPulse.body.contains("12 orders"))
        assertTrue(validPulse.body.contains("2 open bills"))
    }

    @Test
    fun `cross-midnight business hours work seamlessly past midnight`() {
        val config = SmartAlertConfig(
            enabled = true,
            openingMinutes = 12 * 60, // 12:00 PM
            closingMinutes = 1 * 60   // 1:00 AM next day
        )
        val halfPastMidnight = millisAt(2026, 6, 16, 0, 30)
        assertTrue(SmartShiftNotificationEngine.isWithinOpenHours(config, halfPastMidnight, istZone))

        val afterClose = millisAt(2026, 6, 16, 1, 30)
        assertFalse(SmartShiftNotificationEngine.isWithinOpenHours(config, afterClose, istZone))

        val bizDate = BusinessDayUtils.computeBusinessDate(millisAt(2026, 6, 16, 0, 30), 2 * 60)
        val crafted = SmartShiftNotificationEngine.composeNotification(
            kind = SmartAlertKind.SHIFT_PULSE,
            config = config,
            metrics = SmartAlertShopMetrics(
                shopName = "Night Tiffin",
                language = AppLanguage.ENGLISH,
                businessDate = bizDate,
                businessDayEndMinutes = 2 * 60,
                todayOrdersCount = 34
            ),
            nowMillis = halfPastMidnight,
            timeZone = istZone
        )
        assertNotNull(crafted)
        assertTrue(crafted!!.body.contains("34 orders"))
    }

    @Test
    fun `unsettled order guard schedules every 60m only when open bills exist`() {
        val config = SmartAlertConfig(enabled = true, openingMinutes = 12 * 60, closingMinutes = 22 * 60)
        val afternoon = millisAt(2026, 6, 15, 15, 0)

        assertNull(
            SmartShiftNotificationEngine.nextUnsettledGuardTrigger(
                config = config,
                openBillsCount = 0,
                nowMillis = afternoon,
                timeZone = istZone
            )
        )

        val scheduledAt = SmartShiftNotificationEngine.nextUnsettledGuardTrigger(
            config = config,
            openBillsCount = 3,
            nowMillis = afternoon,
            lastGuardFiredAtMs = afternoon,
            timeZone = istZone
        )
        assertEquals(afternoon + SmartShiftNotificationEngine.GUARD_INTERVAL_MILLIS, scheduledAt)

        val bizDate = BusinessDayUtils.computeBusinessDate(afternoon, 0)
        val zeroCrafted = SmartShiftNotificationEngine.composeNotification(
            kind = SmartAlertKind.UNSETTLED_GUARD,
            config = config,
            metrics = SmartAlertShopMetrics(
                shopName = "Kadai Express",
                businessDate = bizDate,
                openBillsCount = 0
            ),
            nowMillis = afternoon,
            timeZone = istZone
        )
        assertNull(zeroCrafted)

        val guardCrafted = SmartShiftNotificationEngine.composeNotification(
            kind = SmartAlertKind.UNSETTLED_GUARD,
            config = config,
            metrics = SmartAlertShopMetrics(
                shopName = "Kadai Express",
                businessDate = bizDate,
                openBillsCount = 2,
                activeTokensSummary = "Table 2, #104"
            ),
            nowMillis = afternoon,
            timeZone = istZone
        )
        assertNotNull(guardCrafted)
        assertTrue(guardCrafted!!.isUrgentGuard)
        assertTrue(guardCrafted.title.contains("2"))
        assertTrue(guardCrafted.body.contains("Table 2, #104"))
    }

    @Test
    fun `copy adapts dynamically across English, Tanglish, and Hinglish and ignores stale date counts`() {
        val config = SmartAlertConfig()
        val nowMs = millisAt(2026, 6, 15, 14, 0)
        val todayBizDate = BusinessDayUtils.computeBusinessDate(nowMs, 0)
        val yesterdayBizDate = BusinessDayUtils.computeBusinessDate(nowMs - 24 * 60 * 60_000L, 0)

        val tanglish = SmartShiftNotificationEngine.composeNotification(
            kind = SmartAlertKind.SHIFT_PULSE,
            config = config,
            metrics = SmartAlertShopMetrics(
                shopName = "Madurai Mess",
                language = AppLanguage.TANGLISH,
                businessDate = todayBizDate,
                todayOrdersCount = 19
            ),
            nowMillis = nowMs,
            timeZone = istZone
        )
        assertNotNull(tanglish)
        assertTrue(tanglish!!.title.contains("Madurai Mess"))
        assertTrue(tanglish.body.contains("19"))

        val hinglish = SmartShiftNotificationEngine.composeNotification(
            kind = SmartAlertKind.DAY_END_WRAP,
            config = config,
            metrics = SmartAlertShopMetrics(
                shopName = "Chai Adda",
                language = AppLanguage.HINGLISH,
                businessDate = todayBizDate,
                todayOrdersCount = 25
            ),
            nowMillis = millisAt(2026, 6, 15, 22, 15),
            timeZone = istZone
        )
        assertNotNull(hinglish)
        assertTrue(hinglish!!.title.contains("Chai Adda"))
        assertTrue(hinglish.body.contains("25"))

        // Stale yesterday metrics must gracefully fall back to zero-order phrasing without yesterday's counts
        val staleFallback = SmartShiftNotificationEngine.composeNotification(
            kind = SmartAlertKind.PRE_OPEN,
            config = config,
            metrics = SmartAlertShopMetrics(
                shopName = "",
                ownerName = "Karthik",
                language = AppLanguage.ENGLISH,
                businessDate = yesterdayBizDate,
                todayOrdersCount = 88,
                openBillsCount = 4,
                menuItemsCount = 24,
                activeCombosCount = 3
            ),
            nowMillis = millisAt(2026, 6, 15, 11, 0),
            timeZone = istZone
        )
        assertNotNull(staleFallback)
        assertTrue(staleFallback!!.title.contains("Karthik"))
        assertTrue(staleFallback.body.contains("24"))
        assertTrue(staleFallback.body.contains("3"))
    }

    @Test
    fun `disabled smart alerts returns null for scheduling and notification composition`() {
        val disabled = SmartAlertConfig(enabled = false)
        val nowMs = millisAt(2026, 6, 15, 14, 0)

        assertNull(SmartShiftNotificationEngine.nextBusinessTrigger(disabled, nowMs, timeZone = istZone))
        assertNull(SmartShiftNotificationEngine.nextUnsettledGuardTrigger(disabled, 3, nowMs, timeZone = istZone))
        assertNull(
            SmartShiftNotificationEngine.composeNotification(
                kind = SmartAlertKind.OPENING,
                config = disabled,
                metrics = SmartAlertShopMetrics(shopName = "Test"),
                nowMillis = nowMs,
                timeZone = istZone
            )
        )
    }
}
