# Current Task (overwrite each session)

Holds exactly one task — the one being worked on right now. Set it at
session start (protocol Step 3), clear it at session end (Step 15). If
you find a stale in-progress entry here, a prior session died mid-task —
its roster row (if left behind) says who was here; check the session
entry and backlog before starting.

- **Session:** 2026-12-29 — Jabari (OF01SS04) / claude-opus-4-8 (Claude Code cloud sandbox)
- **Task:** Implement backlog **B-2026-12-29-1** — FULL-BOARD CAPTURE. At each round-end
  reveal, record the FULL revealed board (per ladder row, which column(s) held the
  stale-apple bomb), stitched across the reveal/scroll frames and keyed by the row's
  unique multiplier, persisted per-round + time-ordered in the session record and
  surfaced in logbook/export — so the pattern track (B-2026-12-26-1) gets dense
  time-ordered position data, not the ~1-2 row-1 reveals we get today.
- **Status:** oriented; design note (ADR) first, then :vision pure reader+stitch (+ JVM
  tests) then :app wiring (engine/recorder/logbook/export). PR to `main`, do NOT merge.
- **Interface:** pure per-frame revealed-board read + stitch primitives in `:vision`
  (no Android; extend `LadderReader`/`AppleOfFortuneReader`/geometry), lifecycle wiring +
  persistence in `:app` (engine/recorder/logbook/export).
- **Quality bar:** builds + `:vision`/`:app` unit tests pass every commit; new pure logic
  gets JVM tests; don't regress recognition tests. HONEST LIMIT: rich reveal frames live
  only in the owner's uploaded recordings (NOT in repo — ~8 masked fixtures here), so true
  multi-frame-stitch verification is **owner-on-device** (like the LIVE tap work); build +
  unit-test here, don't claim real-reveal verification.
