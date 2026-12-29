package com.pluck.core.model

import java.util.Locale

/**
 * The full set of stale-apple (bomb) positions revealed at the end of one round
 * (spec §10, ADR-3). The board is never visible in a single frame — the app
 * reveals every tile and auto-scrolls up — so this is stitched from the reveal
 * frames in `:vision`/`:app` and persisted here as plain data (so the logbook,
 * which is `:core`, can hold it without depending on `:vision`).
 *
 * [rows] are ordered bottom row (×1.23) first. Each row is keyed by its unique
 * multiplier; the 1-based ladder [RevealedBoardRow.row] is resolved at finalize
 * and is 0 when the row could not be aligned to the card ladder.
 */
data class RevealedBoard(val rows: List<RevealedBoardRow>) {

    val isEmpty: Boolean get() = rows.isEmpty()

    /**
     * A compact, reversible string for one database column / one export line:
     * rows joined by `|`, each `row:multiplier:c0,c1,...` (columns 0-based,
     * ascending; a row with no detected bomb has an empty column list). The
     * multiplier is formatted to 2 dp in [Locale.ROOT] so it round-trips the
     * same on every device. Empty board → empty string.
     */
    fun encode(): String =
        rows.joinToString("|") { r ->
            val cols = r.bombColumns.joinToString(",")
            "${r.row}:${formatMultiplier(r.multiplier)}:$cols"
        }

    companion object {
        val EMPTY = RevealedBoard(emptyList())

        private fun formatMultiplier(m: Double): String = String.format(Locale.ROOT, "%.2f", m)

        /** Inverse of [encode]. A blank/garbled string decodes to [EMPTY]. */
        fun decode(s: String?): RevealedBoard {
            if (s.isNullOrBlank()) return EMPTY
            val rows = s.split("|").mapNotNull { part ->
                val fields = part.split(":")
                if (fields.size != 3) return@mapNotNull null
                val row = fields[0].toIntOrNull() ?: return@mapNotNull null
                val mult = fields[1].toDoubleOrNull() ?: return@mapNotNull null
                val cols = fields[2]
                    .split(",")
                    .mapNotNull { it.trim().takeIf(String::isNotEmpty)?.toIntOrNull() }
                RevealedBoardRow(row = row, multiplier = mult, bombColumns = cols)
            }
            return RevealedBoard(rows)
        }
    }
}

/**
 * One revealed ladder row: its 1-based [row] (0 if unresolved), the row's unique
 * [multiplier] (the stitch key), and the 0-based [bombColumns] whose tile was the
 * stale apple. Bombs-per-row are fixed by the ladder (rows 1-4 = 1, 5-7 = 2,
 * 8-9 = 3, 10 = 4), but this records what was *read*, not what is expected.
 */
data class RevealedBoardRow(
    val row: Int,
    val multiplier: Double,
    val bombColumns: List<Int>,
)
