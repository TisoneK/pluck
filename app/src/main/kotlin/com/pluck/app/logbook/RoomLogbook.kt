package com.pluck.app.logbook

import com.pluck.app.logbook.room.LogbookDao
import com.pluck.app.logbook.room.RoundEntity
import com.pluck.app.logbook.room.SessionEntity
import com.pluck.core.logbook.Logbook
import com.pluck.core.logbook.RoundRecord
import com.pluck.core.logbook.SessionRecord
import com.pluck.core.model.Mode
import com.pluck.core.model.Money
import com.pluck.core.model.RevealedBoard
import com.pluck.core.model.RoundResult
import com.pluck.core.model.StopReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Persistent logbook backed by Room (spec §10). Daily totals survive restarts
 * and reboots because they are read back from the database (spec §5). No
 * passwords are ever written here (spec §10).
 */
class RoomLogbook(private val dao: LogbookDao) : Logbook {

    override suspend fun startSession(record: SessionRecord): String = withContext(Dispatchers.IO) {
        val id = record.sessionId.ifEmpty { UUID.randomUUID().toString() }
        dao.upsertSession(record.copy(sessionId = id).toEntity())
        id
    }

    override suspend fun recordRound(record: RoundRecord) = withContext(Dispatchers.IO) {
        dao.insertRound(record.toEntity())
    }

    override suspend fun endSession(
        sessionId: String,
        endedAtMillis: Long,
        profit: Money,
        reason: StopReason?,
    ) = withContext(Dispatchers.IO) {
        val existing = dao.recentSessions(Int.MAX_VALUE).firstOrNull { it.sessionId == sessionId }
            ?: return@withContext
        dao.upsertSession(
            existing.copy(
                endedAtMillis = endedAtMillis,
                profitCents = profit.cents,
                stopReason = reason?.name,
            ),
        )
    }

    override suspend fun dailyProfit(dayStartMillis: Long): Money = withContext(Dispatchers.IO) {
        Money.cents(dao.dailyProfitCents(dayStartMillis))
    }

    override suspend fun recentSessions(limit: Int): List<SessionRecord> = withContext(Dispatchers.IO) {
        dao.recentSessions(limit).map { it.toRecord() }
    }
}

// ---- mapping ----------------------------------------------------------------

private fun SessionRecord.toEntity() = SessionEntity(
    sessionId = sessionId,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    cardName = cardName,
    mode = mode.name,
    roundsPlayed = roundsPlayed,
    profitCents = profit.cents,
    stopReason = stopReason?.name,
)

private fun SessionEntity.toRecord() = SessionRecord(
    sessionId = sessionId,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    cardName = cardName,
    mode = Mode.valueOf(mode),
    roundsPlayed = roundsPlayed,
    profit = Money.cents(profitCents),
    stopReason = stopReason?.let { StopReason.valueOf(it) },
)

private fun RoundRecord.toEntity() = RoundEntity(
    sessionId = sessionId,
    timestampMillis = timestampMillis,
    cardName = cardName,
    mode = mode.name,
    stakeCents = stake.cents,
    tilePicked = tilePicked,
    cashOutMultiplier = cashOutMultiplier,
    result = result.name,
    balanceBeforeCents = balanceBefore?.cents,
    balanceAfterCents = balanceAfter?.cents,
    error = error,
    revealedBoard = revealedBoard?.encode(),
)

@Suppress("unused") // kept for symmetry; History maps sessions, not rounds, today.
private fun RoundEntity.toRecord() = RoundRecord(
    sessionId = sessionId,
    timestampMillis = timestampMillis,
    cardName = cardName,
    mode = Mode.valueOf(mode),
    stake = Money.cents(stakeCents),
    tilePicked = tilePicked,
    cashOutMultiplier = cashOutMultiplier,
    result = RoundResult.valueOf(result),
    balanceBefore = balanceBeforeCents?.let { Money.cents(it) },
    balanceAfter = balanceAfterCents?.let { Money.cents(it) },
    error = error,
    revealedBoard = revealedBoard?.let { RevealedBoard.decode(it) },
)
