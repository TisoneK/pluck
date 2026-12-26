package com.pluck.vision

import com.pluck.core.model.CashOut
import com.pluck.core.model.GameState
import com.pluck.core.model.ScreenKind

/** A parsed screen: the [GameState] plus how confident recognition is (ADR-1). */
data class ParsedScreen(val state: GameState, val confidence: Double)

/**
 * Turns a classified board plus OCR text boxes into a [GameState] with a
 * confidence (ADR-1). Pure, so the whole interpretation — ladder alignment,
 * money regions, row inference, and when to distrust a read — is unit-testable
 * with synthetic boxes; the Android layer only supplies pixels and OCR.
 */
object AppleOfFortuneReader {

    // Money regions, in frame ratios. The winnings/stake regions start right of
    // the left multiplier-label column so a ladder value is never mistaken for a
    // money amount.
    private const val LABEL_COLUMN_RIGHT = 0.28

    private const val UNALIGNED_CONFIDENCE = 0.4

    fun interpret(
        board: BoardReading,
        boxes: List<TextBox>,
        cardCashOuts: List<CashOut>,
    ): ParsedScreen {
        if (board.screen == ScreenKind.UNKNOWN) {
            return ParsedScreen(GameState(screen = ScreenKind.UNKNOWN), board.confidence)
        }

        val ladder = LadderReader.read(boxes)
        val cardMultipliers = cardCashOuts.sortedBy { it.row }.map { it.multiplier }
        val alignment =
            if (ladder.multipliers.isEmpty()) null
            else LadderReader.align(ladder.multipliers, cardMultipliers)
        val readCashOuts = readCashOutsFor(ladder, alignment)

        val balance = MoneyOcr.pick(boxes, left = LABEL_COLUMN_RIGHT, top = 0.0, right = 1.0, bottom = 0.12)
        val stake = MoneyOcr.pick(boxes, left = LABEL_COLUMN_RIGHT, top = 0.92, right = 0.70, bottom = 1.0)
        val winnings = MoneyOcr.pick(boxes, left = LABEL_COLUMN_RIGHT, top = 0.82, right = 1.0, bottom = 0.92)

        // The row is winnings / stake matched to a ladder multiplier. It needs a
        // real stake — never guess from a default, as a wrong stake gives a wrong
        // row. Unknown until both are read.
        val rowsClimbed =
            if (stake != null && winnings != null) {
                Invariants.rowFromWinnings(stake, winnings, cardCashOuts) ?: 0
            } else {
                0
            }

        val state = GameState(
            screen = board.screen,
            balance = balance,
            stake = stake,
            rowsClimbed = rowsClimbed,
            readCashOuts = readCashOuts,
        )

        // On a screen we may act on (ready/picking), a ladder that was read but
        // does not align to the card is a suspect read: lower the confidence so
        // the loop re-reads (clarify) instead of acting on a one-frame OCR glitch;
        // a persistent miss then stops at the confirm gate (ADR-1). Result screens
        // keep their confidence — there we only record the outcome, and the ladder
        // is dimmed and not needed.
        val actionable = board.screen == ScreenKind.READY || board.screen == ScreenKind.PICKING
        val ladderTrustworthy = alignment == null || alignment is Alignment.Aligned
        val confidence =
            if (!actionable || ladderTrustworthy) board.confidence
            else minOf(board.confidence, UNALIGNED_CONFIDENCE)

        return ParsedScreen(state, confidence)
    }

    private fun readCashOutsFor(ladder: LadderReading, alignment: Alignment?): List<CashOut>? =
        when (alignment) {
            null -> null
            is Alignment.Aligned ->
                ladder.multipliers.mapIndexed { i, m -> CashOut(alignment.offset + i + 1, m) }
            // Not a slice of the card's ladder: report as-read so that, if it is
            // ever acted on, the card's §4 verify still flags the mismatch.
            Alignment.NoMatch ->
                ladder.multipliers.mapIndexed { i, m -> CashOut(i + 1, m) }
        }
}
