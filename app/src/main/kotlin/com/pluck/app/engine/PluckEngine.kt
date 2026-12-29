package com.pluck.app.engine

import com.pluck.app.card.CardBinding
import com.pluck.app.eyes.ConfirmGate
import com.pluck.app.eyes.Eyes
import com.pluck.app.hands.Hands
import com.pluck.core.brain.Brain
import com.pluck.core.brain.EnvironmentSignals
import com.pluck.core.brain.SessionTracker
import com.pluck.core.logbook.Logbook
import com.pluck.core.logbook.RoundRecord
import com.pluck.core.logbook.SessionRecord
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.Mode
import com.pluck.core.model.Money
import com.pluck.core.model.RevealedBoard
import com.pluck.core.model.RoundResult
import com.pluck.core.model.ScreenKind
import com.pluck.core.model.StopReason
import com.pluck.vision.RevealedBoardStitcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Runs one Pluck session (spec §7) as a self-correcting loop (ADR-1): read the
 * screen → confirm the read is stable → ask the Brain → act and verify the act
 * → log → repeat, until a stop condition (spec §8). The Brain decides the same
 * way in every [Mode]; only Live actually taps (spec §6).
 *
 * The engine owns the parts the pure Brain cannot: clarifying/confirming a read
 * before acting on it, confirming a tap had an effect, detecting round
 * resolution, and writing the logbook.
 */
