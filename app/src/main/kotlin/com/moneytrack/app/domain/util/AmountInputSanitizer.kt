package com.moneytrack.app.domain.util

import java.math.BigDecimal

/**
 * Utilidad compartida para sanear, parsear y formatear entradas de montos monetarios.
 */
object AmountInputSanitizer {
    const val MAX_INTEGER_DIGITS = 12
    const val MAX_DECIMAL_DIGITS = 2
    const val MAX_AMOUNT = 999_999_999_999.99

    fun sanitize(raw: String): String {
        val normalized = raw.replace(',', '.')
        val builder = StringBuilder()
        var hasDecimalSeparator = false
        var integerDigits = 0
        var decimalDigits = 0

        for (ch in normalized) {
            when {
                ch.isDigit() -> {
                    if (!hasDecimalSeparator) {
                        if (integerDigits < MAX_INTEGER_DIGITS) {
                            builder.append(ch)
                            integerDigits++
                        }
                    } else if (decimalDigits < MAX_DECIMAL_DIGITS) {
                        builder.append(ch)
                        decimalDigits++
                    }
                }
                ch == '.' && !hasDecimalSeparator -> {
                    if (builder.isEmpty()) {
                        builder.append("0")
                        integerDigits = 1
                    }
                    builder.append('.')
                    hasDecimalSeparator = true
                }
            }
        }
        return builder.toString()
    }

    fun parsePositiveAmount(raw: String): Double? {
        val parsed = raw.replace(",", ".").toDoubleOrNull() ?: return null
        return parsed.takeIf { it.isFinite() && it > 0.0 }
    }

    fun formatEditable(amount: Double): String {
        return BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString()
    }
}
