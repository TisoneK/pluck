package com.pluck.app.card.appleoffortune

import android.graphics.Bitmap
import com.pluck.app.card.CardBinding
import com.pluck.app.eyes.Frame
import com.pluck.app.eyes.Reading
import com.pluck.app.eyes.ScreenRecognizer
import com.pluck.app.eyes.ocr.MlKitTextReader
import com.pluck.app.eyes.ocr.TextReader
import com.pluck.app.eyes.vision.BitmapImage
import com.pluck.app.hands.Tap
import com.pluck.app.hands.TapPlan
import com.pluck.cards.appleoffortune.AppleOfFortuneCard
import com.pluck.core.card.CardStatus
import com.pluck.core.card.GameCard
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.ScreenKind
import com.pluck.vision.AppleOfFortuneGeometry
import com.pluck.vision.AppleOfFortuneReader
import com.pluck.vision.AppleOfFortuneVision
import com.pluck.vision.TextBox

/**
 * Android binding for Apple of Fortune (spec §4): the rule-level
 * [AppleOfFortuneCard] plus the screen recognition and tap coordinates.
 *
 * Status starts at DRAFT; it moves to WATCH_ONLY once the recognizer reads
 * reliably, and to LIVE only after the §11 checklist passes.
 */
class AppleOfFortuneBinding : CardBinding {

    override val card = AppleOfFortuneCard(status = CardStatus.DRAFT)

    override val recognizer: ScreenRecognizer = AppleOfFortuneRecognizer(card = card)

    override val tapPlan: TapPlan = AppleOfFortuneTapPlan()
}

/**
 * Reads an Apple of Fortune frame into a [Reading] (spec §3, §4). A thin Android
 * adapter: classify the screen from pixels ([AppleOfFortuneVision]), OCR the text
 * ([TextReader]), then hand both to the pure [AppleOfFortuneReader] for
 * interpretation (ladder alignment, money, rows, confidence). UNKNOWN screens
 * skip OCR entirely.
 */
class AppleOfFortuneRecognizer(
    private val card: GameCard = AppleOfFortuneCard(),
    private val textReader: TextReader = MlKitTextReader(),
) : ScreenRecognizer {

    override fun recognize(frame: Frame): Reading {
        val image = BitmapImage(frame.bitmap)
        val board = AppleOfFortuneVision.classify(image)
        // On a game screen, OCR the whole frame. On an unknown screen we still
        // want the LineBet account balance (the top-left pill on the lobby/menu),
        // but not to OCR the rest of an arbitrary screen: read only a cropped
        // top-left strip, then map its boxes back to full-frame ratios.
        val boxes =
            if (board.screen == ScreenKind.UNKNOWN) readAccountPill(frame)
            else textReader.read(frame)
        val parsed = AppleOfFortuneReader.interpret(board, boxes, card.cashOuts)
        // Where to tap this frame (ratios), for the tap-target preview and the
        // tap plan — null off a board or when the active row can't be located.
        val geometry = AppleOfFortuneGeometry.locate(image, board.screen)
        return Reading(parsed.state, parsed.confidence, geometry)
    }

    private fun readAccountPill(frame: Frame): List<TextBox> {
        val w = frame.bitmap.width
        val h = frame.bitmap.height
        if (w <= 0 || h <= 0) return emptyList()
        val cw = (w * AppleOfFortuneReader.ACCOUNT_PILL_RIGHT).toInt().coerceIn(1, w)
        val ch = (h * AppleOfFortuneReader.ACCOUNT_PILL_BOTTOM).toInt().coerceIn(1, h)
        val crop = try {
            Bitmap.createBitmap(frame.bitmap, 0, 0, cw, ch)
        } catch (_: Exception) {
            return emptyList()
        }
        // Boxes come back in ratios of the crop; rescale to the full frame so the
        // reader's top-left region lines up.
        return textReader.read(Frame(crop, frame.timestampMillis)).map {
            it.copy(
                left = it.left * AppleOfFortuneReader.ACCOUNT_PILL_RIGHT,
                right = it.right * AppleOfFortuneReader.ACCOUNT_PILL_RIGHT,
                top = it.top * AppleOfFortuneReader.ACCOUNT_PILL_BOTTOM,
                bottom = it.bottom * AppleOfFortuneReader.ACCOUNT_PILL_BOTTOM,
            )
        }
    }
}

/**
 * Maps a Brain decision onto a tap point for Apple of Fortune (spec §3). STUB:
 * real coordinates come from the card's tap areas scaled to the device screen.
 */
class AppleOfFortuneTapPlan : TapPlan {

    override fun tapFor(decision: Decision, state: GameState): Tap? {
        // TODO: resolve from the card's reference tap areas for the current
        //  screen size. StartRound → start button; PickTile(col) → the tile in
        //  the current row; CashOut → the cash-out button.
        return null
    }
}
