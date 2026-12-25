package com.pluck.core.model

/**
 * The rules for a session (spec §5). Set before a session and **locked while
 * it runs** — a [Rules] instance is immutable, and the engine must not swap it
 * mid-session.
 *
 * Start values in the spec are suggestions; validation only enforces that the
 * numbers are internally sane, not any particular values.
 */
data class Rules(
    /** Stake per round. Fixed for the session. */
    val stake: Money,

    /** 1-based row to cash out at (maps to a multiplier via the game card). */
    val cashOutRow: Int,

    /** Stop before a round whose worst case would reach this session loss. */
    val sessionLossLimit: Money,

    /** Stop once session profit reaches this target. */
    val sessionProfitTarget: Money,

    /** Hard cap on rounds in one session. */
    val maxRoundsPerSession: Int,

    /** Stop before a round whose worst case would reach this loss *today*. */
    val dailyLossLimit: Money,

    /** How tiles are chosen each row. */
    val tileStrategy: TileStrategy = TileStrategy.Random,
) {
    init {
        require(stake.cents > 0) { "stake must be positive, was $stake" }
        require(cashOutRow >= 1) { "cashOutRow must be >= 1, was $cashOutRow" }
        require(sessionLossLimit.cents > 0) { "sessionLossLimit must be positive, was $sessionLossLimit" }
        require(sessionProfitTarget.cents > 0) { "sessionProfitTarget must be positive, was $sessionProfitTarget" }
        require(maxRoundsPerSession >= 1) { "maxRoundsPerSession must be >= 1, was $maxRoundsPerSession" }
        require(dailyLossLimit.cents > 0) { "dailyLossLimit must be positive, was $dailyLossLimit" }
        require(dailyLossLimit >= sessionLossLimit) {
            "dailyLossLimit ($dailyLossLimit) should be >= sessionLossLimit ($sessionLossLimit)"
        }
    }

    companion object {
        /**
         * The spec's suggested starting values for Apple of Fortune (spec §5).
         * These are defaults for the Setup screen, not constraints.
         */
        val APPLE_OF_FORTUNE_DEFAULTS = Rules(
            stake = Money.shillings(2.0),
            cashOutRow = 1, // x1.23 (bottom row)
            sessionLossLimit = Money.shillings(10.0),
            sessionProfitTarget = Money.shillings(4.0),
            maxRoundsPerSession = 10,
            dailyLossLimit = Money.shillings(20.0),
            tileStrategy = TileStrategy.Random,
        )
    }
}
