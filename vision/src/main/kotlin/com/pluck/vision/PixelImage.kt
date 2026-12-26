package com.pluck.vision

/**
 * A read-only image the recognition logic works over, decoupled from Android's
 * `Bitmap` (ADR-1). Keeping the logic on this abstraction lets it run on a real
 * `Bitmap` on-device (the `BitmapImage` adapter in :app) and on a decoded test
 * image in a pure-JVM unit test, so recognition is testable against committed
 * reference frames.
 */
interface PixelImage {
    val width: Int
    val height: Int

    /** The pixel at ([x], [y]) packed as 0xAARRGGBB. */
    fun argb(x: Int, y: Int): Int
}
