package com.pluck.app.eyes.ocr

import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pluck.app.eyes.Frame
import com.pluck.vision.TextBox

/**
 * On-device OCR using ML Kit's bundled, offline Latin text recognizer. Produces
 * line-level [TextBox]es with bounding boxes normalised to frame ratios so the
 * :vision parsers can use them unchanged.
 *
 * [read] blocks on the recognition task, so it must be called off the main
 * thread (the capture loop runs on a background dispatcher). Any failure yields
 * an empty list — the recognizer then reports no text rather than crashing, and
 * the loop treats missing fields as "couldn't read" (spec §8).
 */
class MlKitTextReader : TextReader {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override fun read(frame: Frame): List<TextBox> {
        val width = frame.bitmap.width.toDouble()
        val height = frame.bitmap.height.toDouble()
        if (width <= 0 || height <= 0) return emptyList()

        val input = InputImage.fromBitmap(frame.bitmap, 0)
        val result = try {
            Tasks.await(recognizer.process(input))
        } catch (_: Exception) {
            return emptyList()
        }

        val boxes = ArrayList<TextBox>()
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox ?: continue
                boxes += TextBox(
                    text = line.text,
                    left = box.left / width,
                    top = box.top / height,
                    right = box.right / width,
                    bottom = box.bottom / height,
                )
            }
        }
        return boxes
    }
}
