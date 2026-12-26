package com.pluck.app.eyes.ocr

import com.pluck.app.eyes.Frame
import com.pluck.vision.TextBox

/**
 * Reads text off a frame into portable [TextBox]es (ADR-1). The interface keeps
 * the Android OCR engine behind a seam so the parsing logic in :vision stays
 * testable with synthetic boxes, and so a different reader can be swapped in.
 */
interface TextReader {
    fun read(frame: Frame): List<TextBox>
}
