package com.pluck.app.engine

import com.pluck.core.model.StopReason

/** How an engine run ended. */
sealed interface EngineOutcome {
    /** Stopped on a rule or a stop condition (spec §8). */
    data class Stopped(val reason: StopReason) : EngineOutcome

    /** Ran out of input cleanly — only reachable in Replay when frames end. */
    data object Finished : EngineOutcome
}
