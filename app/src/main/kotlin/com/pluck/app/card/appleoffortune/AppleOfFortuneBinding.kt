package com.pluck.app.card.appleoffortune

import com.pluck.app.card.CardBinding
import com.pluck.app.eyes.Frame
import com.pluck.app.eyes.ScreenRecognizer
import com.pluck.app.hands.Tap
import com.pluck.app.hands.TapPlan
import com.pluck.cards.appleoffortune.AppleOfFortuneCard
import com.pluck.core.card.CardStatus
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.ScreenKind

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
 * Reads an Apple of Fortune frame into a [GameState] using reference images and
 * tap areas (spec §3, §4). STUB: template matching against the card's
 * references is implemented during the §11 bring-up.
 */
class AppleOfFortuneRecognizer : ScreenRecognizer {

    override fun recognize(frame: Frame): GameState {
        // TODO: match reference images to decide the ScreenKind, OCR the balance,
        //  stake and the three cash-out multipliers, and count rows climbed.
        //  Until then, report UNKNOWN so the Brain stops rather than guesses.
        return GameState(screen = ScreenKind.UNKNOWN)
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
