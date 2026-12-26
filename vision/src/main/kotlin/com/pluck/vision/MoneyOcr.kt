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

    /**
     * Pick the account balance from boxes in a region, with the conditions nested
     * from strict to loose so a weak OCR frame does not make us miss it, while a
     * stray figure (a badge count, a timer) is still never shown as a balance:
     *
     *  1. a clear currency amount — a number with a currency cue (symbol or code);
     *  2. failing that, a money-shaped number — one with a decimal or grouped-
     *     thousands separator — even if the currency marker was dropped by OCR.
     *
     * Both tiers are currency-agnostic, so it works whatever the account's
     * currency is (KSh, NGN, USD, KWD, ₦, non-Latin markers, …).
     */
    fun pickBalance(
        boxes: List<TextBox>,
        left: Double, top: Double, right: Double, bottom: Double,
    ): Money? {
        val inRegion = boxes
            .filter { it.centerX in left..right && it.centerY in top..bottom }
            .sortedByDescending { it.confidence }
        return inRegion.firstNotNullOfOrNull { if (hasCurrencyCue(it.text)) parse(it.text) else null }
            ?: inRegion.firstNotNullOfOrNull { if (isMoneyShaped(it.text)) parse(it.text) else null }
    }

    /**
     * A currency cue, by regex rather than a hardcoded list: any Unicode currency
     * symbol (\p{Sc} — $, €, £, ₦, ₹, ₵, …) or a short run of letters in any
     * script (\p{L} — a currency code/suffix like KSh, NGN, USD, KWD, or non-Latin
     * markers). Pairing one with a digit marks a currency amount, so it works for
     * any account's currency, not just symbol- or Latin-marked ones.
     */
    private val CURRENCY_CUE = Regex("""\p{Sc}|\p{L}{2,4}""")

    /** A money-shaped number: a decimal (101.8) or grouped thousands (12,500 / 1 234). */
    private val MONEY_SHAPE = Regex("""\d[.,]\d{1,2}(?!\d)|\d{1,3}(?:[., ]\d{3})+""")

    /** Tier 1: a number paired with a currency symbol or code. */
    private fun hasCurrencyCue(text: String): Boolean =
        text.any { it.isDigit() } && CURRENCY_CUE.containsMatchIn(text)

    /** Tier 2: a money-shaped number — excludes a bare count ("3") or a timer ("12:45"). */
    private fun isMoneyShaped(text: String): Boolean = MONEY_SHAPE.containsMatchIn(text)
}
