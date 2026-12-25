package com.pluck.app.hands

/**
 * The Hands (spec §2): perform a tap and report whether it was dispatched. The
 * engine is responsible for *confirming* the tap had a visible effect before
 * the next one — never tap twice blindly (spec §8).
 */
interface Hands {

    /** Dispatch a tap. Returns true if it was sent to the system. */
    suspend fun tap(tap: Tap): Boolean
}
