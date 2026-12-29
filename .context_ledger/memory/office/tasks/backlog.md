# Backlog (work queue — actionable items only)

The queue of work a session can pick up and **do**. One row per item, in
its priority table. It is a queue, not a knowledge base: the test for a
row is "can an agent start on this and finish it?" If the answer is no —
it's a finding, an open question, an advisory "should we…?", a deferred
"someday" idea — it belongs in [`parking-lot.md`](parking-lot.md), not
here. Writing discoveries into the backlog is how a queue turns into a
57-row document nobody can work from.

**Done = delete the row. Stale = delete the row.** The backlog holds
open, actionable work only. When an item is finished, delete its row —
the completion record is the finishing session's `agents/sessions.md`
entry and the commit, never a tombstone here. When an item stops
mattering, delete it too; if it still carries information worth keeping,
move it to the parking lot first. Git history keeps every removed row,
so deleting loses nothing. (The one thing you must not do is delete a row
whose work is genuinely still open and recorded nowhere else — a row
vanishing from the diff with no session entry or promotion behind it is a
dropped handoff, not cleanup. Legacy checkbox-format backlogs:
`ledger-mem closeout` sweeps checked-off `- [x]` tombstones a session
left behind — dry run by default; `--confirm` deletes.)

**The queue is capped at ~20 rows** (`backlog_cap` in
`workflows/history.conf`; `ledger-mem check` warns past it). Twenty is a
working set, not a limit to fill. When you'd add a 21st actionable item,
prune one first: the lowest-value open row goes to the parking lot
(deferred, still valuable) or is deleted (no longer relevant) — never a
row you can't justify dropping. A queue you can hold in your head beats
a comprehensive one you can't.

**Only actionable work, and context lives where the work is.** Every row
gets a stable **ID** — `B-<added YYYY-MM-DD>-<n>`, n = that date's next
sequence in the file — and a **Summary** cell that says what to *do*, not
everything known about it. A fresh agent should be able to start from the
one line; the deep context belongs in the linked issue, PR, ADR, or
parking-lot finding the row points at, not packed into the cell. Keep
status qualifiers short ("partial", "blocked on X"). Don't append
research narrative to a row to "preserve" it — that's the parking lot's
job.

**Priority is the table an item sits in (High / Medium / Low), and it is
dynamic.** Only the top of the queue really matters — when you start a
session, the handful of High rows (roughly the top 3–5) are the work; the
rest is context, and a row that has sat in Low for many sessions is a
candidate for the parking lot, not a permanent resident. When unsure
between two tables, pick the lower one; promoting a row later is cheap,
and a backlog where everything is High says nothing.

This backlog belongs to the **current office**. When the office closes,
open items do not carry over implicitly — the closing session re-seeds
into the new office's backlog **only items with an active owner or a
clear next step**; everything else is recorded in the permanent record
(`history/office-<NNN>.md`, "Open threads") or parked. A re-seeded row
describes the work in plain words and never cites the old office's
session numbers or codenames.

Full spec: `.context_ledger/core/schemas/ledger-schema.md` →
"The backlog: a capped work queue" and "The parking lot".

## Open Items

### High Priority

