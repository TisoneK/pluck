package com.pluck.app.eyes.vision

import android.graphics.Bitmap
import com.pluck.vision.PixelImage

/** [PixelImage] backed by an Android [Bitmap] (the on-device source). */
class BitmapImage(private val bitmap: Bitmap) : PixelImage {
    override val width: Int get() = bitmap.width
    override val height: Int get() = bitmap.height
    override fun argb(x: Int, y: Int): Int = bitmap.getPixel(x, y)
}
