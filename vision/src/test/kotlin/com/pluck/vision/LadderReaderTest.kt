package com.pluck.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LadderReaderTest {

    // Real Apple of Fortune ladder, bottom (row 1) → top (row 10).
    private val fullLadder =
        listOf(1.23, 1.54, 1.93, 2.41, 4.02, 6.71, 11.18, 27.97, 69.93, 349.68)

    /** Lay out labels in the left column: row 1 (first) lowest on screen. */
    private fun labelColumn(bottomToTop: List<Double>, prefix: String = "x "): List<TextBox> =
        bottomToTop.mapIndexed { i, m ->
            val y = 0.80 - i * 0.07
            TextBox("$prefix$m", left = 0.04, top = y - 0.02, right = 0.26, bottom = y + 0.02)
        }

    @Test fun reads_full_ladder_bottom_first() {
        val reading = LadderReader.read(labelColumn(fullLadder))
        assertEquals(fullLadder, reading.multipliers)
        assertTrue("confidence ${reading.confidence}", reading.confidence >= 0.6)
    }

    @Test fun ignores_boxes_outside_the_label_column() {
        val boxes = labelColumn(fullLadder) +
            // a board number and the balance, both outside the left column
            TextBox("2.46", left = 0.5, top = 0.4, right = 0.6, bottom = 0.44) +
            TextBox("KSh 512.00", left = 0.4, top = 0.02, right = 0.7, bottom = 0.06)
        assertEquals(fullLadder, LadderReader.read(boxes).multipliers)
    }

    @Test fun ignores_bare_integers() {
        val boxes = labelColumn(listOf(1.23, 1.54, 1.93)) +
            TextBox("5", left = 0.05, top = 0.5, right = 0.1, bottom = 0.54)
        assertEquals(listOf(1.23, 1.54, 1.93), LadderReader.read(boxes).multipliers)
    }

    @Test fun aligns_full_window_at_offset_zero() {
        assertEquals(Alignment.Aligned(0), LadderReader.align(fullLadder, fullLadder))
    }

    @Test fun aligns_scrolled_window_at_its_offset() {
        // Visible rows 3..8 → values 1.93 … 27.97, i.e. offset 2 into the full ladder.
        val window = fullLadder.subList(2, 8)
        assertEquals(Alignment.Aligned(2), LadderReader.align(window, fullLadder))
    }

    @Test fun rejects_a_ladder_that_is_not_a_slice() {
        assertEquals(Alignment.NoMatch, LadderReader.align(listOf(1.50, 2.00, 3.00), fullLadder))
    }

    @Test fun few_labels_are_low_confidence() {
        assertTrue(LadderReader.read(labelColumn(listOf(1.23, 1.54))).confidence < 0.6)
    }

    @Test fun readLabels_carries_each_multiplier_with_its_row_y_bottom_first() {
        val labels = LadderReader.readLabels(labelColumn(listOf(1.23, 1.54, 1.93)))
        assertEquals(listOf(1.23, 1.54, 1.93), labels.map { it.multiplier })
        // bottom row (row 1, 1.23) is lowest on screen = largest Y, listed first.
        assertTrue("rows must descend in Y", labels.zipWithNext().all { (a, b) -> a.centerY > b.centerY })
        // Y matches the synthetic layout (row 1 at ~0.80).
        assertEquals(0.80, labels.first().centerY, 1e-9)
    }
}
