package com.example.util

import com.example.data.model.RestaurantProfile
import java.security.MessageDigest
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object BusinessDayUtils {

    private val isoDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val displayDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd MMM yyyy", Locale.US)

    private val timeFormat: SimpleDateFormat
        get() = SimpleDateFormat("h:mm a", Locale.US)

    fun effectiveBusinessDayEndMinutes(profile: RestaurantProfile?, nowMillis: Long = System.currentTimeMillis()): Int {
        if (profile == null) return 0
        val effectiveDate = profile.pendingBusinessDayEffectiveDate
        if (effectiveDate.isNotBlank()) {
            val todayCalendar = isoDateFormat.format(Date(nowMillis))
            if (todayCalendar >= effectiveDate) {
                return profile.pendingBusinessDayEndMinutes.toInt().coerceIn(0, 1439)
            }
        }
        return profile.businessDayEndMinutes.toInt().coerceIn(0, 1439)
    }

    fun computeBusinessDate(timestampMillis: Long, businessDayEndMinutes: Int): String {
        val shiftedMillis = timestampMillis - (businessDayEndMinutes.coerceIn(0, 1439) * 60_000L)
        return isoDateFormat.format(Date(shiftedMillis))
    }

    fun currentBusinessDate(profile: RestaurantProfile?, nowMillis: Long = System.currentTimeMillis()): String {
        val endMinutes = effectiveBusinessDayEndMinutes(profile, nowMillis)
        return computeBusinessDate(nowMillis, endMinutes)
    }

    fun previousBusinessDate(businessDate: String): String {
        return shiftBusinessDate(businessDate, -1)
    }

    fun shiftBusinessDate(businessDate: String, deltaDays: Int): String {
        val parsed = runCatching { isoDateFormat.parse(businessDate) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance(Locale.US).apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return isoDateFormat.format(cal.time)
    }

    fun lastNDatesEndingAt(businessDate: String, count: Int): List<String> {
        return (count - 1 downTo 0).map { offset ->
            shiftBusinessDate(businessDate, -offset)
        }
    }

    fun daysCountInclusive(startDate: String, endDate: String): Int {
        val start = runCatching { isoDateFormat.parse(startDate) }.getOrNull() ?: return 1
        val end = runCatching { isoDateFormat.parse(endDate) }.getOrNull() ?: return 1
        val diffDays = ((end.time - start.time) / 86_400_000L).toInt()
        return (diffDays + 1).coerceAtLeast(1)
    }

    fun datesBetween(startDate: String, endDate: String, maxDays: Int = 31): List<String> {
        val count = daysCountInclusive(startDate, endDate).coerceAtMost(maxDays)
        return (0 until count).map { offset ->
            shiftBusinessDate(startDate, offset)
        }
    }

    fun formatDisplayDate(businessDate: String): String {
        val parsed = runCatching { isoDateFormat.parse(businessDate) }.getOrNull() ?: return businessDate
        return displayDateFormat.format(parsed)
    }

    fun formatShortDayLabel(businessDate: String): String {
        val parsed = runCatching { isoDateFormat.parse(businessDate) }.getOrNull() ?: return businessDate
        return SimpleDateFormat("dd/MM", Locale.US).format(parsed)
    }

    fun formatTime(millis: Long): String {
        return timeFormat.format(Date(millis))
    }

    fun formatEndTimeOfDay(minutesFromMidnight: Int): String {
        val clamped = minutesFromMidnight.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
    }

    fun formatElapsedMinutes(createdAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMinutes = ((nowMillis - createdAtMillis).coerceAtLeast(0L) / 60_000L).toInt()
        return when {
            diffMinutes < 1 -> "Now"
            diffMinutes < 60 -> "${diffMinutes}m"
            else -> "${diffMinutes / 60}h ${diffMinutes % 60}m"
        }
    }

    fun nextCalendarDate(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(Locale.US).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return isoDateFormat.format(cal.time)
    }

    fun formatRupees(paise: Long): String {
        val negative = paise < 0
        val absPaise = kotlin.math.abs(paise)
        val rupees = absPaise / 100
        val remPaise = absPaise % 100
        val formattedInt = formatIndianInteger(rupees)
        val sign = if (negative) "-" else ""
        return if (remPaise == 0L) {
            "$sign₹$formattedInt"
        } else {
            String.format(Locale.US, "%s₹%s.%02d", sign, formattedInt, remPaise)
        }
    }

    private fun formatIndianInteger(number: Long): String {
        val str = number.toString()
        if (str.length <= 3) return str
        val lastThree = str.takeLast(3)
        val rest = str.dropLast(3)
        val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$grouped,$lastThree"
    }

    fun parseRupeesToPaise(input: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val regex = Regex("^\\d{1,5}(\\.\\d{1,2})?$")
        if (!regex.matches(trimmed)) return null
        val parts = trimmed.split(".")
        val rupees = parts[0].toLongOrNull() ?: return null
        val paisePart = when {
            parts.size == 1 -> 0L
            parts[1].length == 1 -> (parts[1].toLongOrNull() ?: return null) * 10L
            else -> parts[1].toLongOrNull() ?: return null
        }
        val total = rupees * 100L + paisePart
        if (total <= 0L || total > 9_999_999L) return null
        return total
    }

    fun formatPaiseForInput(paise: Long): String {
        if (paise <= 0L) return ""
        val rupees = paise / 100
        val rem = paise % 100
        return if (rem == 0L) rupees.toString() else String.format(Locale.US, "%d.%02d", rupees, rem)
    }

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
