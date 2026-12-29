package com.pluck.vision

import com.pluck.core.model.CashOut
import com.pluck.core.model.RevealedBoard
import com.pluck.core.model.RevealedBoardRow
import kotlin.math.abs

/**
 * One ladder row as read from a single reveal frame (ADR-3): the row's unique
 * [multiplier] (the stitch key), the 0-based [bombColumns] whose tile is the
 * stale apple, and a [confidence]. Pure recognition output; the stitch turns a
 * stream of these (across the scroll frames) into one per-round [RevealedBoard].
 */
data class RevealedRow(
    val multiplier: Double,
    val bombColumns: List<Int>,
    val confidence: Double,
)

/**
 * Reads the bomb columns of every readable ladder row on one reveal frame
 * (ADR-3). Pure (works on a [PixelImage] + OCR [TextBox]es), so the grid sampling
 * and row-keying are JVM-unit-testable without a device.
 *
 * The full board is never in one frame — the app reveals and scrolls — so this
 * reads only what *this* frame shows; [RevealedBoardStitcher] merges frames.
 */
object RevealedBoardReader {

    // A revealed tile cell's half-size, in frame ratios. Width is just under half
    // the ~0.145 column pitch so a sample stays inside its own tile; height is a
    // modest band around the row's label Y. Refined on real reveal frames (ADR-3).
    private const val CELL_HALF_W = 0.055
    private const val CELL_HALF_H = 0.028

    /**
     * For each multiplier label read on [img] (via [LadderReader.readLabels]),
     * sample the 5 tile cells at that row's Y and classify each bomb/safe. A row
     * is emitted only when **every** cell reads confidently as a reveal cell;
     * an ambiguous cell (normal board, dimmed overlay) drops the whole row, so
     * this stays silent off a real reveal (spec §8: couldn't-read ⇒ nothing).
     */
    fun readRevealedRows(img: PixelImage, boxes: List<TextBox>): List<RevealedRow> {
        val columns = AppleOfFortuneVision.tileColumnCenters()
        return LadderReader.readLabels(boxes).mapNotNull { label ->
            val cells = columns.map { cx ->
                AppleOfFortuneVision.revealCell(img, cx, label.centerY, CELL_HALF_W, CELL_HALF_H)
            }
            if (cells.any { it == AppleOfFortuneVision.RevealCell.AMBIGUOUS }) return@mapNotNull null
            val bombs = cells.withIndex()
                .filter { it.value == AppleOfFortuneVision.RevealCell.BOMB }
                .map { it.index }
            RevealedRow(multiplier = label.multiplier, bombColumns = bombs, confidence = label.confidence)
        }
    }
}

/**
 * Accumulates per-frame [RevealedRow] reads into one per-round [RevealedBoard]
 * across the end-of-round reveal/scroll frames (ADR-3). Pure Kotlin with no
 * Android types, so the merge, the key-by-multiplier guard, and finalize are
 * JVM-unit-testable; `:app` owns only *when* to feed frames and finalize.
 *
 * Rows are keyed by their **unique** multiplier (2 dp, [MATCH_TOLERANCE]), so two
 * scroll frames showing the same physical row land on the same key — never a
 * double-count, never a mis-key. When two frames disagree about a row, the one
 * with more detected bombs wins, then the higher confidence — a partial read
 * (a cell caught mid-flip) never erases a fuller one.
 */
class RevealedBoardStitcher {

    private val byKey = LinkedHashMap<Long, RevealedRow>()

    /** Merge one frame's rows into the accumulated board. */
    fun add(rows: List<RevealedRow>) {
        for (row in rows) {
            val key = keyOf(row.multiplier)
            val existing = byKey[key]
            if (existing == null || prefers(row, existing)) byKey[key] = row
        }
    }

    /**
     * The stitched board, rows ordered bottom (smallest multiplier) first, with
     * each row's 1-based ladder index resolved by aligning the collected
     * multipliers to [cardCashOuts] ([LadderReader.align]); a row that does not
     * align keeps index 0 but keeps its multiplier and bombs.
     */
    fun finalize(cardCashOuts: List<CashOut>): RevealedBoard {
        if (byKey.isEmpty()) return RevealedBoard.EMPTY
        val rows = byKey.values.sortedBy { it.multiplier }
        val fullLadder = cardCashOuts.sortedBy { it.row }
        val alignment = LadderReader.align(rows.map { it.multiplier }, fullLadder.map { it.multiplier })
        val offset = (alignment as? Alignment.Aligned)?.offset
        return RevealedBoard(
            rows.mapIndexed { i, r ->
                val rowIndex = when {
                    offset != null -> fullLadder[offset + i].row
                    else -> rowFor(r.multiplier, fullLadder) ?: 0
                }
                RevealedBoardRow(row = rowIndex, multiplier = r.multiplier, bombColumns = r.bombColumns)
            },
        )
    }

    /** Clear the accumulator for the next round. */
    fun reset() = byKey.clear()

    val isEmpty: Boolean get() = byKey.isEmpty()

    /** A fuller read wins; ties break on confidence (ADR-3 merge rule). */
    private fun prefers(candidate: RevealedRow, existing: RevealedRow): Boolean =
        when {
            candidate.bombColumns.size != existing.bombColumns.size ->
                candidate.bombColumns.size > existing.bombColumns.size
            else -> candidate.confidence > existing.confidence
        }

    /** Key a multiplier at 2 dp so reads of the same row collide deterministically. */
    private fun keyOf(multiplier: Double): Long = Math.round(multiplier * 100.0)

    private fun rowFor(multiplier: Double, fullLadder: List<CashOut>): Int? =
        fullLadder.firstOrNull { abs(it.multiplier - multiplier) <= MATCH_TOLERANCE }?.row

    private companion object {
        const val MATCH_TOLERANCE = 0.02
    }
}
