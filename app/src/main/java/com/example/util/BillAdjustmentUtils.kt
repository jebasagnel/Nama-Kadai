package com.example.util

import com.example.data.preferences.BillAdjustmentMode
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

enum class BillAdjustmentError {
    INVALID_FINAL_AMOUNT,
    INVALID_DISCOUNT_AMOUNT,
    DISCOUNT_EXCEEDS_SUBTOTAL,
    INVALID_PERCENT
}

data class BillAdjustmentState(
    val subtotalPaise: Long,
    val mode: BillAdjustmentMode,
    val discountInput: String,
    val finalBillInput: String,
    val effectiveTotalPaise: Long,
    val discountPaise: Long,
    val discountPercentDisplay: String,
    val error: BillAdjustmentError?
) {
    val isValid: Boolean
        get() = error == null

    val isAdjusted: Boolean
        get() = isValid && effectiveTotalPaise != subtotalPaise
}

object BillAdjustmentCalculator {

    private const val MAX_BILL_PAISE = 99_999_999L
    private val decimalPattern = Regex("^\\d{1,6}(\\.\\d{1,2})?$")
    private val percentPattern = Regex("^\\d{1,3}(\\.\\d{1,2})?$")

    fun initialState(
        subtotalPaise: Long,
        mode: BillAdjustmentMode
    ): BillAdjustmentState {
        val safeSubtotal = subtotalPaise.coerceIn(0L, MAX_BILL_PAISE)
        return BillAdjustmentState(
            subtotalPaise = safeSubtotal,
            mode = mode,
            discountInput = "",
            finalBillInput = formatPaiseAllowZero(safeSubtotal),
            effectiveTotalPaise = safeSubtotal,
            discountPaise = 0L,
            discountPercentDisplay = "0",
            error = null
        )
    }

    fun onDiscountInputChanged(
        subtotalPaise: Long,
        mode: BillAdjustmentMode,
        rawInput: String
    ): BillAdjustmentState {
        val safeSubtotal = subtotalPaise.coerceIn(0L, MAX_BILL_PAISE)
        val filtered = sanitizeDecimalCharacters(rawInput, maxLen = if (mode == BillAdjustmentMode.PERCENT) 6 else 10)
        val trimmed = filtered.trim()

        if (trimmed.isEmpty()) {
            return BillAdjustmentState(
                subtotalPaise = safeSubtotal,
                mode = mode,
                discountInput = "",
                finalBillInput = formatPaiseAllowZero(safeSubtotal),
                effectiveTotalPaise = safeSubtotal,
                discountPaise = 0L,
                discountPercentDisplay = "0",
                error = null
            )
        }

        return when (mode) {
            BillAdjustmentMode.AMOUNT -> {
                val parsedDiscount = parseNonNegativeRupeesToPaise(trimmed)
                if (parsedDiscount == null) {
                    BillAdjustmentState(
                        subtotalPaise = safeSubtotal,
                        mode = mode,
                        discountInput = filtered,
                        finalBillInput = formatPaiseAllowZero(safeSubtotal),
                        effectiveTotalPaise = 0L,
                        discountPaise = 0L,
                        discountPercentDisplay = "0",
                        error = BillAdjustmentError.INVALID_DISCOUNT_AMOUNT
                    )
                } else if (parsedDiscount > safeSubtotal) {
                    BillAdjustmentState(
                        subtotalPaise = safeSubtotal,
                        mode = mode,
                        discountInput = filtered,
                        finalBillInput = "0",
                        effectiveTotalPaise = 0L,
                        discountPaise = safeSubtotal,
                        discountPercentDisplay = "100",
                        error = BillAdjustmentError.DISCOUNT_EXCEEDS_SUBTOTAL
                    )
                } else {
                    val finalPaise = (safeSubtotal - parsedDiscount).coerceAtLeast(0L)
                    BillAdjustmentState(
                        subtotalPaise = safeSubtotal,
                        mode = mode,
                        discountInput = filtered,
                        finalBillInput = formatPaiseAllowZero(finalPaise),
                        effectiveTotalPaise = finalPaise,
                        discountPaise = parsedDiscount,
                        discountPercentDisplay = formatPercentFromPaise(safeSubtotal, parsedDiscount),
                        error = null
                    )
                }
            }

            BillAdjustmentMode.PERCENT -> {
                val parsedPct = parsePercent(trimmed)
                if (parsedPct == null) {
                    BillAdjustmentState(
                        subtotalPaise = safeSubtotal,
                        mode = mode,
                        discountInput = filtered,
                        finalBillInput = formatPaiseAllowZero(safeSubtotal),
                        effectiveTotalPaise = 0L,
                        discountPaise = 0L,
                        discountPercentDisplay = "0",
                        error = BillAdjustmentError.INVALID_PERCENT
                    )
                } else {
                    val discountPaise = if (safeSubtotal == 0L) {
                        0L
                    } else {
                        BigDecimal(safeSubtotal)
                            .multiply(parsedPct)
                            .divide(BigDecimal(100), 0, RoundingMode.HALF_UP)
                            .toLong()
                            .coerceIn(0L, safeSubtotal)
                    }
                    val finalPaise = (safeSubtotal - discountPaise).coerceAtLeast(0L)
                    BillAdjustmentState(
                        subtotalPaise = safeSubtotal,
                        mode = mode,
                        discountInput = filtered,
                        finalBillInput = formatPaiseAllowZero(finalPaise),
                        effectiveTotalPaise = finalPaise,
                        discountPaise = discountPaise,
                        discountPercentDisplay = parsedPct.stripTrailingZeros().toPlainString(),
                        error = null
                    )
                }
            }
        }
    }

