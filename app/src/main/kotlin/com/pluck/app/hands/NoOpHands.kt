package com.pluck.app.hands

/**
 * Hands that never tap — used in Replay and Watch-only modes (spec §6), where
 * the UI shows what *would* be tapped but nothing touches the live app.
 */
object NoOpHands : Hands {
    override suspend fun tap(tap: Tap): Boolean = false
}
