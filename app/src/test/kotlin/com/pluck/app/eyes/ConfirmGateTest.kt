package com.pluck.app.eyes

import com.pluck.core.model.GameState
import com.pluck.core.model.ScreenKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfirmGateTest {

    private fun reading(screen: ScreenKind, confidence: Double = 0.9) =
        Reading(GameState(screen = screen), confidence)

    @Test fun confirms_after_two_agreeing_confident_reads() {
        val gate = ConfirmGate(needed = 2)
        assertEquals(ConfirmGate.Outcome.Clarify, gate.offer(reading(ScreenKind.READY)))
        val out = gate.offer(reading(ScreenKind.READY))
        assertTrue(out is ConfirmGate.Outcome.Confirmed)
        assertEquals(ScreenKind.READY, (out as ConfirmGate.Outcome.Confirmed).reading.state.screen)
    }

    @Test fun weak_reads_clarify_then_give_up_unresolved() {
        val gate = ConfirmGate(needed = 2, minConfidence = 0.6, clarifyBudget = 3)
        assertEquals(ConfirmGate.Outcome.Clarify, gate.offer(reading(ScreenKind.READY, 0.3)))
        assertEquals(ConfirmGate.Outcome.Clarify, gate.offer(reading(ScreenKind.READY, 0.3)))
        assertEquals(ConfirmGate.Outcome.Unresolved, gate.offer(reading(ScreenKind.READY, 0.3)))
    }

    @Test fun flapping_screens_never_confirm_and_eventually_unresolved() {
        val gate = ConfirmGate(needed = 2, clarifyBudget = 4)
        assertEquals(ConfirmGate.Outcome.Clarify, gate.offer(reading(ScreenKind.READY)))
        assertEquals(ConfirmGate.Outcome.Clarify, gate.offer(reading(ScreenKind.PICKING)))
        assertEquals(ConfirmGate.Outcome.Clarify, gate.offer(reading(ScreenKind.READY)))
        assertEquals(ConfirmGate.Outcome.Unresolved, gate.offer(reading(ScreenKind.PICKING)))
    }

    @Test fun a_new_confident_screen_reconfirms_after_the_needed_reads() {
        val gate = ConfirmGate(needed = 2)
        gate.offer(reading(ScreenKind.READY))
        assertTrue(gate.offer(reading(ScreenKind.READY)) is ConfirmGate.Outcome.Confirmed)
        // Screen changes: one read of the new screen is not enough yet.
        assertEquals(ConfirmGate.Outcome.Clarify, gate.offer(reading(ScreenKind.PICKING)))
        assertTrue(gate.offer(reading(ScreenKind.PICKING)) is ConfirmGate.Outcome.Confirmed)
    }
}
