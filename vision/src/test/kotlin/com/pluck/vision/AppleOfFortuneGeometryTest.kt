package com.pluck.vision

import com.pluck.core.model.ScreenKind
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppleOfFortuneGeometryTest {

    /** A synthetic board: a bright-green ladder pill (left column) centred at [pillY]. */
    private fun boardWithPill(pillY: Double?, w: Int = 120, h: Int = 240): PixelImage =
        object : PixelImage {
            override val width = w
            override val height = h
            override fun argb(x: Int, y: Int): Int {
                val xr = x.toDouble() / w
                val yr = y.toDouble() / h
                val inPill = pillY != null && xr < 0.13 && abs(yr - pillY) < 0.02
                return if (inPill) 0xFF4CAF50.toInt() else 0xFF123018.toInt()
            }
        }

    @Test fun tile_columns_span_the_measured_grid() {
        val cols = AppleOfFortuneVision.tileColumnCenters()
        assertEquals(5, cols.size)
        assertEquals(0.21, cols.first(), 1e-9)
        assertEquals(0.79, cols.last(), 1e-9)
        // evenly spaced
        val step = cols[1] - cols[0]
        for (i in 1 until cols.size) assertEquals(step, cols[i] - cols[i - 1], 1e-9)
    }

    @Test fun active_row_y_is_found_at_the_highlighted_pill() {
        val y = AppleOfFortuneGeometry.activeRowY(boardWithPill(0.60))
        assertNotNull(y)
        assertTrue("got $y", abs(y!! - 0.60) < 0.03)
    }

    @Test fun active_row_y_is_null_without_a_highlighted_pill() {
        assertNull(AppleOfFortuneGeometry.activeRowY(boardWithPill(null)))
    }

    @Test fun locate_picking_gives_five_tiles_at_the_active_row_and_a_cashout() {
        val g = AppleOfFortuneGeometry.locate(boardWithPill(0.60), ScreenKind.PICKING)
        assertNotNull(g)
        assertEquals(5, g!!.activeRowTiles.size)
        // tiles share the active-row Y and use the measured column X's
        val cols = AppleOfFortuneVision.tileColumnCenters()
        g.activeRowTiles.forEachIndexed { i, p ->
            assertEquals(cols[i], p.x, 1e-9)
            assertTrue(abs(p.y - 0.60) < 0.03)
        }
        assertNotNull(g.cashOut)   // a round is in progress
        assertNull(g.start)
    }

    @Test fun locate_ready_gives_a_start_not_a_cashout() {
        val g = AppleOfFortuneGeometry.locate(boardWithPill(0.60), ScreenKind.READY)
        assertNotNull(g)
        assertNotNull(g!!.start)
        assertNull(g.cashOut)
    }

    @Test fun locate_returns_null_off_a_board() {
        assertNull(AppleOfFortuneGeometry.locate(boardWithPill(0.60), ScreenKind.UNKNOWN))
        assertNull(AppleOfFortuneGeometry.locate(boardWithPill(0.60), ScreenKind.REVEALED_WIN))
    }

    @Test fun locate_is_null_when_the_active_row_cannot_be_found() {
        // No highlighted pill → row unknown → no geometry → caller must not tap.
        assertNull(AppleOfFortuneGeometry.locate(boardWithPill(null), ScreenKind.PICKING))
    }
}
