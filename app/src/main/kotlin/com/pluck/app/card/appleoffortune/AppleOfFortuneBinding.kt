package com.pluck.app.card.appleoffortune

import com.pluck.app.card.CardBinding
import com.pluck.app.eyes.Frame
import com.pluck.app.eyes.ScreenRecognizer
import com.pluck.app.eyes.vision.BitmapImage
import com.pluck.vision.AppleOfFortuneVision
import com.pluck.app.hands.Tap
import com.pluck.app.hands.TapPlan
import com.pluck.cards.appleoffortune.AppleOfFortuneCard
import com.pluck.core.card.CardStatus
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState

/**
 * Android binding for Apple of Fortune (spec §4): the rule-level
 * [AppleOfFortuneCard] plus the screen recognition and tap coordinates.
 *
 * Status starts at DRAFT; it moves to WATCH_ONLY once the recognizer reads
 * reliably, and to LIVE only after the §11 checklist passes.
 */
class AppleOfFortuneBinding : CardBinding {

    override val card = AppleOfFortuneCard(status = CardStatus.DRAFT)

    override val recognizer: ScreenRecognizer = AppleOfFortuneRecognizer()

    override val tapPlan: TapPlan = AppleOfFortuneTapPlan()
}

/**
 * Reads an Apple of Fortune frame into a [GameState] (spec §3, §4).
 *
 * Phase 1 (ADR-1): classify the screen from region colour statistics via
 * [AppleOfFortuneVision]. OCR of balance/stake/the cash-out ladder and counting
 * `rowsClimbed` arrive in Phase 2; an unrecognised screen stays UNKNOWN so the
 * Brain stops rather than guesses (spec §8).
 */
class AppleOfFortuneRecognizer : ScreenRecognizer {

    override fun recognize(frame: Frame): GameState {
        val reading = AppleOfFortuneVision.classify(BitmapImage(frame.bitmap))
        return GameState(screen = reading.screen)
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
