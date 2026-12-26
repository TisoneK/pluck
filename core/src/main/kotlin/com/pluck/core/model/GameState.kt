package com.pluck.core.model

/**
 * A snapshot of what the Eyes read from the screen at one moment (spec §2).
 *
 * Everything the Brain needs to decide the next action must be expressed here;
 * the Brain never looks at pixels. Fields that could not be read are null, and
 * the Brain treats "couldn't read" as a reason to stop, not to guess (spec §8).
 */
data class GameState(
    /** Which screen the Eyes believe they are looking at. */
    val screen: ScreenKind,

    /** Account balance, or null if it could not be read. */
    val balance: Money? = null,

    /** Stake shown by the app for the current round, or null if unreadable. */
    val stake: Money? = null,

    /** Rows successfully climbed so far this round (0 = round not started). */
    val rowsClimbed: Int = 0,

    /**
     * Winnings read from the screen: the running cash-out amount while picking,
     * or the amount won on a revealed win. Null if not read. This is the money
     * at stake *on top of* the wager, i.e. what the app shows as current/you-won;
     * a loss is not expressed here (the stake is the amount lost).
     */
    val winnings: Money? = null,

    /** The result of the round if it has just resolved, else null. */
    val lastResult: RoundResult? = null,

    /**
     * Cash-out multipliers the Eyes read from the screen this round, or null if
     * not read. The game card compares these against its own to catch a game
     * that changed under it (spec §4: "If they differ from the card, stop.").
     */
    val readCashOuts: List<CashOut>? = null,
)

/** The kind of screen the Eyes recognise (spec §3, §8). */
enum class ScreenKind {
    /** A round can be started. */
    READY,

    /** A round is in progress and awaiting a tile pick. */
    PICKING,

    /** A round just resolved as a win (or a successful cash-out). */
    REVEALED_WIN,

    /** A round just resolved as a loss. */
    REVEALED_LOSS,

    /**
     * The screen is not one Pluck understands: pop-up, login, update prompt,
     * deposit page, or anything unrecognised. Pluck stops here (spec §8).
     */
    UNKNOWN,

    /**
     * The game was interrupted: connection dropped, a call came in, the screen
     * locked, or another app took over (spec §8).
     */
    INTERRUPTED,
}

/** How a round ended. */
enum class RoundResult { WIN, LOSS }
