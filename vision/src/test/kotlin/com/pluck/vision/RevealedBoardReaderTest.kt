package com.pluck.vision

import com.pluck.core.model.CashOut
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The revealed-board read + stitch is pure (ADR-3), so it is tested on synthetic
 * boards whose cells we paint green (safe) / red (bomb) / neutral (ambiguous) and
 * on synthetic ladder labels — no device, no real reveal frame needed. Tuning the
 * colour thresholds against real reveals is owner-on-device.
 */
class RevealedBoardReaderTest {

    // The full Apple of Fortune ladder (row 1 bottom → row 10 top).
    private val ladder = listOf(
        1.23, 1.54, 1.93, 2.41, 4.02, 6.71, 11.18, 27.97, 69.93, 349.68,
    ).mapIndexed { i, m -> CashOut(i + 1, m) }

    private val columns = AppleOfFortuneVision.tileColumnCenters()

    private enum class Cell { SAFE, BOMB, NEUTRAL }

    /**
     * A synthetic reveal frame: for each (rowY → 5 cells), paint a green block for
     * SAFE, a red block for BOMB, and a dark block for NEUTRAL around each tile
     * column centre. Everything else is dark.
     */
    private fun revealFrame(rows: Map<Double, List<Cell>>, w: Int = 360, h: Int = 788): PixelImage =
        object : PixelImage {
            override val width = w
            override val height = h
            override fun argb(x: Int, y: Int): Int {
                val xr = x.toDouble() / w
                val yr = y.toDouble() / h
                for ((rowY, cells) in rows) {
                    if (abs(yr - rowY) > 0.028) continue
                    columns.forEachIndexed { i, cx ->
                        if (abs(xr - cx) <= 0.055) {
                            return when (cells[i]) {
                                Cell.SAFE -> 0xFF2E7D32.toInt()   // vivid green bg
                                Cell.BOMB -> 0xFFC62828.toInt()   // vivid red bg
                                Cell.NEUTRAL -> 0xFF3A2A1A.toInt() // dark wood
                            }
                        }
                    }
                }
                return 0xFF101010.toInt()
            }
        }

    /** A ladder label box in the left column at [centerY]. */
    private fun label(multiplier: Double, centerY: Double): TextBox =
        TextBox(
            text = "x%.2f".format(multiplier),
            left = 0.02, right = 0.26,
            top = centerY - 0.02, bottom = centerY + 0.02,
            confidence = 0.95,
        )

    @Test fun reads_bomb_columns_of_each_readable_row() {
        // Two rows visible this frame: row 1 (bomb at col 2), row 5 (bombs at 0 and 3).
        val frame = revealFrame(
            mapOf(
                0.60 to listOf(Cell.SAFE, Cell.SAFE, Cell.BOMB, Cell.SAFE, Cell.SAFE),
                0.40 to listOf(Cell.BOMB, Cell.SAFE, Cell.SAFE, Cell.BOMB, Cell.SAFE),
            ),
        )
        val boxes = listOf(label(1.23, 0.60), label(4.02, 0.40))
        val rows = RevealedBoardReader.readRevealedRows(frame, boxes)

        assertEquals(2, rows.size)
        // readLabels sorts bottom (largest Y / smallest multiplier) first.
        val row1 = rows.first { abs(it.multiplier - 1.23) < 1e-6 }
        val row5 = rows.first { abs(it.multiplier - 4.02) < 1e-6 }
        assertEquals(listOf(2), row1.bombColumns)
        assertEquals(listOf(0, 3), row5.bombColumns)
    }

    @Test fun a_row_with_an_ambiguous_cell_is_dropped() {
        // One cell neutral (not a vivid reveal) ⇒ the whole row is not emitted.
        val frame = revealFrame(
            mapOf(0.60 to listOf(Cell.SAFE, Cell.NEUTRAL, Cell.BOMB, Cell.SAFE, Cell.SAFE)),
        )
        val rows = RevealedBoardReader.readRevealedRows(frame, listOf(label(1.23, 0.60)))
        assertTrue("ambiguous row must be silent, got $rows", rows.isEmpty())
    }

    @Test fun an_all_safe_row_reads_with_no_bombs() {
        val frame = revealFrame(
            mapOf(0.50 to listOf(Cell.SAFE, Cell.SAFE, Cell.SAFE, Cell.SAFE, Cell.SAFE)),
        )
        val rows = RevealedBoardReader.readRevealedRows(frame, listOf(label(2.41, 0.50)))
        assertEquals(1, rows.size)
        assertTrue(rows[0].bombColumns.isEmpty())
    }

    @Test fun no_labels_means_no_rows() {
        val frame = revealFrame(mapOf(0.60 to listOf(Cell.BOMB, Cell.SAFE, Cell.SAFE, Cell.SAFE, Cell.SAFE)))
        assertTrue(RevealedBoardReader.readRevealedRows(frame, emptyList()).isEmpty())
    }

