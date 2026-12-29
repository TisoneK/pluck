package com.pluck.vision

import com.pluck.core.model.ScreenKind

/** A screen classification with how confident the vision is (0..1). */
data class BoardReading(val screen: ScreenKind, val confidence: Double)

/**
 * Phase 1 recognition for Apple of Fortune: classify which screen a frame shows,
 * using region colour statistics in **ratio** coordinates (so it is resolution
 * independent) rather than fixed pixels or OCR. Thresholds were measured on real
 * reference frames; they will firm up as more samples are added.
 *
 * Deliberately avoids the top status band (balance): it is masked in the
 * committed fixtures and varies on-device, so classification must not depend on
 * it. OCR of multipliers/balance and `rowsClimbed` arrive in Phase 2 (ADR-1).
 */
object AppleOfFortuneVision {

    /** Classify [img] into a [ScreenKind] with a confidence. */
    fun classify(img: PixelImage): BoardReading {
        // --- Result overlay FIRST, on signals with wide margins. -------------
        // A win/loss screen dims almost the entire board and shows a bright green
        // action button ("PLAY AGAIN") in the lower third. Both are measured far
        // from any other screen (dim ~0.99 vs ≤0.85 in play; button ~0.12 vs
        // ≤0.02 when absent), so the result overlay is detected without leaning
        // on the board's bright-green fraction — which, on the dimmed result
        // screen, is only ~0.044 and tipped under the game threshold on-device
        // (dark mode / heavier dimming), making win/loss flicker to UNKNOWN.
        val dim = fraction(img, 0.05, 0.12, 0.97, 0.85) { r, g, b ->
            (r + g + b) / 3 < 70
        }
        val actionButton = fraction(img, 0.10, 0.66, 0.92, 0.99) { r, g, b ->
            g > 120 && g > r * 1.4 && g > b * 1.4
        }
        if (dim >= RESULT_DIM_MIN && actionButton >= RESULT_BUTTON_MIN) {
            // Loss shows a wide white "Better luck next time!" banner across the
            // middle; a win's "Win" text does not fill that band, so a white
            // banner means loss.
            val bannerWhite = fraction(img, 0.08, 0.37, 0.95, 0.50) { r, g, b ->
                r > 150 && g > 150 && b > 150
            }
            return if (bannerWhite >= LOSS_WHITE_MIN) {
                BoardReading(ScreenKind.REVEALED_LOSS, conf(bannerWhite - LOSS_WHITE_MIN, 0.03))
            } else {
                BoardReading(ScreenKind.REVEALED_WIN, conf(LOSS_WHITE_MIN - bannerWhite, 0.03))
            }
        }

        // --- Non-gameplay guard. ---------------------------------------------
        // A playable board sits on the bright jungle art (part of the game canvas,
        // so it holds across the app's light/dark theme). Loading/splash/lobby
        // lack it → UNKNOWN so the loop stops (spec §8).
        val jungle = fraction(img, 0.0, 0.12, 1.0, 1.0) { r, g, b ->
            g > 90 && g > r * 1.2 && g > b * 1.2
        }
        if (jungle < JUNGLE_MIN) {
            return BoardReading(ScreenKind.UNKNOWN, conf(JUNGLE_MIN - jungle, 0.03))
        }

        // --- A playable board. ------------------------------------------------
        // A solid green bottom bar ("Take winnings") means a round is in progress;
        // without it the board is ready to start.
        val greenBottom = fraction(img, 0.10, 0.88, 0.90, 0.99) { r, g, b ->
            g > 110 && g > r * 1.3 && g > b * 1.3
        }
        return if (greenBottom >= PICKING_GREEN_MIN) {
            BoardReading(ScreenKind.PICKING, conf(greenBottom - PICKING_GREEN_MIN, 0.20))
        } else {
            BoardReading(ScreenKind.READY, conf(PICKING_GREEN_MIN - greenBottom, 0.20))
        }
    }

    /** What a revealed tile cell shows (ADR-3): a bomb, a safe apple, or unreadable. */
    enum class RevealCell { BOMB, SAFE, AMBIGUOUS }

