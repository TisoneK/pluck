package com.pluck.app.logbook.room

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A session row (spec §10). Money is stored in cents; enums by name. */
@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val sessionId: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val cardName: String,
    val mode: String,
    val roundsPlayed: Int,
    val profitCents: Long,
    val stopReason: String?,
)

/** A round row (spec §10). */
@Entity(tableName = "rounds")
data class RoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val timestampMillis: Long,
    val cardName: String,
    val mode: String,
    val stakeCents: Long,
    val tilePicked: Int?,
    val cashOutMultiplier: Double?,
    val result: String,
    val balanceBeforeCents: Long?,
    val balanceAfterCents: Long?,
    val error: String?,
    /**
     * The round's full revealed board encoded as a compact string
     * ([com.pluck.core.model.RevealedBoard.encode], ADR-3), or null if none was
     * read. Added in DB v2.
     */
    val revealedBoard: String? = null,
)
