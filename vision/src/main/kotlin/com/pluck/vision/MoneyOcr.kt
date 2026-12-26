package com.pluck.vision

import com.pluck.core.model.Money

/**
 * Parses money the OCR read (balance, stake, winnings) into exact [Money],
 * tolerating currency words/symbols and thousands separators. Pure and testable
 * independently of the OCR engine (ADR-1).
 */
object MoneyOcr {

    /** Parse a single money string like "3.86 KSh" or "1,234.50" into [Money]. */
    fun parse(raw: String): Money? {
        val kept = raw.filter { it.isDigit() || it == '.' || it == ',' }
        if (kept.none { it.isDigit() }) return null

        // The last '.' or ',' is the decimal separator only if 1–2 digits follow
        // it; otherwise every separator is a thousands separator.
        val sepIndex = maxOf(kept.lastIndexOf('.'), kept.lastIndexOf(','))
        val decimalSep = sepIndex >= 0 && (kept.length - sepIndex - 1) in 1..2

        val intDigits: String
        val fracDigits: String
        if (decimalSep) {
            intDigits = kept.substring(0, sepIndex).filter { it.isDigit() }
            fracDigits = kept.substring(sepIndex + 1).filter { it.isDigit() }
        } else {
            intDigits = kept.filter { it.isDigit() }
            fracDigits = ""
        }
        if (intDigits.isEmpty() && fracDigits.isEmpty()) return null

        val shillings = if (intDigits.isEmpty()) 0L else intDigits.toLong()
        val cents = when (fracDigits.length) {
            0 -> 0L
            1 -> fracDigits.toLong() * 10
            else -> fracDigits.take(2).toLong()
        }
        return Money(shillings * 100 + cents)
    }

    /**
     * Pick the money value from the text boxes whose centre falls in a ratio
     * rectangle (e.g. the balance band or the winnings bar), preferring the
     * highest-confidence parseable box.
     */
    fun pick(
        boxes: List<TextBox>,
        left: Double, top: Double, right: Double, bottom: Double,
    ): Money? =
        boxes
            .filter { it.centerX in left..right && it.centerY in top..bottom }
            .sortedByDescending { it.confidence }
            .firstNotNullOfOrNull { parse(it.text) }
}
