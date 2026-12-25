package com.pluck.app.engine

import com.pluck.core.logbook.RoundRecord
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState

/**
 * Observes the engine so the floating control and summary screens can show what
 * is happening (spec §9) — including, in Watch-only mode, the tap the engine
 * *would* make (spec §6).
 */
interface EngineListener {
    fun onSessionStarted(sessionId: String) {}
    fun onDecision(state: GameState, decision: Decision) {}
    fun onRoundRecorded(record: RoundRecord) {}
    fun onStopped(outcome: EngineOutcome) {}

    companion object {
        val NONE: EngineListener = object : EngineListener {}
    }
}
