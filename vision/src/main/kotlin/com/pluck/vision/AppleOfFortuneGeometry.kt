package com.pluck.vision

import com.pluck.core.model.ScreenKind

/** A point on the screen in **ratio** coordinates (0..1 of the frame). */
data class RatioPoint(val x: Double, val y: Double)

/**
 * Where to tap on an Apple of Fortune board, in ratio coordinates (ADR-1). The
 * tap plan turns a Brain decision into one of these points; the Android layer
 * scales the ratio to real display pixels at dispatch time (so it is resolution-
 * independent and survives the half-res capture).
 *
 * Everything here is **measured per frame**, not fixed: the active row moves as
 * the board scrolls, so its Y is found from the highlighted (green) ladder pill;
 * the 5 tile column X's come from the measured grid layout. A null field means
 * that target could not be located this frame — the caller must then not tap
 * (spec §8).
 */
data class BoardGeometry(
    /** The 5 tiles of the active (next-to-pick) row, left→right. */
    val activeRowTiles: List<RatioPoint>,
    /** The cash-out ("TAKE WINNINGS") button, when a round is in progress. */
    val cashOut: RatioPoint?,
    /** The start/stake button, when the board is ready to start. */
    val start: RatioPoint?,
)

/**
 * Locates tap targets on an Apple of Fortune board from the pixels, so the tap
 * plan never uses fixed coordinates. Pure (works on a [PixelImage]), so the
 * geometry maths is unit-testable without a device; the on-device tap-target
 * preview confirms/refines the measured constants before any real tap fires.
 */
object AppleOfFortuneGeometry {

    // The active row is marked by the one highlighted (bright green) multiplier
    // pill in the left ladder column. Scan that column in horizontal bands and
    // take the band with the most bright-green — that pill's Y is the active row.
    private const val LADDER_X0 = 0.0
    private const val LADDER_X1 = 0.14
    private const val LADDER_Y0 = 0.12
    private const val LADDER_Y1 = 0.82
    private const val BAND = 0.025          // scan-band height (ratio)
    private const val ACTIVE_GREEN_MIN = 0.30 // min bright-green fill for a band to be the pill
    private const val STEP = 3

    // Buttons (ratios, measured from real frames; refined via the preview):
    // the TAKE WINNINGS bar spans the bottom; the STAKE button sits lower-right.
    private const val CASHOUT_X = 0.50
    private const val CASHOUT_Y = 0.95
    // The green STAKE button on the ready screen, measured from a real frame
    // (lower-right, beside the stake field) — not the bottom-centre.
    private const val START_X = 0.84
    private const val START_Y = 0.90

    /**
     * Locate the tap targets for the current [screen], or null if this is not a
     * board (no geometry to tap). Tile X's are the measured grid columns; the
     * active-row Y is found from the highlighted pill — null if it can't be found,
     * so the caller holds rather than taps a guessed row.
     */
    fun locate(img: PixelImage, screen: ScreenKind): BoardGeometry? {
        if (screen != ScreenKind.PICKING && screen != ScreenKind.READY) return null
        val y = activeRowY(img) ?: return null
        val tiles = AppleOfFortuneVision.tileColumnCenters().map { RatioPoint(it, y) }
        val cashOut = if (screen == ScreenKind.PICKING) RatioPoint(CASHOUT_X, CASHOUT_Y) else null
        val start = if (screen == ScreenKind.READY) RatioPoint(START_X, START_Y) else null
        return BoardGeometry(activeRowTiles = tiles, cashOut = cashOut, start = start)
    }

    /**
     * The Y (ratio) of the highlighted ladder pill — the active row — or null if
     * no band is green enough to be the pill (then the row is unknown this frame).
     */
    fun activeRowY(img: PixelImage): Double? {
        var bestY = -1.0
        var best = 0.0
        var top = LADDER_Y0
        while (top < LADDER_Y1) {
            val frac = brightGreenFraction(img, LADDER_X0, top, LADDER_X1, top + BAND)
            if (frac > best) {
                best = frac
                bestY = top + BAND / 2
            }
            top += BAND
        }
        return if (best >= ACTIVE_GREEN_MIN) bestY else null
    }

    /** Fraction of pixels in a ratio rectangle that are the app's bright UI green. */
    private fun brightGreenFraction(
        img: PixelImage,
        x0: Double, y0: Double, x1: Double, y1: Double,
    ): Double {
        val xs0 = (x0 * img.width).toInt().coerceIn(0, img.width - 1)
        val xs1 = (x1 * img.width).toInt().coerceIn(0, img.width)
        val ys0 = (y0 * img.height).toInt().coerceIn(0, img.height - 1)
        val ys1 = (y1 * img.height).toInt().coerceIn(0, img.height)
        var total = 0
        var hit = 0
        var y = ys0
        while (y < ys1) {
            var x = xs0
            while (x < xs1) {
                val c = img.argb(x, y)
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                if (g > 120 && g > r * 1.4 && g > b * 1.4) hit++
                total++
                x += STEP
            }
            y += STEP
        }
        return if (total == 0) 0.0 else hit.toDouble() / total
    }
}
