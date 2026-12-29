package com.pluck.core.logbook

import com.pluck.core.model.Mode
import com.pluck.core.model.Money
import com.pluck.core.model.RevealedBoard
import com.pluck.core.model.RoundResult
import com.pluck.core.model.StopReason

/**
 * One row in the logbook (spec §10). Times are epoch milliseconds so this
 * stays Android-free; the UI formats them.
 */
data class RoundRecord(
    val sessionId: String,
    val timestampMillis: Long,
    val cardName: String,
    val mode: Mode,
    val stake: Money,
    /** 0-based column picked, or null if the round did not reach a pick. */
    val tilePicked: Int?,
    /** Cash-out multiplier taken, or null if not cashed out. */
    val cashOutMultiplier: Double?,
    val result: RoundResult,
    val balanceBefore: Money?,
    val balanceAfter: Money?,
    /** Any error noted during the round, else null. */
    val error: String? = null,
    /**
     * The full revealed board for this round — per ladder row, which column(s)
     * held the stale-apple bomb — stitched across the end-of-round reveal frames
     * (ADR-3, B-2026-12-29-1). Null when the round produced no confident reveal
     * read (couldn't-read ⇒ record nothing, never a guess — spec §8).
     */
    val revealedBoard: RevealedBoard? = null,
)

/**
 * A session summary (spec §9 Summary, §10). Daily totals are derived by
 * summing a day's sessions; the live daily figure is held in persistence so it
 * survives a restart (spec §5).
 */
data class SessionRecord(
    val sessionId: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val cardName: String,
    val mode: Mode,
    val roundsPlayed: Int,
    val profit: Money,
    /** Why the session ended, or null while it is still running. */
    val stopReason: StopReason?,
)
