package com.example.util

import com.example.data.model.PaymentMethod
import kotlin.math.roundToLong

data class SplitPaymentBreakdown(
    val totalPaise: Long,
    val upiPaise: Long,
    val cashPaise: Long
) {
    val effectiveMethod: PaymentMethod
        get() = when {
            upiPaise > 0L && cashPaise > 0L -> PaymentMethod.SPLIT
            upiPaise > 0L -> PaymentMethod.UPI
            else -> PaymentMethod.CASH
        }

    val isTrueSplit: Boolean
        get() = upiPaise > 0L && cashPaise > 0L
}

object SplitPaymentCalculator {

    fun sanitizeDecimalInput(raw: String): String {
        val sb = StringBuilder()
        var dotSeen = false
        var fracCount = 0
        for (ch in raw) {
            if (sb.length >= 10) break
            when {
                ch.isDigit() -> {
                    if (dotSeen) {
                        if (fracCount < 2) {
                            sb.append(ch)
                            fracCount++
                        }
                    } else {
                        sb.append(ch)
                    }
                }
                ch == '.' && !dotSeen -> {
                    sb.append('.')
                    dotSeen = true
                }
            }
        }
        return sb.toString()
    }

    fun evaluateInput(
        totalPaise: Long,
        rawUpiInput: String
    ): Pair<String, SplitPaymentBreakdown> {
        val safeTotal = totalPaise.coerceAtLeast(0L)
        val sanitized = sanitizeDecimalInput(rawUpiInput)
        if (sanitized.isBlank() || sanitized == ".") {
            return sanitized to SplitPaymentBreakdown(
                totalPaise = safeTotal,
                upiPaise = 0L,
                cashPaise = safeTotal
            )
        }
        val normalizedForParse = if (sanitized.startsWith(".")) "0$sanitized" else sanitized
        val parsedPaise = if (normalizedForParse.endsWith(".")) {
            BillAdjustmentCalculator.parseNonNegativeRupeesToPaise(normalizedForParse.dropLast(1))
        } else {
            BillAdjustmentCalculator.parseNonNegativeRupeesToPaise(normalizedForParse)
        } ?: 0L

        val clampedUpi = parsedPaise.coerceIn(0L, safeTotal)
        val cashPaise = (safeTotal - clampedUpi).coerceAtLeast(0L)
        val finalText = if (parsedPaise > safeTotal) {
            BillAdjustmentCalculator.formatPaiseAllowZero(clampedUpi)
        } else {
            sanitized
        }
        return finalText to SplitPaymentBreakdown(
            totalPaise = safeTotal,
            upiPaise = clampedUpi,
            cashPaise = cashPaise
        )
    }

    fun clampForTotalChange(
        totalPaise: Long,
        currentUpiInput: String
    ): Pair<String, SplitPaymentBreakdown> {
        val safeTotal = totalPaise.coerceAtLeast(0L)
        if (currentUpiInput.isBlank()) {
            return "" to SplitPaymentBreakdown(
                totalPaise = safeTotal,
                upiPaise = 0L,
                cashPaise = safeTotal
            )
        }
        return evaluateInput(safeTotal, currentUpiInput)
    }

    fun resolveForMethod(
        method: PaymentMethod,
        totalPaise: Long,
        splitBreakdown: SplitPaymentBreakdown
    ): Triple<PaymentMethod, Double, Double> {
        val safeTotal = totalPaise.coerceAtLeast(0L)
        return when (method) {
            PaymentMethod.CASH -> Triple(
                PaymentMethod.CASH,
                roundRupees(safeTotal / 100.0),
                0.0
            )
            PaymentMethod.UPI -> Triple(
                PaymentMethod.UPI,
                0.0,
                roundRupees(safeTotal / 100.0)
            )
            PaymentMethod.SPLIT -> {
                val upiPaise = splitBreakdown.upiPaise.coerceIn(0L, safeTotal)
                val cashPaise = (safeTotal - upiPaise).coerceAtLeast(0L)
                val effMethod = when {
                    upiPaise > 0L && cashPaise > 0L -> PaymentMethod.SPLIT
                    upiPaise > 0L -> PaymentMethod.UPI
                    else -> PaymentMethod.CASH
                }
                Triple(
                    effMethod,
                    roundRupees(cashPaise / 100.0),
                    roundRupees(upiPaise / 100.0)
                )
            }
            PaymentMethod.NONE -> Triple(PaymentMethod.NONE, 0.0, 0.0)
        }
    }

    fun formatSplitSummary(upiPaise: Long, cashPaise: Long): String {
        if (upiPaise <= 0L || cashPaise <= 0L) return ""
        return "Split: ${BusinessDayUtils.formatRupees(upiPaise)} UPI + ${BusinessDayUtils.formatRupees(cashPaise)} Cash"
    }

    private fun roundRupees(value: Double): Double =
        (value.coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0
}
