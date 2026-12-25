package com.pluck.core.card

import com.pluck.core.model.CashOut
import com.pluck.core.model.GameState
import com.pluck.core.model.Money

/**
 * Everything the Brain needs to know about one game, and nothing the Brain is
 * allowed to assume on its own (spec §2, §3). Adding a game means adding a
 * card, not changing the Brain.
 *
 * This is the **rule-level** contract and is deliberately Android-free: the
 * card's screen recognition, reference images and tap coordinates live in the
 * Android layer (see `:app` `ScreenRecognizer` / `TapPlan`), which maps pixels
 * onto the [GameState] this contract speaks in.
 */
interface GameCard {

    /** Human-readable name, e.g. "Apple of Fortune". */
    val name: String

    /** How far along this card is (spec §3). */
    val status: CardStatus

    /** Tiles per row. Apple of Fortune: 5 (spec §4). */
    val tilesPerRow: Int

    /** Number of rows to climb. */
    val rows: Int

    /** The game's minimum allowed stake. */
    val minStake: Money

    /** The stake the card recommends / was validated at. */
    val recommendedStake: Money

    /** Cash-out points, by row. Read from the card, never hard-coded elsewhere. */
    val cashOuts: List<CashOut>

    /** Multiplier for a 1-based [row], or null if that row has no cash-out. */
    fun multiplierForRow(row: Int): Double? =
        cashOuts.firstOrNull { it.row == row }?.multiplier

    /**
     * Check that the live screen matches what the card expects — multipliers
     * and balance readability (spec §4: "If they differ from the card, stop.").
     */
    fun verify(state: GameState): CardVerification
}

/** Result of [GameCard.verify]. */
sealed interface CardVerification {
    /** The screen matches the card. */
    data object Ok : CardVerification

    /** The screen does not match; [detail] explains what differed. */
    data class Mismatch(val detail: String) : CardVerification
}
