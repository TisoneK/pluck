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
import com.pluck.core.model.CashOut
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.ScreenKind
import com.pluck.vision.Alignment
import com.pluck.vision.AppleOfFortuneVision
import com.pluck.vision.Invariants
import com.pluck.vision.LadderReader
import com.pluck.vision.LadderReading
import com.pluck.vision.MoneyOcr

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
 * Reads an Apple of Fortune frame into a [GameState] (spec §3, §4).
 *
 * The screen kind comes from [AppleOfFortuneVision] (Phase 1); the ladder,
 * balance, winnings and `rowsClimbed` come from OCR via a [TextReader] (Phase
 * 2, ADR-1). The read ladder is aligned to the card by value so the scrolling
 * board is handled and a drifted ladder is caught: when it does not align, the
 * rows are reported as-read so the card's §4 [GameCard.verify] flags the
 * mismatch and the Brain stops rather than guesses (spec §8). Fields that
 * cannot be read stay null.
 */
class AppleOfFortuneRecognizer(
    private val card: GameCard = AppleOfFortuneCard(),
    private val textReader: TextReader = MlKitTextReader(),
) : ScreenRecognizer {

    override fun recognize(frame: Frame): Reading {
        val board = AppleOfFortuneVision.classify(BitmapImage(frame.bitmap))
        // The lobby and unrecognised screens have no board to parse.
        if (board.screen == ScreenKind.UNKNOWN) {
            return Reading(GameState(screen = ScreenKind.UNKNOWN), board.confidence)
        }

        val boxes = textReader.read(frame)
        val ladder = LadderReader.read(boxes)
        val readCashOuts = alignToCard(ladder)
        val balance = MoneyOcr.pick(boxes, left = 0.30, top = 0.0, right = 1.0, bottom = 0.12)
        val stake = MoneyOcr.pick(boxes, left = 0.0, top = 0.92, right = 0.5, bottom = 1.0)
        val winnings = MoneyOcr.pick(boxes, left = 0.0, top = 0.82, right = 1.0, bottom = 0.92)

        val rowsClimbed = winnings
            ?.let { Invariants.rowFromWinnings(stake ?: card.recommendedStake, it, card.cashOuts) }
            ?: 0

        val state = GameState(
            screen = board.screen,
            balance = balance,
            stake = stake,
            rowsClimbed = rowsClimbed,
            readCashOuts = readCashOuts,
        )
        return Reading(state, board.confidence)
    }

    /** Assign true row numbers to the read ladder by aligning it to the card. */
    private fun alignToCard(ladder: LadderReading): List<CashOut>? {
        if (ladder.multipliers.isEmpty()) return null
        val cardMultipliers = card.cashOuts.sortedBy { it.row }.map { it.multiplier }
        return when (val alignment = LadderReader.align(ladder.multipliers, cardMultipliers)) {
            is Alignment.Aligned ->
                ladder.multipliers.mapIndexed { i, m -> CashOut(alignment.offset + i + 1, m) }
            // Not a slice of the card's ladder: report as-read (rows from the
            // bottom) so verify() reports the mismatch and the Brain stops.
            Alignment.NoMatch ->
                ladder.multipliers.mapIndexed { i, m -> CashOut(i + 1, m) }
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
