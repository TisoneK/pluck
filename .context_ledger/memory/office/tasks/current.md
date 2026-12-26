# Current Task (overwrite each session)

Holds exactly one task — the one being worked on right now. Set it at
session start (protocol Step 3), clear it at session end (Step 15). If
you find a stale in-progress entry here, a prior session died mid-task —
its roster row (if left behind) says who was here; check the session
entry and backlog before starting.

- **Session:** 2026-12-26 — Baraka (OF01SS02, resumed) / claude-opus-4-8
- **Task:** LIVE screen interaction for Apple of Fortune (the Hands / `TapPlan`) —
  the next feature after the overlay-readout + recognition fixing round wrapped.
- **Status:** LIVE step 1 built & delivered (preview, no taps); gated on owner on-device aim validation before step 2 (real dispatch)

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

## Next — STEP 2 (real dispatch), GATED on owner validating the preview aim
Only after the owner confirms the markers land on the tiles / button on-device:
- Change `TapPlan.tapFor` to take geometry; implement `AppleOfFortuneTapPlan` to resolve
  StartRound / PickTile(col) / CashOut → a `Tap` (ratio × real display size).
- Wire `AccessibilityHands` dispatch behind §11 gates: card stays DRAFT until owner verifies real
  taps; refuse CashOut on misaligned ladder (P-2026-12-26-2); couldn't-read ⇒ don't tap (§8);
  confirm-each-tap-had-effect before the next. Money-affecting; cannot be verified here.
- If the aim is off, adjust the measured geometry constants first (that's what the preview is for).
- Build + merge to `main` only once the feature works e2e (owner-confirmed).

## Still owed / notes
- OCR robustness pass (ADR-2 planned rows: crop+upscale, multi-frame voting, second-look
  re-capture) — see backlog B-2026-12-26-7.
- Owner is testing vc35; fold any readout fixes before/alongside LIVE.
- "fragment" = Android class name (kept); comments may say screen/tab (cosmetic).
