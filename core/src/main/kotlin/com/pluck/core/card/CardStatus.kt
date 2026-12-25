package com.pluck.core.card

/**
 * How far along a game card is (spec §3). The engine refuses to run a card in
 * a mode its status does not allow.
 */
enum class CardStatus {
    /** Incomplete — not runnable in any mode except as a work in progress. */
    DRAFT,

    /** Reads reliably but not cleared to tap. Replay and Watch-only only. */
    WATCH_ONLY,

    /** Cleared for live play. */
    LIVE;

    /** Whether this card may be used for real taps (spec §6, §11). */
    val liveAllowed: Boolean get() = this == LIVE
}
