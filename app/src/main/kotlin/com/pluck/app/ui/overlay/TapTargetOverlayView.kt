package com.pluck.app.ui.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import com.pluck.vision.RatioPoint

/**
 * A full-screen, non-interactive overlay that marks where Pluck *would* tap: a
 * ring on each active-row tile and a distinct marker on the cash-out / start
 * button. Points are given in ratio coordinates and drawn against this view's own
 * pixel size, so they line up with the live screen without any display-metric
 * maths. Purely a validation aid — it dispatches nothing.
 */
class TapTargetOverlayView(context: Context) : View(context) {

    private var tiles: List<RatioPoint> = emptyList()
    private var button: RatioPoint? = null

    private val tileStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.parseColor("#4CD98B") // pluck_win green
    }
    private val tileCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#804CD98B")
    }
    private val buttonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.parseColor("#F0A92B") // pluck_gold
    }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }

    /** Set the targets (ratios). Pass empty / null to clear. */
    fun setTargets(tiles: List<RatioPoint>, button: RatioPoint?) {
        this.tiles = tiles
        this.button = button
        invalidate()
    }

    fun clear() = setTargets(emptyList(), null)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = w * 0.055f // tile marker radius, ~ half a tile column
        tiles.forEachIndexed { i, p ->
            val cx = (p.x * w).toFloat()
            val cy = (p.y * h).toFloat()
            canvas.drawCircle(cx, cy, r, tileCore)
            canvas.drawCircle(cx, cy, r, tileStroke)
            canvas.drawText((i + 1).toString(), cx, cy + 10f, label)
        }
        button?.let { p ->
            val cx = (p.x * w).toFloat()
            val cy = (p.y * h).toFloat()
            canvas.drawCircle(cx, cy, r * 0.8f, buttonPaint)
        }
    }
}
