package com.pluck.app.logbook.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface LogbookDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: SessionEntity)

    @Insert
    suspend fun insertRound(round: RoundEntity)

    @Query("SELECT * FROM sessions ORDER BY startedAtMillis DESC LIMIT :limit")
    suspend fun recentSessions(limit: Int): List<SessionEntity>

    /**
     * Net profit for rounds on or after [dayStartMillis], summed from the
     * recorded balance change per round. Used to seed daily limits across
     * restarts (spec §5). Returns 0 when there are no rounds.
     */
    @Query(
        "SELECT COALESCE(SUM(balanceAfterCents - balanceBeforeCents), 0) FROM rounds " +
            "WHERE timestampMillis >= :dayStartMillis " +
            "AND balanceAfterCents IS NOT NULL AND balanceBeforeCents IS NOT NULL",
    )
    suspend fun dailyProfitCents(dayStartMillis: Long): Long
}
