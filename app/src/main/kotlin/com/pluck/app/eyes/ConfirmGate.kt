package com.pluck.app.eyes

import com.pluck.core.model.ScreenKind

/**
 * The clarify/confirm gate of the self-correcting loop (ADR-1): the engine acts
 * only on a reading confirmed across [needed] consecutive confident reads of the
 * same screen. A weak read (confidence below [minConfidence]) or a disagreeing
 * one means "keep reading" ([Outcome.Clarify]); if that persists past
 * [clarifyBudget] reads the gate gives up with [Outcome.Unresolved], so the
 * caller stops rather than acting on something it never pinned down — clarify
 * first, stop last, never guess.
 */
class ConfirmGate(
    private val needed: Int = 2,
    private val minConfidence: Double = 0.6,
    private val clarifyBudget: Int = 6,
) {
    sealed interface Outcome {
        /** A screen confirmed stable and confident; safe to act on. */
        data class Confirmed(val reading: Reading) : Outcome

        /** Not yet sure — capture and offer another reading. */
        data object Clarify : Outcome

        /** Could not pin a screen within the budget — the caller should stop. */
        data object Unresolved : Outcome
    }

    private var lastKind: ScreenKind? = null
    private var agree = 0
    private var attempts = 0

    fun offer(reading: Reading): Outcome {
        attempts++
        if (reading.confidence < minConfidence) {
            return if (attempts >= clarifyBudget) resetTo(Outcome.Unresolved) else Outcome.Clarify
        }
        val kind = reading.state.screen
        if (kind == lastKind) {
            agree++
        } else {
            lastKind = kind
            agree = 1
        }
        if (agree >= needed) {
            attempts = 0 // fresh budget for the next decision
            return Outcome.Confirmed(reading)
        }
        return if (attempts >= clarifyBudget) resetTo(Outcome.Unresolved) else Outcome.Clarify
    }

    /** Clear all state (e.g. between rounds or after a stop). */
    fun reset() {
        lastKind = null
        agree = 0
        attempts = 0
    }

    private fun resetTo(outcome: Outcome): Outcome {
        reset()
        return outcome
    }
}
