# Current Task (overwrite each session)

Holds exactly one task — the one being worked on right now. Set it at
session start (protocol Step 3), clear it at session end (Step 15). If
you find a stale in-progress entry here, a prior session died mid-task —
its roster row (if left behind) says who was here; check the session
entry and backlog before starting.

- **Session:** 2026-12-26 — Baraka (OF01SS02, resumed) / claude-opus-4-8
- **Task:** Overlay readout + recognition correctness, and app navigation, on branch `claude/dreamy-newton-5il5ox`. SLOW DOWN: verify against evidence + follow protocol before building more (owner flagged repeated "build-before-verify").
- **Status:** in-progress

## Owner's open points (enumerated — Rule #13)
Shipped this session (vc24–vc27, pushed to branch; builds + `:vision`/`:app` unit
tests pass; ledger gates passed). NONE on-device-verified — no device in this cloud
session, so these await the owner's test:
1. [shipped vc24] Readout holds last-good state via time window (HOLD_MS), not tick count.
2. [shipped vc24] Collapsed bubble tinted by state (emerald/gold/red/grey).
3. [shipped vc25] Win/loss recognition reworked to board-dim + action-button (wide
   margins) instead of the razor-thin jungle fraction. Verified only vs the 8 fixtures.
4. [shipped vc26] Settings screen + "Record entire session" diagnostic opt-in.
5. [shipped vc27] Pause/out-of-game holds last balance+row (no dashes); row is 1-based.

Still open / owed:
- A. **Verify, don't build.** Get real on-device recordings (owner: LIGHT + DARK mode,
  Settings → "Record entire session" → play → Stop → Export) — the 8 committed fixtures
  are the ONLY evidence here. Theme mismatch (device dark vs fixtures) is a live risk.
- B. **Nav bar** (Games / History / Settings / About) — PAUSED mid-build (reverted, nothing
  committed). Games = list of game cards (Apple of Fortune enabled; future ladder games
  shown but disabled); Settings is app-level, not per-game. Mirrors LineBet's own nav
  (top: Top/Sports/Casino/Esports/Games; bottom: Popular/Favorites/Bet slip/History/Menu).
- C. Account-balance OCR on the lobby (outside the board) — separate target; optional.
- D. LIVE autonomous tapping (deferred) — dynamic tap targeting + result detection.
- E. Backlog: B-2026-12-26-4 (UI copy review), B-2026-12-26-5 (Robolectric gating test),
  B-2026-12-26-6 (classifier gap — needs the real frames from point A).

## Evidence examined (this session)
All 8 reference frames in `vision/src/test/resources/appleoffortune/` now viewed:
01_lobby (Games tab — Apple Of Fortune among Thimbles/Crash/Crystal/…), 02_board_fresh
(READY), 03_board_midround (PICKING), 04_result_win, 05_result_loss, 06_loading_blank,
07_splash_logo, 08_lobby_sports (Top/sports — outside the games list). No NEW screenshots
were attached to the conversation or added to the repo; these fixtures are all I have.
