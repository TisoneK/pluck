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

    // Winnings sanity bounds. A round pays at most stake × the top multiplier
    // (~349.68× on this card); the stake can't exceed the balance. The margins
    // leave room for a slightly stale balance/stake read, while still rejecting an
    // OCR value orders of magnitude too large.
    private const val MAX_WIN_OVER_STAKE = 360L
    private const val MAX_WIN_OVER_BALANCE = 400L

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
        // Discard an implausible winnings read: the most a round can pay is the
        // stake times the top ladder multiplier (~349.68×), and the stake can't
        // exceed the balance — so a value far beyond that (an OCR run-together of
        // several numbers) is garbage, not winnings, and must not be shown or held.
        val winnings = (wonAmount ?: winningsBar)?.takeIf { w -> isPlausibleWinnings(w, stake, balance) }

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

    /**
     * A winnings read is plausible only if it is within reach of a real round:
     * bounded by the stake (if read) times the top multiplier, else by the balance.
     * With neither anchor read, it can't be sanity-checked, so it is accepted.
     */
    private fun isPlausibleWinnings(
        winnings: com.pluck.core.model.Money,
        stake: com.pluck.core.model.Money?,
        balance: com.pluck.core.model.Money?,
    ): Boolean {
        if (winnings.cents <= 0) return false
        val ceiling = when {
            stake != null -> stake.cents * MAX_WIN_OVER_STAKE
            balance != null -> balance.cents * MAX_WIN_OVER_BALANCE
            else -> return true
        }
        return winnings.cents <= ceiling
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