    fun onFinalBillInputChanged(
        subtotalPaise: Long,
        mode: BillAdjustmentMode,
        rawInput: String
    ): BillAdjustmentState {
        val safeSubtotal = subtotalPaise.coerceIn(0L, MAX_BILL_PAISE)
        val filtered = sanitizeDecimalCharacters(rawInput, maxLen = 10)
        val parsedFinal = parseNonNegativeRupeesToPaise(filtered)
        if (parsedFinal == null) {
            return BillAdjustmentState(
                subtotalPaise = safeSubtotal,
                mode = mode,
                discountInput = "",
                finalBillInput = filtered,
                effectiveTotalPaise = 0L,
                discountPaise = 0L,
                discountPercentDisplay = "0",
                error = BillAdjustmentError.INVALID_FINAL_AMOUNT
            )
        }
        val discountPaise = (safeSubtotal - parsedFinal).coerceAtLeast(0L)
        val pctDisplay = formatPercentFromPaise(safeSubtotal, discountPaise)
        val derivedDiscountInput = when {
            discountPaise <= 0L -> ""
            mode == BillAdjustmentMode.AMOUNT -> formatPaiseAllowZero(discountPaise)
            else -> pctDisplay
        }
        return BillAdjustmentState(
            subtotalPaise = safeSubtotal,
            mode = mode,
            discountInput = derivedDiscountInput,
            finalBillInput = filtered,
            effectiveTotalPaise = parsedFinal,
            discountPaise = discountPaise,
            discountPercentDisplay = pctDisplay,
            error = null
        )
    }

    fun onModeChanged(
        currentState: BillAdjustmentState,
        newMode: BillAdjustmentMode
    ): BillAdjustmentState {
        if (currentState.mode == newMode) return currentState
        val safeSubtotal = currentState.subtotalPaise.coerceIn(0L, MAX_BILL_PAISE)
        if (!currentState.isValid) {
            return initialState(safeSubtotal, newMode)
        }
        val discountPaise = currentState.discountPaise.coerceIn(0L, safeSubtotal)
        val nextDiscountInput = when {
            discountPaise <= 0L -> ""
            newMode == BillAdjustmentMode.AMOUNT -> formatPaiseAllowZero(discountPaise)
            else -> formatPercentFromPaise(safeSubtotal, discountPaise)
        }
        return currentState.copy(
            mode = newMode,
            discountInput = nextDiscountInput,
            discountPercentDisplay = formatPercentFromPaise(safeSubtotal, discountPaise)
        )
    }

    fun parseNonNegativeRupeesToPaise(input: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || !decimalPattern.matches(trimmed)) return null
        val parts = trimmed.split(".")
        val rupees = parts[0].toLongOrNull() ?: return null
        val paisePart = when {
            parts.size == 1 -> 0L
            parts[1].length == 1 -> (parts[1].toLongOrNull() ?: return null) * 10L
            else -> parts[1].toLongOrNull() ?: return null
        }
        val total = rupees * 100L + paisePart
        if (total < 0L || total > MAX_BILL_PAISE) return null
        return total
    }

    fun parsePercent(input: String): BigDecimal? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || !percentPattern.matches(trimmed)) return null
        val bd = runCatching { BigDecimal(trimmed) }.getOrNull() ?: return null
        if (bd < BigDecimal.ZERO || bd > BigDecimal(100)) return null
        return bd
    }

    fun formatPaiseAllowZero(paise: Long): String {
        val safe = paise.coerceAtLeast(0L)
        val rupees = safe / 100L
        val rem = safe % 100L
        return if (rem == 0L) rupees.toString() else String.format(Locale.US, "%d.%02d", rupees, rem)
    }

    private fun formatPercentFromPaise(subtotalPaise: Long, discountPaise: Long): String {
        if (subtotalPaise <= 0L || discountPaise <= 0L) return "0"
        return BigDecimal(discountPaise)
            .multiply(BigDecimal(100))
            .divide(BigDecimal(subtotalPaise), 2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    private fun sanitizeDecimalCharacters(raw: String, maxLen: Int): String {
        val sb = StringBuilder()
        var dotSeen = false
        for (ch in raw) {
            if (sb.length >= maxLen) break
            when {
                ch.isDigit() -> sb.append(ch)
                ch == '.' && !dotSeen -> {
                    sb.append('.')
                    dotSeen = true
                }
            }
        }
        return sb.toString()
    }
}