    /**
     * Classify one revealed tile cell by its **background** colour (ADR-3): on the
     * end-of-round reveal a safe tile is a red apple on a **green** background and a
     * bomb is the pale apple-core on a **red** background, so the dominant colour of
     * the cell area is the discriminator. [cx]/[cy] are the cell centre and
     * [halfW]/[halfH] its half-size, all in frame ratios.
     *
     * Returns [RevealCell.AMBIGUOUS] unless one colour clearly dominates and fills
     * at least [REVEAL_FILL_MIN] of the cell — that gate is what stops this firing
     * on a normal climbing board (wood/sprout tiles) or the dimmed result overlay,
     * where neither background is vivid. The thresholds are proven on synthetic
     * cells; they are refined/verified on the owner's real reveal recordings.
     */
    fun revealCell(img: PixelImage, cx: Double, cy: Double, halfW: Double, halfH: Double): RevealCell {
        val x0 = cx - halfW; val x1 = cx + halfW
        val y0 = cy - halfH; val y1 = cy + halfH
        val green = fraction(img, x0, y0, x1, y1) { r, g, b -> g > 90 && g > r * 1.2 && g > b * 1.2 }
        val red = fraction(img, x0, y0, x1, y1) { r, g, b -> r > 110 && r > g * 1.25 && r > b * 1.25 }
        return when {
            green >= REVEAL_FILL_MIN && green >= red -> RevealCell.SAFE
            red >= REVEAL_FILL_MIN && red > green -> RevealCell.BOMB
            else -> RevealCell.AMBIGUOUS
        }
    }

    /**
     * X-centres (ratios) of the 5 tile columns, for the tap plan. Measured from a
     * real board frame: the grid spans ~0.14–0.86, to the right of the ladder-label
     * column, giving 5 evenly-spaced centres. (Earlier 0.37–0.93 was a column too
     * far right.) The on-device tap-target preview is used to confirm/refine these.
     */
    fun tileColumnCenters(): List<Double> {
        val first = 0.21
        val last = 0.79
        val step = (last - first) / (COLUMNS - 1)
        return (0 until COLUMNS).map { first + it * step }
    }

    /** Confidence from how far a metric sits past its decision threshold. */
    private fun conf(margin: Double, scale: Double): Double =
        (0.6 + 0.38 * (margin / scale)).coerceIn(0.5, 0.98)

    /** Fraction of sampled pixels in a ratio-defined rectangle matching [pred]. */
    private inline fun fraction(
        img: PixelImage,
        x0: Double, y0: Double, x1: Double, y1: Double,
        pred: (r: Int, g: Int, b: Int) -> Boolean,
    ): Double {
        val xs0 = (x0 * img.width).toInt()
        val xs1 = (x1 * img.width).toInt()
        val ys0 = (y0 * img.height).toInt()
        val ys1 = (y1 * img.height).toInt()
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
                if (pred(r, g, b)) hit++
                total++
                x += STEP
            }
            y += STEP
        }
        return if (total == 0) 0.0 else hit.toDouble() / total
    }

    private const val COLUMNS = 5
    private const val STEP = 3

    // Thresholds measured on real reference frames (see test fixtures), each set
    // with margin to the nearest other screen so recognition survives on-device
    // theme/brightness shifts:
    //   result dim  : win/loss ≥0.987, next (play) ≤0.852  → cut 0.90
    //   result btn  : win/loss  0.121, non-result ≤0.016   → cut 0.05
    //   jungle game : play ≥0.054, non-game ≤0.019         → cut 0.03
    private const val JUNGLE_MIN = 0.03
    private const val RESULT_DIM_MIN = 0.90
    private const val RESULT_BUTTON_MIN = 0.05
    private const val LOSS_WHITE_MIN = 0.015
    private const val PICKING_GREEN_MIN = 0.20

    // A revealed cell's background must fill at least this fraction of the cell to
    // count as a confident bomb/safe read; below it the cell is AMBIGUOUS and the
    // row is dropped (couldn't-read ⇒ record nothing — spec §8). Set for a vivid
    // reveal; to be refined on the owner's real reveal frames (ADR-3).
    private const val REVEAL_FILL_MIN = 0.35
}
