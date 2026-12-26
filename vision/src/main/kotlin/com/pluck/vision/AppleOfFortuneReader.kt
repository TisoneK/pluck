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

    // The account-balance pill on non-game LineBet screens sits top-left (the
    // in-game balance is centred instead and read separately). Ratios of the
    // frame; also the crop the Android recognizer OCRs on unknown screens.
    const val ACCOUNT_PILL_TOP = 0.03
    const val ACCOUNT_PILL_BOTTOM = 0.13
    const val ACCOUNT_PILL_RIGHT = 0.32

    fun interpret(
        board: BoardReading,
        boxes: List<TextBox>,
        cardCashOuts: List<CashOut>,
    ): ParsedScreen {
        if (board.screen == ScreenKind.UNKNOWN) {
            // Not a game screen, but the LineBet account balance still shows in
            // the top-left pill on the lobby/menu/games tab. Read it (currency-
            // gated so nothing else is mistaken for it) so the readout can keep
            // the balance fresh off a game, while staying "paused".
            val accountBalance =
                MoneyOcr.pickBalance(boxes, left = 0.0, top = ACCOUNT_PILL_TOP, right = ACCOUNT_PILL_RIGHT, bottom = ACCOUNT_PILL_BOTTOM)
            return ParsedScreen(
                GameState(screen = ScreenKind.UNKNOWN, balance = accountBalance),
                board.confidence,
            )
        }

        val ladder = LadderReader.read(boxes)
        val cardMultipliers = cardCashOuts.sortedBy { it.row }.map { it.multiplier }
        val alignment =
            if (ladder.multipliers.isEmpty()) null
            else LadderReader.align(ladder.multipliers, cardMultipliers)
        val readCashOuts = readCashOutsFor(ladder, alignment)

        val balance = MoneyOcr.pick(boxes, left = LABEL_COLUMN_RIGHT, top = 0.0, right = 1.0, bottom = 0.12)
        val stake = MoneyOcr.pick(boxes, left = LABEL_COLUMN_RIGHT, top = 0.92, right = 0.70, bottom = 1.0)

        // Winnings: while picking, the "CURRENT WINNINGS" bar sits just above the
        // cash-out button (bottom band). On a revealed win, the "You won …" amount
        // is centred on the dimmed board, so read that band too and prefer it.
        val winningsBar = MoneyOcr.pick(boxes, left = LABEL_COLUMN_RIGHT, top = 0.82, right = 1.0, bottom = 0.92)
        val wonAmount =
            if (board.screen == ScreenKind.REVEALED_WIN)
                MoneyOcr.pick(boxes, left = 0.10, top = 0.40, right = 0.90, bottom = 0.64)
            else null
        val winnings = wonAmount ?: winningsBar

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
            winnings = winnings,
            readCashOuts = readCashOuts,
        )

        // Confidence reflects how sure we are of the *screen* (the classifier's
        // job), so a well-recognised screen always confirms and is shown. A
        // ladder that does not align to the card is NOT a reason to distrust the
        // whole read: it is reported as-read in readCashOuts, and the card's §4
        // verify flags any mismatch at the point an action would use it (ADR-1).
        // Tying screen confidence to ladder alignment previously sank real
        // READY/PICKING reads below the confirm gate, so nothing was ever shown.
        return ParsedScreen(state, board.confidence)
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
