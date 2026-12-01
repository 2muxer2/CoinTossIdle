package com.cointoss.idle.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

enum class NumberFormatMode {
    SHORT,
    SCIENTIFIC,
}

object NumberFormatter {
    private val suffixes = arrayOf(
        "",
        "K",
        "M",
        "B",
        "T",
        "Qa",
        "Qi",
        "Sx",
        "Sp",
        "Oc",
        "No",
        "Dc",
    )

    fun formatMoney(value: Double, mode: NumberFormatMode = NumberFormatMode.SHORT): String {
        if (value.isNaN() || value.isInfinite()) return "\$∞"
        if (value < 0.0) return "-" + formatMoney(-value, mode)
        if (value < 0.005) return "\$0"

        if (value < 1_000.0) {
            val rounded = kotlin.math.round(value)
            return if (abs(value - rounded) < 0.01) {
                "\$${rounded.toLong()}"
            } else if (value < 100.0) {
                String.format(Locale.US, "\$%.2f", value)
            } else {
                String.format(Locale.US, "\$%.0f", value)
            }
        }

        if (mode == NumberFormatMode.SCIENTIFIC) {
            val exp = floor(log10(value)).toInt()
            val mantissa = value / 10.0.pow(exp)
            return String.format(Locale.US, "\$%.2fe%d", mantissa, exp)
        }

        val tier = (floor(log10(value)) / 3.0).toInt()
        if (tier >= suffixes.size) {
            val exp = floor(log10(value)).toInt()
            val mantissa = value / 10.0.pow(exp)
            return String.format(Locale.US, "\$%.2fe%d", mantissa, exp)
        }

        val scaled = value / 10.0.pow(tier * 3)
        val formatted = when {
            scaled >= 100.0 -> String.format(Locale.US, "%.0f", scaled)
            scaled >= 10.0 -> String.format(Locale.US, "%.1f", scaled)
            else -> String.format(Locale.US, "%.2f", scaled)
        }
        val clean = formatted.removeSuffix(".00").let { s ->
            if (s.contains('.') && s.endsWith('0')) s.dropLast(1) else s
        }
        return "\$$clean${suffixes[tier]}"
    }

    fun formatRate(value: Double, mode: NumberFormatMode = NumberFormatMode.SHORT): String {
        return "${formatMoney(value, mode)}/s"
    }
}