class PluckEngine(
    private val mode: Mode,
    private val rules: com.pluck.core.model.Rules,
    private val binding: CardBinding,
    private val eyes: Eyes,
    private val hands: Hands,
    private val logbook: Logbook,
    private val brain: Brain = Brain(),
    private val listener: EngineListener = EngineListener.NONE,
    private val clock: () -> Long = System::currentTimeMillis,
    private val signals: () -> EnvironmentSignals = { EnvironmentSignals() },
    private val pollDelayMillis: Long = 300,
    private val actionTimeoutMillis: Long = 4000,
    private val confirmReads: Int = 2,
    private val minConfidence: Double = 0.6,
    private val clarifyBudget: Int = 8,
) {
    init {
        require(mode != Mode.LIVE || binding.card.status.liveAllowed) {
            "Card '${binding.card.name}' is ${binding.card.status}, not cleared for LIVE play (spec §6, §11)"
        }
    }

    suspend fun run(): EngineOutcome {
        val startedAt = clock()
        val sessionId = logbook.startSession(
            SessionRecord(
                sessionId = "",
                startedAtMillis = startedAt,
                endedAtMillis = null,
                cardName = binding.card.name,
                mode = mode,
                roundsPlayed = 0,
                profit = Money.ZERO,
                stopReason = null,
            ),
        )
        listener.onSessionStarted(sessionId)

        val tracker = SessionTracker(
            rules,
            startingDailyProfit = logbook.dailyProfit(startOfLocalDay(startedAt)),
        )

        val gate = ConfirmGate(
            needed = confirmReads,
            minConfidence = minConfidence,
            clarifyBudget = clarifyBudget,
        )

        var roundInFlight = false
        var balanceAtRoundStart: Money? = null
        var lastPickedColumn: Int? = null

        // Accumulates the end-of-round reveal across the scroll frames into one
        // per-round board (ADR-3, B-2026-12-29-1). Fed from the RAW per-frame read
        // (below), not the gate-confirmed one, because the reveal scrolls fast and
        // a fast-changing frame may never clear the confirm gate — we would then
        // miss exactly the frames we are trying to capture.
        val boardStitcher = RevealedBoardStitcher()

        while (currentCoroutineContext().isActive) {
            val reading = eyes.look()
            if (reading == null) {
                // Replay: no more frames is a clean finish. Live/Watch: nothing
                // to read is an interruption (spec §8).
                return if (mode == Mode.REPLAY) {
                    finish(sessionId, tracker)
                } else {
                    stop(sessionId, tracker, StopReason.INTERRUPTED)
                }
            }

            // Full-board capture (ADR-3): while a round is in flight, fold every
            // frame's revealed rows into the per-round board. The read is gated on
            // vivid reveal cells, so mid-play (wood/sprout) frames contribute
            // nothing and only the end-of-round reveal fills it. Keyed by the row's
            // unique multiplier, so the scroll showing a row twice never
            // double-counts. Done on the raw read so a fast reveal frame that never
            // confirms is still captured.
            if (roundInFlight && reading.revealedRows.isNotEmpty()) {
                boardStitcher.add(reading.revealedRows)
            }

            // Clarify/confirm (ADR-1): only act on a screen confirmed stable and
            // confident. A weak or changing read means re-read; if it never
            // settles, stop rather than act on a screen we could not pin down.
            val confirmed = when (val outcome = gate.offer(reading)) {
                ConfirmGate.Outcome.Clarify -> {
                    delay(pollDelayMillis)
                    continue
                }
                ConfirmGate.Outcome.Unresolved ->
                    return stop(sessionId, tracker, StopReason.UNKNOWN_SCREEN)
                is ConfirmGate.Outcome.Confirmed -> outcome.reading
            }
            val state = confirmed.state
            val geometry = confirmed.geometry

            // Record a resolved round once, on the transition to a result screen.
            if (roundInFlight && state.screen.isResolved()) {
                // Finalize the stitched board for this round, then reset for the
                // next. An empty stitch (no confident reveal read) finalizes to
                // null — record nothing, never a guess (spec §8).
                val board = boardStitcher.finalize(binding.card.cashOuts).takeUnless { it.isEmpty }
                boardStitcher.reset()
                recordResolution(sessionId, tracker, state, balanceAtRoundStart, lastPickedColumn, board)
                roundInFlight = false
            }

            val decision = brain.decide(state, tracker.view(), rules, binding.card, signals())
            listener.onDecision(state, decision)

            when (decision) {
                is Decision.Stop -> return stop(sessionId, tracker, decision.reason)

                Decision.Wait -> delay(pollDelayMillis)

                Decision.StartRound -> {
                    balanceAtRoundStart = state.balance
                    lastPickedColumn = null
                    roundInFlight = true
                    boardStitcher.reset() // a fresh round's reveal starts clean
                    if (!act(decision, state, geometry)) return stop(sessionId, tracker, StopReason.TAP_NO_EFFECT)
                }

                is Decision.PickTile -> {
                    lastPickedColumn = decision.column
                    roundInFlight = true
                    if (!act(decision, state, geometry)) return stop(sessionId, tracker, StopReason.TAP_NO_EFFECT)
                }

                Decision.CashOut ->
                    if (!act(decision, state, geometry)) return stop(sessionId, tracker, StopReason.TAP_NO_EFFECT)
            }
        }

        // The scope was cancelled (e.g. the stop button tore it down).
        return stop(sessionId, tracker, StopReason.STOP_PRESSED)
    }

    /**
     * Dispatch the tap for a decision and confirm it had an effect. In Watch-only
     * and Replay no tap is sent (spec §6); returns true. In Live, a tap that is
     * not dispatched, or has no visible effect in time, returns false so the
     * caller stops with [StopReason.TAP_NO_EFFECT] — never tap twice (spec §8).
     */
    private suspend fun act(
        decision: Decision,
        state: GameState,
        geometry: com.pluck.vision.BoardGeometry?,
    ): Boolean {
        if (!mode.tapsAllowed) return true
        // An actionable decision reaches here (Wait/Stop are handled by the caller).
        // No target located this frame ⇒ do NOT tap a guessed spot; treat as "no
        // effect" so the caller stops rather than acting blind (spec §8).
        val point = binding.tapPlan.tapFor(decision, state, geometry) ?: return false
        if (!hands.tap(point)) return false
        return awaitEffect(state)
    }

    /**
     * Poll the screen until it changes from [before] (a different screen kind or
     * a row climbed) or the timeout elapses. A timeout means the tap had no
     * visible effect, so the caller stops rather than tapping again (spec §8).
     */
    private suspend fun awaitEffect(before: GameState): Boolean {
        val deadline = clock() + actionTimeoutMillis
        while (clock() < deadline && currentCoroutineContext().isActive) {
            delay(pollDelayMillis)
            val after = eyes.look()?.state ?: return false
            if (after.screen != before.screen || after.rowsClimbed != before.rowsClimbed) {
                return true
            }
        }
        return false
    }

    private suspend fun recordResolution(
        sessionId: String,
        tracker: SessionTracker,
        state: GameState,
        balanceBefore: Money?,
        pickedColumn: Int?,
        revealedBoard: RevealedBoard?,
    ) {
        val won = state.screen == ScreenKind.REVEALED_WIN || state.lastResult == RoundResult.WIN
        val multiplier = binding.card.multiplierForRow(rules.cashOutRow)
        if (won) {
            tracker.recordWin(rules.stake.times(multiplier ?: 1.0))
        } else {
            tracker.recordLoss()
        }
        val record = RoundRecord(
            sessionId = sessionId,
            timestampMillis = clock(),
            cardName = binding.card.name,
            mode = mode,
            stake = rules.stake,
            tilePicked = pickedColumn,
            cashOutMultiplier = if (won) multiplier else null,
            result = if (won) RoundResult.WIN else RoundResult.LOSS,
            balanceBefore = balanceBefore,
            balanceAfter = state.balance,
            revealedBoard = revealedBoard,
        )
        logbook.recordRound(record)
        listener.onRoundRecorded(record)
    }

    private suspend fun stop(sessionId: String, tracker: SessionTracker, reason: StopReason): EngineOutcome {
        logbook.endSession(sessionId, clock(), tracker.sessionProfit, reason)
        eyes.close()
        val outcome = EngineOutcome.Stopped(reason)
        listener.onStopped(outcome)
        return outcome
    }

    private suspend fun finish(sessionId: String, tracker: SessionTracker): EngineOutcome {
        logbook.endSession(sessionId, clock(), tracker.sessionProfit, reason = null)
        eyes.close()
        listener.onStopped(EngineOutcome.Finished)
        return EngineOutcome.Finished
    }

    private fun ScreenKind.isResolved(): Boolean =
        this == ScreenKind.REVEALED_WIN || this == ScreenKind.REVEALED_LOSS
}
