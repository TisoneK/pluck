package com.pluck.core.model

/**
 * How the Brain chooses which tile to pick in a row (spec §4).
 *
 * Pluck never tries to *predict* where apples are (spec §1, Not goals) — these
 * strategies are blind choices, not predictions.
 */
sealed interface TileStrategy {

    /** Pick a column uniformly at random each row (the default). */
    data object Random : TileStrategy

    /** Always pick the same column. [column] is 0-based. */
    data class FixedColumn(val column: Int) : TileStrategy {
        init { require(column >= 0) { "column must be 0-based (>= 0), was $column" } }
    }
}
