# Current Task (overwrite each session)

Holds exactly one task — the one being worked on right now. Set it at
session start (protocol Step 3), clear it at session end (Step 15). If
you find a stale in-progress entry here, a prior session died mid-task —
its roster row (if left behind) says who was here; check the session
entry and backlog before starting.

- **Session:** 2026-12-26 — Baraka (OF01SS02, resumed) / claude-opus-4-8
- **Task:** LIVE screen interaction for Apple of Fortune (the Hands / `TapPlan`) —
  the next feature after the overlay-readout + recognition fixing round wrapped.
- **Status:** LIVE step 2 built & delivered (vc37 — real taps wired e2e, behind safety gates); owner to run the on-device verification, then build+merge
- **Review 2026-12-29 (Imani OF01SS03) — REALIGNED, pattern analysis done:** filed `reviews/2026-12-29-ui-review.md` + `reviews/2026-12-29-pattern-review.md` (now corrected — added "Realigned analysis"). Owner's real goal = **temporal** positional pattern (row-1 stale apple holds a column for a run of rounds, then shifts), not the marginal-uniformity χ² first run. Re-measured row-1 bomb column per round in time order across all 7 zips → **plausible, not confirmed**: within S6 row-1 repeated at col5 (picks avoided col5), but ~1-2 row-1 reveals/session (app scrolls row1 off at round-end) ⇒ too sparse; leans rightmost, not "2nd from right". Real next step = capture full revealed board per round (**backlog B-2026-12-29-1**), not more analysis. UI finding that stands: vc36/37 tap-target preview on-device looks aligned (circles 1–5 on active row, ring on STAKE) → supports vc37 verify/merge (not proof a real tap lands). Protocol gap logged: `flaws/log.md` 2026-12-29.
- **Core integrity RESOLVED (2026-12-29):** vc40-46 records had leaked into the core template; entries rescued into `agents/sessions.md`, core restored via `ledger-sync rollback` (commit 4433de0), `verify` passes. Incident FIXED in `flaws/log.md`. Guard suggestion (block `core/` edits) left OPEN for maintainer.

## Fixing round — DONE this session (vc24–vc35, branch `claude/dreamy-newton-5il5ox`)
Builds + `:vision`/`:app` unit tests + ledger gates pass on every commit; branch-only.
Two owner on-device recordings drove vc30+; owner confirms recorder + eyes work on-device.
- vc24 hold-window + bubble tint · vc25 win/loss recognition · vc26 Settings + record-all ·
  vc27 pause-hold + 1-based row · vc28 bottom-nav shell · vc29 dead-string cleanup ·
  vc30 status colour-by-text + gold pause + "Watch" · vc31 winnings delta · vc32 account
  balance on non-game screens (nested currency gate) · vc33 idle-vs-pause + winnings sanity ·
  vc34 "Waiting…" label · vc35 loss always red-negative (stake remembered).
- ADR-2 written: `docs/adr/0002-ocr-read-reliability.md` (+ ADR index).

## LIVE interaction — STEP 1 DONE (vc36 / 0.5.21, branch-only, delivered)
Automatic geometry + on-device tap-target preview, **no taps dispatched**.
- `:vision` `AppleOfFortuneGeometry.locate(img, screen)` → `BoardGeometry` in ratio coords:
  active-row Y from the highlighted (bright-green) ladder pill, 5 tile column X's from the
  measured grid (fixed `tileColumnCenters` 0.37–0.93 → measured 0.21–0.79 — was a column too
  far right), cash-out/start button constants. Null when the active row can't be found ⇒ caller
  won't tap a guessed row (§8). Pure, unit-tested (`AppleOfFortuneGeometryTest`).
- `Reading` carries `geometry`; recognizer computes it per frame.
- `TapTargetOverlayView`: full-screen click-through layer; marks each active-row tile + the
  button, drawn in ratio × own-size so it matches the live screen. Behind Settings toggle
  "Show tap targets" (off by default); cleared on pause/idle and off a board.

## LIVE interaction — STEP 2 DONE (vc37 / 0.5.22, branch-only, delivered) — real taps wired
Owner said "wire real tap I will test" (preview step 1 accepted; validating taps directly).
- `TapPlan.tapFor(decision, state, geometry)` → `RatioPoint?`; `Hands.tap(RatioPoint)`;
  `PluckAccessibilityService.dispatchTap(RatioPoint)` scales ratio × **real display size**
  (`getRealMetrics`) — the one place that knows it — so taps land despite the half-res capture.
- `AppleOfFortuneTapPlan` resolves StartRound→start, PickTile(col)→activeRowTiles[col],
  CashOut→cashOut; null when not locatable.
- Engine carries the confirmed reading's `geometry` into `act()`. **Safety:** LIVE + no target ⇒
  **stop (TAP_NO_EFFECT), never tap a guess** (§8); each tap still confirmed to have had an effect
  (`awaitEffect`) before the next; a LIVE session never auto-restarts (no re-tap).
- Service now honours the picked mode (was hardcoded WATCH_ONLY) — LIVE → `AccessibilityHands`.
- Setup gates LIVE on the accessibility grant (opens settings if off); card cleared to **LIVE**
  (was DRAFT) so the owner can run it; **Watch stays the default**.
- Tests: `AppleOfFortuneTapPlanTest` (decision→target) + engine LIVE can't-locate stops w/o tapping.

## Next — owner on-device e2e verification, then build + merge
- Owner runs Live on LineBet, confirms taps land (start / each tile / cash-out) and the round
  flow works; if aim is off, adjust geometry constants (RatioPoints in `AppleOfFortuneGeometry`).
- Once e2e confirmed: build + **merge to `main`** (first merge this branch — confirm PR vs direct
  per P-2026-12-23-2 if that's still open).
- Not yet done / watch for: misaligned-ladder CashOut guard (P-2026-12-26-2) is only covered by
  confirm-gate confidence + can't-locate-stop so far; tile-column spacing & capture→display mapping
  are the two things only the on-device run can confirm.

## Still owed / notes
- OCR robustness pass (ADR-2 planned rows: crop+upscale, multi-frame voting, second-look
  re-capture) — see backlog B-2026-12-26-7.
- Owner is testing vc35; fold any readout fixes before/alongside LIVE.
- "fragment" = Android class name (kept); comments may say screen/tab (cosmetic).
