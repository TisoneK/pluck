package com.pluck.vision

/**
 * A piece of text the OCR read, with its bounding box in **ratio** coordinates
 * (0..1 of the frame). The parsing logic works on these so it is independent of
 * the OCR engine and testable with synthetic boxes (ADR-1); the Android ML Kit
 * reader in :app produces them from a frame.
 */
data class TextBox(
    val text: String,
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double,
    val confidence: Double = 1.0,
) {
    val centerX: Double get() = (left + right) / 2
    val centerY: Double get() = (top + bottom) / 2
}
