package com.example.notifications

import com.example.data.preferences.SmartAlertConfig
import com.example.data.preferences.SmartAlertShopMetrics
import com.example.i18n.AppStrings
import com.example.i18n.UiStrings
import com.example.util.BusinessDayUtils
import java.util.Calendar
import java.util.TimeZone

enum class SmartAlertKind(val deepLinkTab: String) {
    PRE_OPEN("HOME"),
    OPENING("HOME"),
    SHIFT_PULSE("ORDERS"),
    UNSETTLED_GUARD("ORDERS"),
    PRE_CLOSE("ORDERS"),
    DAY_END_WRAP("SALES")
}

data class ScheduledSmartTrigger(
    val kind: SmartAlertKind,
    val triggerAtMillis: Long,
    val slotKey: String,
    val pulseIndex: Int = 0
)

data class CraftedSmartNotification(
    val kind: SmartAlertKind,
    val notificationId: Int,
    val title: String,
    val body: String,
    val deepLinkTab: String,
    val isUrgentGuard: Boolean = false
)

/**
 * Pure-Kotlin commercial notification scheduler & personalized copy composer.
 * Handles daytime and cross-midnight business hours, suppresses mid-shift pulses outside
 * open hours, guards unsettled Eat-Then-Pay / Dine-In tabs every 60 minutes, and crafts
 * dynamic localized messages without external runtime dependencies.
 */
object SmartShiftNotificationEngine {

    const val GUARD_INTERVAL_MILLIS = 60 * 60_000L
    private const val PULSE_STEP_MINUTES = 120

    fun shiftDurationMinutes(openingMinutes: Int, closingMinutes: Int): Int {
        val open = openingMinutes.coerceIn(0, 1439)
        val close = closingMinutes.coerceIn(0, 1439)
        val raw = if (close > open) close - open else (1440 - open) + close
        return raw.coerceIn(90, 22 * 60)
    }

    /**
     * Generates all scheduled shift anchor triggers across yesterday, today, and tomorrow
     * (so overnight shifts crossing midnight are handled seamlessly) and returns the
     * earliest trigger strictly after `nowMillis` (excluding `lastFiredSlotKey`).
     */
    fun nextBusinessTrigger(
        config: SmartAlertConfig,
        nowMillis: Long,
        lastFiredSlotKey: String = "",
        timeZone: TimeZone = TimeZone.getDefault()
    ): ScheduledSmartTrigger? {
        if (!config.enabled) return null
        val triggers = collectTriggersAround(config, nowMillis, timeZone)
        return triggers
            .filter { it.triggerAtMillis > nowMillis + 5_000L && it.slotKey != lastFiredSlotKey }
            .minByOrNull { it.triggerAtMillis }
    }

    /**
     * Returns whether `nowMillis` is inside the active business hours `[open, close)`.
     */
    fun isWithinOpenHours(
        config: SmartAlertConfig,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val openMin = config.openingMinutes.coerceIn(0, 1439)
        val durationMillis = shiftDurationMinutes(openMin, config.closingMinutes) * 60_000L
        for (dayOffset in -1..0) {
            val openMillis = shiftStartMillisForDayOffset(openMin, nowMillis, dayOffset, timeZone)
            val closeMillis = openMillis + durationMillis
            if (nowMillis in openMillis until closeMillis) {
                return true
            }
        }
        return false
    }

