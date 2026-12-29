# 2026-12-29 — Pattern Review (Imani OF01SS03) / claude-opus-4-8

Review-only. Source: the **7 watch-only recordings** in the owner's
`pluck_sessions_combiled.zip` (all `mode=WATCH_ONLY`, 360×788, ~0.2–0.3 fps;
`session.json` is metadata only — the JPEG frames are the record). Game-state /
recognition read of Apple of Fortune (LineBet). UI read is a separate report:
`reviews/2026-12-29-ui-review.md`.

## Which recordings
- **Already analysed in vc39:** `1798242618239`, `1798245273209`, `1798258654949`,
  `1798262597823`.
- **New this pack:** `1798271333541` (20f), `1798273423233` (49f — multi-round, climbs
  x1.23→x349 ladder window), `1798557799180` (16f, 2026-12-29).

## Headline — consistent with the known model; nothing new to mine
The game is **RNG, no positional pattern** (established in vc39: per-row survival
≈0.8 r1-4 / 0.6 r5-7 / 0.4 r8-9 / 0.2 r10; ~1–2% house edge at every cash-out). The 3 new
recordings add rounds but **do not contradict** that — no exploitable structure. Did not
build a predictor.

## Visual state model (holds across all 7 sessions) — for the screen reader
- **S0 Blank** — solid green/black first frame (capture warm-up). Discard.
- **S1 Splash** — LineBet logo + loader.
- **S2 Lobby/Games** — skeletons or **"GAMES" placeholder tiles** while thumbnails
  lazy-load; balance chip top-left; Apple Of Fortune under "For you".
- **S3 Board idle (pre-stake)** — 5-wide grid; bottom row = apple-**sprout** tiles; left
  ladder pills **EMPTY**; stake row (MIN / X2 / X/2 / MAX + input + STAKE). Keypad may
  cover the lower half.
- **S4 Stake entry** — keypad up; invalid → **red underline + red "min 2 – max … KSh"**.
- **S5 Round active / climbing** — ladder labels populated (x1.23 … x349+); **current
  step = the single green-highlighted multiplier label**; rows above = closed wooden; the
  just-picked tile one row below = **red apple + green ring**; selected pending tile =
  **gold/yellow ring**. Bottom bar: **"CURRENT WINNINGS: X KSH" + green TAKE WINNINGS**.
- **S6 Round end / full reveal** — every cell flips: **green-bg red apple = safe**,
  **red-bg apple-core = bomb**. TAKE WINNINGS dims.

## Recognition keys
- **Balance** → top "N KSh" chip.
- **Current ladder step** → the one green-highlighted multiplier label. **NOT a fixed Y** —
  the board scrolls as you climb; locate by the highlight (confirms the vc36 activeRowY
  approach).
- **In-round vs idle** → presence of the CURRENT WINNINGS / TAKE WINNINGS bar + non-empty
  ladder labels.
- **Tile semantics** → sprout = active/unopened · closed wood = future · red apple = safe ·
  apple-core = bomb · gold ring = selected · green ring = last safe pick.
- **Outcome** → balance delta across the round + the reveal grid.

## Gotchas (reliability)
- Ladder **scrolls**; the visible multiplier window varies per frame — don't assume fixed rows.
- Lobby lazy-load → "GAMES" text tiles; don't classify as a board.
- Max-stake value jitters frame-to-frame (158498 vs 158620) — OCR noise, ignore.
- **Low capture fps (~0.2–0.3)** in the recordings → a pick+reveal can fall between frames.
  (Recordings are throttled by design; the live recognizer runs faster on-device — this is a
  caveat for *offline frame analysis*, not the live reader.)

## Open / next
Pattern side is settled (RNG, model stable). Product gate unchanged: owner on-device e2e of
real LIVE taps before merging vc37. For richer offline analysis, a per-frame log (detected
row / balance / winnings / decision) would help — today's `session.json` holds counts only.
