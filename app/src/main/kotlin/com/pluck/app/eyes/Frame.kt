package com.pluck.app.eyes

import android.graphics.Bitmap

/**
 * One captured screen image with the time it was taken. The Eyes produce
 * frames; a [ScreenRecognizer] turns a frame into a
 * [com.pluck.core.model.GameState].
 */
data class Frame(
    val bitmap: Bitmap,
    val timestampMillis: Long,
)
