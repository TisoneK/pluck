package com.pluck.app.eyes

/**
 * Live Eyes: captures the screen with the MediaProjection API (spec §6 Live /
 * Watch-only). Requires the one-time projection consent dialog; the capture
 * runs inside the foreground service.
 *
 * STUB: wiring MediaProjection + ImageReader into [Frame]s is implemented when
 * screen capture is brought up on the target phone (spec §11 checklist).
 */
class MediaProjectionScreenReader : ScreenReader {

    override suspend fun capture(): Frame? {
        // TODO: pull the latest image from the ImageReader bound to the
        //  VirtualDisplay and wrap it as a Frame.
        TODO("MediaProjection capture not yet implemented")
    }

    override fun close() {
        // TODO: stop the VirtualDisplay and release the projection.
    }
}
