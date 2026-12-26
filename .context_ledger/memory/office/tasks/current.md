# Current Task (overwrite each session)

Holds exactly one task — the one being worked on right now. Set it at
session start (protocol Step 3), clear it at session end (Step 15). If
you find a stale in-progress entry here, a prior session died mid-task —
its roster row (if left behind) says who was here; check the session
entry and backlog before starting.

- **Session:** 2026-12-26 — Baraka (OF01SS02, resumed) / claude-opus-4-8
- **Task:** LIVE screen interaction for Apple of Fortune (the Hands / `TapPlan`) —
  the next feature after the overlay-readout + recognition fixing round wrapped.
- **Status:** planning (fixing round done & delivered; LIVE not started)

## Fixing round — DONE this session (vc24–vc35, branch `claude/dreamy-newton-5il5ox`)
Builds + `:vision`/`:app` unit tests + ledger gates pass on every commit; branch-only.
Two owner on-device recordings drove vc30+; owner confirms recorder + eyes work on-device.
- vc24 hold-window + bubble tint · vc25 win/loss recognition · vc26 Settings + record-all ·
  vc27 pause-hold + 1-based row · vc28 bottom-nav shell · vc29 dead-string cleanup ·
  vc30 status colour-by-text + gold pause + "Watch" · vc31 winnings delta · vc32 account
  balance on non-game screens (nested currency gate) · vc33 idle-vs-pause + winnings sanity ·
  vc34 "Waiting…" label · vc35 loss always red-negative (stake remembered).
- ADR-2 written: `docs/adr/0002-ocr-read-reliability.md` (+ ADR index).

## Next — LIVE interaction (the feature to build)
The owner asked to move to "interacting with the screen". Core gap: `AppleOfFortuneTapPlan.tapFor`
is a STUB (returns null), the card is DRAFT, and `TapPlan.tapFor(decision, state)` gets no pixel
geometry, so taps can't be targeted dynamically. Plan the architecture change (expose recognizer
geometry to the tap plan) and the §11 safety gates BEFORE building — this is money-affecting and
cannot be on-device-verified here. Safety anchors: P-2026-12-26-2 (misaligned-ladder guard at the
act layer), spec §8 (couldn't-read ⇒ don't tap), confirm-each-tap-had-effect.

## Still owed / notes
- OCR robustness pass (ADR-2 planned rows: crop+upscale, multi-frame voting, second-look
  re-capture) — see backlog B-2026-12-26-7.
- Owner is testing vc35; fold any readout fixes before/alongside LIVE.
- "fragment" = Android class name (kept); comments may say screen/tab (cosmetic).
