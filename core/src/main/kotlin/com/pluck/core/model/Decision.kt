package com.pluck.core.model

/**
 * The next action the Brain decides on (spec §2). The Hands carry it out; in
 * Watch-only mode the UI merely shows it (spec §6).
 */
sealed interface Decision {

    /** Start a new round. */
    data object StartRound : Decision

    /**
     * Pick a tile in the current row. [column] is 0-based, or null to let the
     * Hands pick a column at random (used with [TileStrategy.Random] when the
     * Brain delegates the physical choice).
     */
    data class PickTile(val column: Int?) : Decision

    /** Cash out the current round at the rules' cash-out point. */
    data object CashOut : Decision

    /**
     * Do nothing yet — the screen is mid-transition and the Brain is waiting
     * for a stable read. The engine must honour timeouts so this never loops
     * forever (spec §8: a tap with no visible effect in time is a stop).
     */
    data object Wait : Decision

    /** Stop the session. Pluck does not guess past a stop (spec §8). */
    data class Stop(val reason: StopReason) : Decision
}

/**
 * Why Pluck stopped (spec §8). Every one of these must be testable on purpose
 * (spec §12).
 */
enum class StopReason {
    /** The owner pressed the stop button. */
    STOP_PRESSED,

    /** A session loss limit would be breached by the next round. */
    SESSION_LOSS_LIMIT,

    /** The session profit target was reached. */
    PROFIT_TARGET_REACHED,

    /** The per-session round cap was reached. */
    MAX_ROUNDS_REACHED,

    /** The daily loss limit would be breached by the next round. */
    DAILY_LOSS_LIMIT,

    /** The screen is unknown: pop-up, login, update, deposit page. */
    UNKNOWN_SCREEN,

    /** A tap produced no visible effect within the timeout. Never tap twice. */
    TAP_NO_EFFECT,

    /** Balance or stake on screen did not match what was expected. */
    BALANCE_MISMATCH,

    /** Multipliers/layout on screen differ from the game card (spec §4). */
    CARD_MISMATCH,

    /** Connection dropped, a call came in, the screen locked, app switched. */
    INTERRUPTED,

    /** Battery critically low. */
    BATTERY_LOW,
}
