package com.pluck.vision

import com.pluck.core.model.ScreenKind
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Recognition runs on a [PixelImage], so it is tested in pure JVM against the
 * committed masked reference frames (ADR-1) — no device, no Bitmap.
 */
class AppleOfFortuneVisionTest {

    private fun fixture(name: String): PixelImage {
        val url = checkNotNull(javaClass.classLoader.getResource("appleoffortune/$name")) {
            "missing fixture $name"
        }
        val img = ImageIO.read(url)
        return object : PixelImage {
            override val width = img.width
            override val height = img.height
            override fun argb(x: Int, y: Int) = img.getRGB(x, y)
        }
    }

    private fun assertScreen(name: String, expected: ScreenKind) {
        val reading = AppleOfFortuneVision.classify(fixture(name))
        assertEquals("screen for $name", expected, reading.screen)
        assertTrue("confidence for $name was ${reading.confidence}", reading.confidence >= 0.6)
    }

    @Test fun lobby_is_unknown() = assertScreen("01_lobby.jpg", ScreenKind.UNKNOWN)

    // Non-gameplay screens must not be mistaken for a board or a result: without
    // the jungle board background they are UNKNOWN so the loop stops (spec §8).
    @Test fun loading_blank_is_unknown() =
        assertScreen("06_loading_blank.jpg", ScreenKind.UNKNOWN)

    @Test fun splash_logo_is_unknown() =
        assertScreen("07_splash_logo.jpg", ScreenKind.UNKNOWN)

    @Test fun sports_lobby_is_unknown() =
        assertScreen("08_lobby_sports.jpg", ScreenKind.UNKNOWN)

    @Test fun fresh_board_is_ready() =
        assertScreen("02_board_fresh_row1_bottom.jpg", ScreenKind.READY)

    @Test fun midround_is_picking() =
        assertScreen("03_board_midround_scrolled.jpg", ScreenKind.PICKING)

    @Test fun win_result_is_revealed_win() =
        assertScreen("04_result_win.jpg", ScreenKind.REVEALED_WIN)

    @Test fun loss_result_is_revealed_loss() =
        assertScreen("05_result_loss.jpg", ScreenKind.REVEALED_LOSS)

    @Test fun tile_columns_are_five_increasing_ratios() {
        val cols = AppleOfFortuneVision.tileColumnCenters()
        assertEquals(5, cols.size)
        assertTrue(cols.zipWithNext().all { (a, b) -> b > a })
        // Measured grid: ~0.21 (left of centre, right of the label column) to ~0.79.
        assertTrue(cols.first() > 0.15 && cols.last() < 0.85)
    }
}