| ID | Summary |
|----|---------|
| B-2026-12-26-8 | LIVE screen interaction for Apple of Fortune (owner's next feature). `AppleOfFortuneTapPlan.tapFor` is a stub and the card is DRAFT. Needs: (1) expose recognizer geometry to the tap plan — `TapPlan.tapFor(decision, state)` currently gets no pixels, so the tile/start/cash-out coordinates can't be located dynamically; (2) `AccessibilityHands` gesture dispatch via `PluckAccessibilityService`; (3) the §11 safety gates — confirm-each-tap-had-effect, the misaligned-ladder guard (P-2026-12-26-2), couldn't-read⇒don't-tap (§8), limit guards. Money-affecting and NOT on-device-verifiable in this cloud session — plan + build behind WATCH-equivalent dry-run, keep card DRAFT until the owner verifies real taps. Design/approach doc first. |
| B-2026-12-26-7 | OCR robustness pass per ADR-2 (`docs/adr/0002-ocr-read-reliability.md`): crop+upscale+contrast per money region (extend the vc32 balance crop to stake/winnings), multi-frame confirmation (temporal voting), a never-stored second-look re-capture (verification duplicate frame to beat blur/animation), and a confidence threshold. Make misses rare; the harmless-miss layer (hold, per-field memory, sanity bounds) is already in place. Keep pure parsing/validation in `:vision`. |
| B-2026-12-29-1 | Capture the FULL revealed board (row-by-row stale-apple columns) at every round-end in Watch recordings/logging — today the app scrolls row 1 off-screen at round-end, so the owner's "row-1 bomb holds a spot for a run of rounds, then shifts" hypothesis is untestable (~1-2 row-1 reveals/session in the 7 zips). With per-round full-board logging, the time-ordered position table fills densely and the pattern proves out or dies. See `reviews/2026-12-29-pattern-review.md` "Realigned analysis"; enables B-2026-12-26-1 (pattern track). (raised by owner, 2026-12-29) — **BUILT, PR #1 open (do NOT merge): ADR-3; per-frame reveal read + stitch in :vision, persist in logbook + time-ordered `boards.jsonl` in the recording zip. Blocked on owner on-device Watch run to tune colour thresholds/reveal-gate + confirm multi-frame stitch (vivid reveal frames aren't in-repo). Delete row on verify+merge.** |

### Medium Priority

| ID | Summary |
|----|---------|
| B-2026-12-25-2 | Add a copy-to-clipboard icon and/or export to the cash/logbook view (History/Summary) so session results can be copied or exported off the phone. (Export/share + save-to-device done; copy-to-clipboard on a cash log still open once a logbook exists.) |
| B-2026-12-26-2 | Replay harness for feature verification: a `ScreenReader` that feeds a recorded session's saved frames so `PluckEngine` (REPLAY mode) can be driven over real screens and the classified sequence/outcomes asserted. Lets every recognition change be re-verified against real data. Repo fixtures are only 8 masked frames; full-session replay runs from the raw uploaded zips locally, not CI. |
| B-2026-12-26-3 | UI polish: development has been engine/recognition-heavy; the overlay is still one plain text panel. Give the Watch-only readout a proper layout (labelled rows, a ladder/row indicator, the would-be move styled distinctly, colour/typography), and review the overlay/setup/summary/history screens as a set. Treat UI as its own track, not a byproduct of engine work. Owner ask: when the floating control is collapsed to the bubble, the eye icon should blink, with a random pause of ~1–10s between blinks. (raised by owner, 2026-12-26) |
| B-2026-12-26-4 | UI copy & content review as its own pass: go over every user-facing string across the overlay readout, Setup, Summary and History and decide, per screen, what is worth surfacing vs. noise to drop — consistent wording, tone and terminology (e.g. "Recording…"/"Paused", stat labels, stop-reason phrasing). Separate from layout work. (raised by owner, 2026-12-26) |
| B-2026-12-26-5 | Add an Android-runtime (Robolectric) test for `RecognizingEyes` recording-gating: assert `SessionRecorder.maybeSave` is NOT called when the reading's screen is UNKNOWN (e.g. the user switched to another app) and IS called for a gameplay screen. Needs Robolectric/Mockito because `Frame` wraps an Android `Bitmap` that `look()` recycles — this is the app module's first Android-runtime test. The gating itself shipped in 0.5.5 (vc20) compile-verified only. (2026-12-26) |

### Low Priority

| ID | Summary |
|----|---------|
| B-2026-12-26-1 | Learning / pattern-recognition track (future): build a trend analyzer over recorded sessions from the OCR fields (per-round win/loss, streaks, per-row cash-out behaviour, stake and profit curves). Groundwork exists — `:vision` `Invariants.rowFromWinnings` already recovers the row from winnings/stake (validated on a real session: 4.92/4=row1, 9.64/4=row4). Depends on the per-round OCR pass running on recordings. |

<!-- TEMPLATE — add one ACTIONABLE row to the matching priority table
     (a finding, question, or someday idea goes in parking-lot.md instead):
| B-<YYYY-MM-DD>-<n> | <what to DO, one line, pointing at the issue/PR/
      parking-lot finding for detail — not the full context> |
-->
