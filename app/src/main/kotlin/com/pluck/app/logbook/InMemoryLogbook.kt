package com.pluck.app.logbook

import com.pluck.core.logbook.Logbook
import com.pluck.core.logbook.RoundRecord
import com.pluck.core.logbook.SessionRecord
import com.pluck.core.model.Money
import com.pluck.core.model.StopReason
import java.util.concurrent.ConcurrentHashMap

/**
 * A non-persistent logbook, for Replay and tests (spec §6, §12). Daily totals
 * reset with the process — fine when there is no real money involved.
 */
class InMemoryLogbook : Logbook {

    private val sessions = ConcurrentHashMap<String, SessionRecord>()
    private val rounds = mutableListOf<RoundRecord>()
    private var counter = 0L

    override suspend fun startSession(record: SessionRecord): String {
        val id = record.sessionId.ifEmpty { "mem-${counter++}" }
        sessions[id] = record.copy(sessionId = id)
        return id
    }

    override suspend fun recordRound(record: RoundRecord) {
        synchronized(rounds) { rounds += record }
    }

    override suspend fun endSession(
        sessionId: String,
        endedAtMillis: Long,
        profit: Money,
        reason: StopReason?,
    ) {
        sessions[sessionId]?.let {
            sessions[sessionId] = it.copy(endedAtMillis = endedAtMillis, profit = profit, stopReason = reason)
        }
    }

    override suspend fun dailyProfit(dayStartMillis: Long): Money =
        synchronized(rounds) {
            rounds.filter { it.timestampMillis >= dayStartMillis }
                .fold(Money.ZERO) { acc, r ->
                    val net = (r.balanceAfter ?: Money.ZERO) - (r.balanceBefore ?: Money.ZERO)
                    acc + net
                }
        }

    override suspend fun recentSessions(limit: Int): List<SessionRecord> =
        sessions.values.sortedByDescending { it.startedAtMillis }.take(limit)
}
