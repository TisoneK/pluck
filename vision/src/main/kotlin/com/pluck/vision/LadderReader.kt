package com.pluck.vision

import kotlin.math.abs

/** The cash-out multipliers read from the left label column, bottom row first. */
data class LadderReading(val multipliers: List<Double>, val confidence: Double)

/**
 * One multiplier label read from the left ladder column, with its vertical centre
 * (ratio) so a caller can find the row's tiles at that Y (ADR-3). The multiplier
 * is the row's unique key; [centerY] locates the row on this frame.
 */
data class LadderLabel(val multiplier: Double, val centerY: Double, val confidence: Double)

/**
 * Where a read ladder window sits within a known full ladder. The board scrolls
 * and shows ~8 of 10 rows, so the read values are a contiguous slice of the full
 * ladder starting at [Aligned.offset] (0-based) — i.e. read[i] is full row
 * (offset + i + 1). [NoMatch] means the read values are not a slice of the full
 * ladder at all, which the loop treats as a mismatch to stop on (spec §4).
 */
sealed interface Alignment {
    data class Aligned(val offset: Int) : Alignment
    data object NoMatch : Alignment
}

/**
 * Reads the Apple of Fortune cash-out ladder from OCR text boxes, and aligns a
 * read window to a known full ladder. Reading the ladder from the screen — and
 * cross-checking it — is what lets the loop auto-configure and catch a ladder
 * that drifted from the card, rather than trusting a hard-coded one (ADR-1).
 */
object LadderReader {

    /** Multiplier labels sit in the left column; anything further right is board. */
    private const val LABEL_COLUMN_MAX = 0.32
    private const val LABEL_MIN_Y = 0.12
    private const val LABEL_MAX_Y = 0.85

    /** Multipliers are shown to 2 dp; this is the slack when matching values. */
    private const val MATCH_TOLERANCE = 0.02

    private val NUMBER = Regex("""\d{1,3}(?:[.,]\d{1,2})?""")

    /** Extract the ladder from [boxes], ordered bottom row (smallest) first. */
    fun read(boxes: List<TextBox>): LadderReading {
        val labels = readLabels(boxes)
        val multipliers = labels.map { it.multiplier }
        return LadderReading(multipliers, confidenceFor(multipliers, labels.map { it.confidence }))
    }

    /**
     * The multiplier labels of the left ladder column, each with its vertical
     * centre, ordered bottom row (smallest multiplier) first. One place filters
     * the label column so [read] and the revealed-board reader agree on what a
     * ladder label is (ADR-3).
     */
    fun readLabels(boxes: List<TextBox>): List<LadderLabel> =
        boxes
            .filter { it.right <= LABEL_COLUMN_MAX && it.centerY in LABEL_MIN_Y..LABEL_MAX_Y }
            .mapNotNull { box -> parseMultiplier(box.text)?.let { mult -> LadderLabel(mult, box.centerY, box.confidence) } }
            .sortedByDescending { it.centerY } // bottom of screen = row 1

    /** Find where [read] fits as a contiguous slice of [full] (by value). */
    fun align(read: List<Double>, full: List<Double>): Alignment {
        if (read.isEmpty() || read.size > full.size) return Alignment.NoMatch
        for (offset in 0..(full.size - read.size)) {
            if (read.indices.all { abs(read[it] - full[offset + it]) <= MATCH_TOLERANCE }) {
                return Alignment.Aligned(offset)
            }
        }
        return Alignment.NoMatch
    }

    private fun parseMultiplier(text: String): Double? {
        val match = NUMBER.find(text) ?: return null
        val value = match.value.replace(',', '.').toDoubleOrNull() ?: return null
        // A ladder label always has a fractional part (x1.23); a bare integer is
        // more likely a stray number, so require the decimal point.
        if (!match.value.contains('.') && !match.value.contains(',')) return null
        return if (value > 0) value else null
    }

    private fun confidenceFor(multipliers: List<Double>, ocrConfidences: List<Double>): Double {
        if (multipliers.size < 3) return 0.3 // too few labels to trust a ladder
        val monotonic = multipliers.zipWithNext().all { (a, b) -> b > a }
        val base = if (monotonic) 0.9 else 0.4
        val avgOcr = if (ocrConfidences.isEmpty()) 1.0 else ocrConfidences.average()
        return (base * avgOcr).coerceIn(0.0, 0.98)
    }
}
