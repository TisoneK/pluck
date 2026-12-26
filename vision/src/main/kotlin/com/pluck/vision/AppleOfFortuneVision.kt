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
        // Non-gameplay guard: the Apple of Fortune board sits on a bright jungle
        // background that is present on every game screen (even the dimmed result
        // overlays) and absent from loading/splash/lobby screens. Without it this
        // is not the game, so report UNKNOWN rather than mislabel a blank or
        // lobby screen as a board or a win (spec §8). Measured across two real
        // sessions: non-game ≤ 0.02, game ≥ 0.044.
        val jungle = fraction(img, 0.0, 0.12, 1.0, 1.0) { r, g, b ->
            g > 90 && g > r * 1.2 && g > b * 1.2
        }
        if (jungle < JUNGLE_MIN) {
            return BoardReading(ScreenKind.UNKNOWN, conf(JUNGLE_MIN - jungle, 0.03))
        }

        // How dimmed the left multiplier-label column is. Lowest in the lobby (no
        // dark pills), highest when a result overlay dims the whole board.
        val darkLeft = fraction(img, 0.03, 0.15, 0.27, 0.80) { r, g, b ->
            (r + g + b) / 3 < 60
        }
        if (darkLeft < LOBBY_DARK_MAX) {
            return BoardReading(ScreenKind.UNKNOWN, conf(LOBBY_DARK_MAX - darkLeft, 0.25))
        }

        if (darkLeft >= RESULT_DARK_MIN) {
            // Result overlay up. Loss shows a big white "Better luck" banner;
            // a win does not, so a white-text banner means loss.
            val bannerWhite = fraction(img, 0.08, 0.37, 0.95, 0.50) { r, g, b ->
                r > 150 && g > 150 && b > 150
            }
            return if (bannerWhite >= LOSS_WHITE_MIN) {
                BoardReading(ScreenKind.REVEALED_LOSS, conf(bannerWhite - LOSS_WHITE_MIN, 0.03))
            } else {
                BoardReading(ScreenKind.REVEALED_WIN, conf(LOSS_WHITE_MIN - bannerWhite, 0.03))
            }
        }

        // A playable board. A solid green bottom bar ("Take winnings") means a
        // round is in progress; without it the board is ready to start.
        val greenBottom = fraction(img, 0.10, 0.88, 0.90, 0.99) { r, g, b ->
            g > 110 && g > r * 1.3 && g > b * 1.3
        }
        return if (greenBottom >= PICKING_GREEN_MIN) {
            BoardReading(ScreenKind.PICKING, conf(greenBottom - PICKING_GREEN_MIN, 0.20))
        } else {
            BoardReading(ScreenKind.READY, conf(PICKING_GREEN_MIN - greenBottom, 0.20))
        }
    }

    /**
     * Approximate x-centres (ratios) of the 5 tile columns, for the tap plan.
     * Evenly spaced across the tile area to the right of the label column; will
     * be refined with per-frame detection later.
     */
    fun tileColumnCenters(): List<Double> {
        val first = 0.37
        val last = 0.93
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

    // Thresholds measured on real reference frames (see test fixtures).
    private const val JUNGLE_MIN = 0.03
    private const val LOBBY_DARK_MAX = 0.50
    private const val RESULT_DARK_MIN = 0.92
    private const val LOSS_WHITE_MIN = 0.015
    private const val PICKING_GREEN_MIN = 0.20
}
