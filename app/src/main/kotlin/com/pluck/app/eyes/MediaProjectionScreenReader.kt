package com.pluck.app.eyes

import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection

/**
 * Live Eyes: captures the screen with MediaProjection + an ImageReader-backed
 * VirtualDisplay, wrapping the latest image as a [Frame] (spec §6 Live /
 * Watch-only).
 *
 * The projection consent is obtained by the UI and the [MediaProjection] handed
 * in here; this class owns the VirtualDisplay and ImageReader and releases them
 * in [close]. Stopping the projection itself is the caller's job (the service).
 */
class MediaProjectionScreenReader(
    projection: MediaProjection,
    private val width: Int,
    private val height: Int,
    densityDpi: Int,
) : ScreenReader {

    private val imageReader = ImageReader.newInstance(
        width,
        height,
        PixelFormat.RGBA_8888,
        /* maxImages = */ 2,
    )

    private val virtualDisplay: VirtualDisplay = projection.createVirtualDisplay(
        "pluck-eyes",
        width,
        height,
        densityDpi,
        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
        imageReader.surface,
        /* callback = */ null,
        /* handler = */ null,
    )

    /**
     * The newest frame, or null if none is ready yet (common for the first
     * poll right after the VirtualDisplay is created).
     */
    override suspend fun capture(): Frame? {
        val image = imageReader.acquireLatestImage() ?: return null
        return try {
            val plane = image.planes[0]
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            // ImageReader rows can be padded; account for it, then crop.
            val rowPadding = rowStride - pixelStride * width
            val paddedWidth = width + rowPadding / pixelStride
            val padded = Bitmap.createBitmap(paddedWidth, height, Bitmap.Config.ARGB_8888)
            padded.copyPixelsFromBuffer(plane.buffer)
            val bitmap = if (rowPadding == 0) {
                padded
            } else {
                Bitmap.createBitmap(padded, 0, 0, width, height).also { padded.recycle() }
            }
            Frame(bitmap = bitmap, timestampMillis = System.currentTimeMillis())
        } finally {
            image.close()
        }
    }

    override fun close() {
        virtualDisplay.release()
        imageReader.close()
    }
}
