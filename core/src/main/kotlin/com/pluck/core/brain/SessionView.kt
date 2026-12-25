package com.pluck.core.brain

import com.pluck.core.model.Money

/**
 * A read-only snapshot of where the current session stands, as the Brain sees
 * it. Produced by [SessionTracker]; the Brain never mutates session state.
 */
data class SessionView(
    /** Rounds resolved so far this session. */
    val roundsPlayed: Int,
    /** Net session profit (negative = net loss). */
    val sessionProfit: Money,
    /** Net profit *today*, carried across app restarts and reboots (spec §5). */
    val dailyProfit: Money,
)

/**
 * Environmental signals that force a stop regardless of game state (spec §8).
 * Connection drops, incoming calls, screen locks and app switches arrive via
 * [com.pluck.core.model.ScreenKind.INTERRUPTED] instead.
 */
data class EnvironmentSignals(
    /** The owner pressed the stop button. */
    val stopRequested: Boolean = false,
    /** Battery is critically low. */
    val batteryLow: Boolean = false,
)