    /**
     * Computes the next Unsettled Order Guard trigger (every 60 minutes while open bills exist
     * and the store is within business hours, or up to Day-End Wrap). Returns null when no
     * open bills exist or smart alerts are disabled.
     */
    fun nextUnsettledGuardTrigger(
        config: SmartAlertConfig,
        openBillsCount: Int,
        nowMillis: Long,
        lastGuardFiredAtMs: Long = 0L,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long? {
        if (!config.enabled || openBillsCount <= 0) return null
        val openMin = config.openingMinutes.coerceIn(0, 1439)
        val durationMillis = shiftDurationMinutes(openMin, config.closingMinutes) * 60_000L
        val baseline = maxOf(nowMillis, lastGuardFiredAtMs)

        // Check active or upcoming shift windows (-1, 0, +1 day)
        for (dayOffset in -1..1) {
            val openMillis = shiftStartMillisForDayOffset(openMin, nowMillis, dayOffset, timeZone)
            val closeWrapMillis = openMillis + durationMillis + 15 * 60_000L
            if (baseline < closeWrapMillis) {
                val candidate = if (baseline < openMillis) {
                    openMillis + GUARD_INTERVAL_MILLIS
                } else {
                    maxOf(nowMillis + 60_000L, lastGuardFiredAtMs + GUARD_INTERVAL_MILLIS)
                }
                if (candidate <= closeWrapMillis) {
                    return candidate
                }
            }
        }
        return null
    }

    fun collectTriggersAround(
        config: SmartAlertConfig,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ScheduledSmartTrigger> {
        val openMin = config.openingMinutes.coerceIn(0, 1439)
        val durationMin = shiftDurationMinutes(openMin, config.closingMinutes)
        val result = mutableListOf<ScheduledSmartTrigger>()

        for (dayOffset in -1..2) {
            val openMillis = shiftStartMillisForDayOffset(openMin, nowMillis, dayOffset, timeZone)
            val shiftDateKey = formatDayKey(openMillis, timeZone)

            result += ScheduledSmartTrigger(
                kind = SmartAlertKind.PRE_OPEN,
                triggerAtMillis = openMillis - 60 * 60_000L,
                slotKey = "${shiftDateKey}_PRE_OPEN"
            )
            result += ScheduledSmartTrigger(
                kind = SmartAlertKind.OPENING,
                triggerAtMillis = openMillis,
                slotKey = "${shiftDateKey}_OPENING"
            )

            // Every 2 hours during open hours, stopping at least 45m before closing so it never
            // collides with the 30-min Pre-Close reminder.
            var offsetMin = PULSE_STEP_MINUTES
            var pulseIdx = 0
            while (offsetMin <= durationMin - 45) {
                result += ScheduledSmartTrigger(
                    kind = SmartAlertKind.SHIFT_PULSE,
                    triggerAtMillis = openMillis + offsetMin * 60_000L,
                    slotKey = "${shiftDateKey}_PULSE_$offsetMin",
                    pulseIndex = pulseIdx
                )
                offsetMin += PULSE_STEP_MINUTES
                pulseIdx++
            }

            result += ScheduledSmartTrigger(
                kind = SmartAlertKind.PRE_CLOSE,
                triggerAtMillis = openMillis + (durationMin - 30) * 60_000L,
                slotKey = "${shiftDateKey}_PRE_CLOSE"
            )
            result += ScheduledSmartTrigger(
                kind = SmartAlertKind.DAY_END_WRAP,
                triggerAtMillis = openMillis + (durationMin + 15) * 60_000L,
                slotKey = "${shiftDateKey}_DAY_END"
            )
        }
        return result.sortedBy { it.triggerAtMillis }
    }

    /**
     * Composes dynamic, personalized commercial copy in the user's currently selected system
     * language (`ENGLISH`, `TANGLISH`, or `HINGLISH`). Returns null if guard conditions suppress
     * the notification (e.g., Unsettled Guard when open bills == 0, or Shift Pulse outside hours).
     */
    fun composeNotification(
        kind: SmartAlertKind,
        config: SmartAlertConfig,
        metrics: SmartAlertShopMetrics,
        nowMillis: Long,
        pulseIndex: Int = 0,
        strings: UiStrings = AppStrings.get(metrics.language),
        timeZone: TimeZone = TimeZone.getDefault()
    ): CraftedSmartNotification? {
        if (!config.enabled) return null

        val activeBizDate = BusinessDayUtils.computeBusinessDate(nowMillis, metrics.businessDayEndMinutes)
        val isMetricsFreshToday = metrics.businessDate == activeBizDate
        val ordersToday = if (isMetricsFreshToday) metrics.todayOrdersCount.coerceAtLeast(0) else 0
        val openBills = if (isMetricsFreshToday) metrics.openBillsCount.coerceAtLeast(0) else 0
        val tokensSummary = if (isMetricsFreshToday) metrics.activeTokensSummary.trim() else ""

        val shopDisplay = metrics.shopName.trim()
            .ifBlank { metrics.ownerName.trim() }
            .ifBlank { strings.appTitle }
        val openLabel = BusinessDayUtils.formatEndTimeOfDay(config.openingMinutes)
        val closeLabel = BusinessDayUtils.formatEndTimeOfDay(config.closingMinutes)

        when (kind) {
            SmartAlertKind.SHIFT_PULSE -> {
                if (!isWithinOpenHours(config, nowMillis, timeZone)) return null
                val title = strings.notifShiftPulseTitle.format(shopDisplay)
                val body = buildShiftPulseBody(
                    strings = strings,
                    ordersToday = ordersToday,
                    openBills = openBills,
                    tokensSummary = tokensSummary,
                    activeCombosCount = metrics.activeCombosCount,
                    pulseIndex = pulseIndex
                )
                return CraftedSmartNotification(
                    kind = kind,
                    notificationId = 4100 + (pulseIndex % 10),
                    title = title,
                    body = body,
                    deepLinkTab = kind.deepLinkTab
                )
            }

            SmartAlertKind.UNSETTLED_GUARD -> {
                if (openBills <= 0) return null
                if (!isWithinOpenHours(config, nowMillis, timeZone)) return null
                val title = strings.notifUnsettledGuardTitle.format(openBills)
                val body = if (tokensSummary.isNotBlank()) {
                    strings.notifUnsettledGuardBodyWithTokens.format(shopDisplay, openBills, tokensSummary)
                } else {
                    strings.notifUnsettledGuardBody.format(shopDisplay, openBills)
                }
                return CraftedSmartNotification(
                    kind = kind,
                    notificationId = 4201,
                    title = title,
                    body = body,
                    deepLinkTab = kind.deepLinkTab,
                    isUrgentGuard = true
                )
            }

            SmartAlertKind.PRE_OPEN -> {
                val title = strings.notifPreOpenTitle.format(shopDisplay, openLabel)
                val body = when {
                    metrics.menuItemsCount > 0 && metrics.activeCombosCount > 0 ->
                        strings.notifPreOpenBodyFull.format(metrics.menuItemsCount, metrics.activeCombosCount)
                    metrics.menuItemsCount > 0 ->
                        strings.notifPreOpenBodyItems.format(metrics.menuItemsCount)
                    else ->
                        strings.notifPreOpenBodyFallback
                }
                return CraftedSmartNotification(
                    kind = kind,
                    notificationId = 4001,
                    title = title,
                    body = body,
                    deepLinkTab = kind.deepLinkTab
                )
            }

            SmartAlertKind.OPENING -> {
                val title = strings.notifOpeningTitle.format(shopDisplay)
                val body = strings.notifOpeningBody.format(openLabel, closeLabel)
                return CraftedSmartNotification(
                    kind = kind,
                    notificationId = 4002,
                    title = title,
                    body = body,
                    deepLinkTab = kind.deepLinkTab
                )
            }

            SmartAlertKind.PRE_CLOSE -> {
                val title = strings.notifPreCloseTitle.format(shopDisplay, closeLabel)
                val body = if (openBills > 0) {
                    if (tokensSummary.isNotBlank()) {
                        strings.notifPreCloseBodyOpenWithTokens.format(openBills, tokensSummary)
                    } else {
                        strings.notifPreCloseBodyOpen.format(openBills)
                    }
                } else {
                    strings.notifPreCloseBodyClear.format(ordersToday)
                }
                return CraftedSmartNotification(
                    kind = kind,
                    notificationId = 4003,
                    title = title,
                    body = body,
                    deepLinkTab = kind.deepLinkTab
                )
            }

            SmartAlertKind.DAY_END_WRAP -> {
                val title = strings.notifDayEndTitle.format(shopDisplay)
                val body = if (ordersToday > 0) {
                    strings.notifDayEndBodyWithOrders.format(ordersToday)
                } else {
                    strings.notifDayEndBodyFallback
                }
                return CraftedSmartNotification(
                    kind = kind,
                    notificationId = 4004,
                    title = title,
                    body = body,
                    deepLinkTab = kind.deepLinkTab
                )
            }
        }
    }

    private fun buildShiftPulseBody(
        strings: UiStrings,
        ordersToday: Int,
        openBills: Int,
        tokensSummary: String,
        activeCombosCount: Int,
        pulseIndex: Int
    ): String {
        val summaryPart = when {
            ordersToday > 0 && openBills > 0 && tokensSummary.isNotBlank() ->
                strings.notifPulseStatsOrdersAndTokens.format(ordersToday, openBills, tokensSummary)
            ordersToday > 0 && openBills > 0 ->
                strings.notifPulseStatsOrdersAndOpen.format(ordersToday, openBills)
            ordersToday > 0 ->
                strings.notifPulseStatsOrdersOnly.format(ordersToday)
            openBills > 0 ->
                strings.notifPulseStatsOpenOnly.format(openBills)
            else ->
                strings.notifPulseStatsZeroFallback
        }
        val tip = when (pulseIndex % 3) {
            0 -> if (activeCombosCount > 0) strings.notifPulseTipCombos else strings.notifPulseTipQuickBill
            1 -> strings.notifPulseTipSettleOpen
            else -> strings.notifPulseTipStockCheck
        }
        return "$summaryPart $tip"
    }

    private fun shiftStartMillisForDayOffset(
        openingMinutes: Int,
        referenceMillis: Long,
        dayOffset: Int,
        timeZone: TimeZone
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = referenceMillis
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, openingMinutes / 60)
            set(Calendar.MINUTE, openingMinutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun formatDayKey(millis: Long, timeZone: TimeZone): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(java.util.Locale.US, y, m, d)
    }
}
