package com.pluck.app.engine

import com.pluck.app.card.CardBinding
import com.pluck.app.eyes.Eyes
import com.pluck.app.eyes.Frame
import com.pluck.app.eyes.Reading
import com.pluck.app.eyes.ScreenRecognizer
import com.pluck.app.hands.Hands
import com.pluck.app.hands.TapPlan
import com.pluck.vision.BoardGeometry
import com.pluck.vision.RatioPoint
import com.pluck.vision.RevealedRow
import com.pluck.cards.appleoffortune.AppleOfFortuneCard
import com.pluck.core.logbook.Logbook
import com.pluck.core.logbook.RoundRecord
import com.pluck.core.logbook.SessionRecord
import com.pluck.core.model.Decision
import com.pluck.core.model.GameState
import com.pluck.core.model.Mode
import com.pluck.core.model.Money
import com.pluck.core.model.RoundResult
import com.pluck.core.model.Rules
import com.pluck.core.model.ScreenKind
import com.pluck.core.model.StopReason
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Exercises the self-correcting loop end-to-end (ADR-1) with canned readings —
 * no device, because the engine reads through [Eyes], not a Bitmap frame.
 */
class PluckEngineTest {

    private fun reading(
        screen: ScreenKind,
        confidence: Double = 0.9,
        revealed: List<RevealedRow> = emptyList(),
    ) = Reading(GameState(screen = screen), confidence, revealedRows = revealed)

    private fun engine(
        eyes: Eyes,
        logbook: Logbook,
        mode: Mode = Mode.REPLAY,
        clarifyBudget: Int = 8,
    ) = PluckEngine(
        mode = mode,
        rules = Rules.APPLE_OF_FORTUNE_DEFAULTS.copy(cashOutRow = 1),
        binding = FakeBinding(),
        eyes = eyes,
        hands = FakeHands(),
        logbook = logbook,
        pollDelayMillis = 0,
        clarifyBudget = clarifyBudget,
    )

    @Test fun confirms_reads_plays_a_round_and_records_the_win() = runTest {
        // Each screen appears twice so the confirm gate (needed=2) accepts it.
        val eyes = QueueEyes(
            listOf(
                reading(ScreenKind.READY), reading(ScreenKind.READY),
                reading(ScreenKind.PICKING), reading(ScreenKind.PICKING),
                reading(ScreenKind.REVEALED_WIN), reading(ScreenKind.REVEALED_WIN),
            ),
        )
        val logbook = FakeLogbook()

        val outcome = engine(eyes, logbook).run()

        assertEquals(EngineOutcome.Finished, outcome)
        assertEquals(1, logbook.rounds.size)
        assertEquals(RoundResult.WIN, logbook.rounds.first().result)
    }

    @Test fun stitches_the_revealed_board_across_frames_onto_the_round_record() = runTest {
        // The reveal rows arrive on frames during the round (while it is in flight)
        // and are stitched, keyed by multiplier, onto the recorded round (ADR-3).
        // Row 1 (x1.23) bomb at col 2 on one frame; row 2 (x1.54) bomb at col 0 on
        // the next — different scroll windows merged into one board.
        val eyes = QueueEyes(
            listOf(
                reading(ScreenKind.READY), reading(ScreenKind.READY),
                reading(ScreenKind.PICKING, revealed = listOf(RevealedRow(1.23, listOf(2), 0.9))),
                reading(ScreenKind.PICKING, revealed = listOf(RevealedRow(1.54, listOf(0), 0.9))),
                reading(ScreenKind.REVEALED_WIN), reading(ScreenKind.REVEALED_WIN),
            ),
        )
        val logbook = FakeLogbook()

        engine(eyes, logbook).run()

        val board = logbook.rounds.single().revealedBoard
        requireNotNull(board) { "the round should carry the stitched board" }
        assertEquals(listOf(1, 2), board.rows.map { it.row })
        assertEquals(listOf(2), board.rows[0].bombColumns)
        assertEquals(listOf(0), board.rows[1].bombColumns)
    }