    // ---- Stitcher ---------------------------------------------------------

    @Test fun stitch_merges_rows_from_several_frames_and_aligns_indices() {
        val stitcher = RevealedBoardStitcher()
        // Frame A shows rows 1 and 2; frame B scrolled up shows rows 2 and 5.
        stitcher.add(listOf(RevealedRow(1.23, listOf(2), 0.9), RevealedRow(1.54, listOf(0), 0.9)))
        stitcher.add(listOf(RevealedRow(1.54, listOf(0), 0.9), RevealedRow(4.02, listOf(1, 3), 0.9)))

        val board = stitcher.finalize(ladder)
        assertEquals(3, board.rows.size) // row 2 not double-counted
        assertEquals(listOf(1, 2, 5), board.rows.map { it.row })
        assertEquals(listOf(1.23, 1.54, 4.02), board.rows.map { it.multiplier })
        assertEquals(listOf(2), board.rows[0].bombColumns)
        assertEquals(listOf(1, 3), board.rows[2].bombColumns)
    }

    @Test fun stitch_prefers_the_fuller_read_for_a_repeated_row() {
        val stitcher = RevealedBoardStitcher()
        // First frame caught row 5 mid-flip (1 bomb); a later frame reads both.
        stitcher.add(listOf(RevealedRow(4.02, listOf(1), 0.95)))
        stitcher.add(listOf(RevealedRow(4.02, listOf(1, 3), 0.80)))
        val board = stitcher.finalize(ladder)
        assertEquals(1, board.rows.size)
        assertEquals("fuller read wins even at lower confidence", listOf(1, 3), board.rows[0].bombColumns)
    }

    @Test fun stitch_keys_by_multiplier_not_object_identity() {
        val stitcher = RevealedBoardStitcher()
        stitcher.add(listOf(RevealedRow(1.23, listOf(2), 0.9)))
        stitcher.add(listOf(RevealedRow(1.23, listOf(2), 0.9))) // same row again
        assertEquals(1, stitcher.finalize(ladder).rows.size)
    }

    @Test fun finalize_keeps_an_unaligned_row_with_index_zero() {
        val stitcher = RevealedBoardStitcher()
        stitcher.add(listOf(RevealedRow(1.23, listOf(2), 0.9), RevealedRow(99.99, listOf(0), 0.9)))
        val board = stitcher.finalize(ladder)
        // Not a contiguous ladder slice ⇒ per-value fallback: 1.23 resolves, 99.99 does not.
        val unknown = board.rows.first { abs(it.multiplier - 99.99) < 1e-6 }
        assertEquals(0, unknown.row)
        assertEquals(1, board.rows.first { abs(it.multiplier - 1.23) < 1e-6 }.row)
    }

    @Test fun empty_stitch_finalizes_to_empty_board() {
        assertTrue(RevealedBoardStitcher().finalize(ladder).isEmpty)
    }

    @Test fun reset_clears_the_accumulator() {
        val stitcher = RevealedBoardStitcher()
        stitcher.add(listOf(RevealedRow(1.23, listOf(2), 0.9)))
        stitcher.reset()
        assertTrue(stitcher.isEmpty)
        assertTrue(stitcher.finalize(ladder).isEmpty)
    }

    @Test fun end_to_end_read_then_stitch_from_two_frames() {
        val stitcher = RevealedBoardStitcher()
        // Frame 1: rows 1 and 2 on screen.
        stitcher.add(
            RevealedBoardReader.readRevealedRows(
                revealFrame(
                    mapOf(
                        0.62 to listOf(Cell.SAFE, Cell.SAFE, Cell.BOMB, Cell.SAFE, Cell.SAFE),
                        0.50 to listOf(Cell.BOMB, Cell.SAFE, Cell.SAFE, Cell.SAFE, Cell.SAFE),
                    ),
                ),
                listOf(label(1.23, 0.62), label(1.54, 0.50)),
            ),
        )
        // Frame 2: scrolled up, row 5 now readable.
        stitcher.add(
            RevealedBoardReader.readRevealedRows(
                revealFrame(mapOf(0.40 to listOf(Cell.SAFE, Cell.BOMB, Cell.SAFE, Cell.BOMB, Cell.SAFE))),
                listOf(label(4.02, 0.40)),
            ),
        )
        val board = stitcher.finalize(ladder)
        assertEquals(listOf(1, 2, 5), board.rows.map { it.row })
        assertEquals(listOf(2), board.rows[0].bombColumns)
        assertEquals(listOf(0), board.rows[1].bombColumns)
        assertEquals(listOf(1, 3), board.rows[2].bombColumns)
    }
}
