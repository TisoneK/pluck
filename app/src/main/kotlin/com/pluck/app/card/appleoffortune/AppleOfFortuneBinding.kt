package com.pluck.app.card.appleoffortune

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
import com.pluck.vision.AppleOfFortuneReader
import com.pluck.vision.AppleOfFortuneVision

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
        val board = AppleOfFortuneVision.classify(BitmapImage(frame.bitmap))
        val boxes = if (board.screen == ScreenKind.UNKNOWN) emptyList() else textReader.read(frame)
        val parsed = AppleOfFortuneReader.interpret(board, boxes, card.cashOuts)
        return Reading(parsed.state, parsed.confidence)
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