    @Test fun records_no_board_when_no_reveal_was_read() = runTest {
        val eyes = QueueEyes(
            listOf(
                reading(ScreenKind.READY), reading(ScreenKind.READY),
                reading(ScreenKind.PICKING), reading(ScreenKind.PICKING),
                reading(ScreenKind.REVEALED_WIN), reading(ScreenKind.REVEALED_WIN),
            ),
        )
        val logbook = FakeLogbook()

        engine(eyes, logbook).run()

        assertEquals("no reveal read ⇒ null board, never a guess", null, logbook.rounds.single().revealedBoard)
    }

    @Test fun stops_when_the_screen_never_confirms() = runTest {
        // Low-confidence reads never confirm; past the clarify budget the loop
        // gives up rather than acting on a screen it could not pin down.
        val eyes = QueueEyes(List(6) { reading(ScreenKind.PICKING, confidence = 0.2) })

        val outcome = engine(eyes, FakeLogbook(), clarifyBudget = 3).run()

        assertEquals(EngineOutcome.Stopped(StopReason.UNKNOWN_SCREEN), outcome)
    }

    @Test fun live_stops_rather_than_tapping_when_a_target_cannot_be_located() = runTest {
        // READY confirms and the Brain wants to start, but the tap plan can't locate
        // the button (no geometry). In LIVE that must stop, never tap a guess (§8).
        val eyes = QueueEyes(listOf(reading(ScreenKind.READY), reading(ScreenKind.READY)))
        val hands = FakeHands()

        val outcome = PluckEngine(
            mode = Mode.LIVE,
            rules = Rules.APPLE_OF_FORTUNE_DEFAULTS.copy(cashOutRow = 1),
            binding = LiveNullBinding(),
            eyes = eyes,
            hands = hands,
            logbook = FakeLogbook(),
            pollDelayMillis = 0,
        ).run()

        assertEquals(EngineOutcome.Stopped(StopReason.TAP_NO_EFFECT), outcome)
        assertEquals("no tap should have been dispatched", 0, hands.taps)
    }

    // --- fakes -------------------------------------------------------------

    private class QueueEyes(private val readings: List<Reading>) : Eyes {
        private var i = 0
        override suspend fun look(): Reading? = readings.getOrNull(i++)
    }

    private class FakeHands : Hands {
        var taps = 0
        override suspend fun tap(point: RatioPoint): Boolean {
            taps++
            return true
        }
    }

    private class FakeLogbook : Logbook {
        val rounds = mutableListOf<RoundRecord>()
        override suspend fun startSession(record: SessionRecord): String = "s1"
        override suspend fun recordRound(record: RoundRecord) { rounds += record }
        override suspend fun endSession(
            sessionId: String,
            endedAtMillis: Long,
            profit: Money,
            reason: StopReason?,
        ) = Unit
        override suspend fun dailyProfit(dayStartMillis: Long): Money = Money.ZERO
        override suspend fun recentSessions(limit: Int): List<SessionRecord> = emptyList()
    }

    private class FakeBinding : CardBinding {
        override val card = AppleOfFortuneCard()
        override val recognizer = object : ScreenRecognizer {
            override fun recognize(frame: Frame): Reading =
                error("engine reads through Eyes, not the recognizer directly")
        }
        override val tapPlan = object : TapPlan {
            override fun tapFor(
                decision: Decision,
                state: GameState,
                geometry: BoardGeometry?,
            ): RatioPoint? = null
        }
    }

    /** A LIVE-cleared card whose tap plan never resolves a target. */
    private class LiveNullBinding : CardBinding {
        override val card = AppleOfFortuneCard(status = com.pluck.core.card.CardStatus.LIVE)
        override val recognizer = object : ScreenRecognizer {
            override fun recognize(frame: Frame): Reading = error("unused")
        }
        override val tapPlan = object : TapPlan {
            override fun tapFor(
                decision: Decision,
                state: GameState,
                geometry: BoardGeometry?,
            ): RatioPoint? = null
        }
    }
}
