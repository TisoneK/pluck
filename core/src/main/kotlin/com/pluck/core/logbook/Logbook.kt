package com.pluck.core.logbook

import com.pluck.core.model.Money
import com.pluck.core.model.StopReason

/**
 * Records rounds and sessions (spec §2, §10). The contract is Android-free; the
 * Android layer backs it with a database (see `:app` `RoomLogbook`). A
 * null-object / in-memory implementation is enough for Replay and tests.
 *
 * Passwords are never captured or stored, and failure screenshots stay on the
 * phone, not in the logbook (spec §10).
 */
interface Logbook {

    /** Begin a session; returns its generated id. */
    suspend fun startSession(record: SessionRecord): String

    /** Append one round. */
    suspend fun recordRound(record: RoundRecord)

    /** Mark a session ended with its outcome. A null [reason] means a clean end. */
    suspend fun endSession(sessionId: String, endedAtMillis: Long, profit: Money, reason: StopReason?)

    /**
     * Net profit for the given local day (negative = loss), used to seed daily
     * limits across restarts (spec §5). [dayStartMillis] is the local midnight.
     */
    suspend fun dailyProfit(dayStartMillis: Long): Money

    /** Past sessions, newest first, for the History screen (spec §9). */
    suspend fun recentSessions(limit: Int = 50): List<SessionRecord>
}
