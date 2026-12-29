# 2026-12-29 — Pattern Review (Imani OF01SS03) / claude-opus-4-8

Review-only. Source: the **7 watch-only recordings** in the owner's
`pluck_sessions_combiled.zip` (all `mode=WATCH_ONLY`, 360×788, ~0.2–0.3 fps;
`session.json` is metadata only — the JPEG frames are the record). Game-state /
recognition read of Apple of Fortune (LineBet). UI read is a separate report:
`reviews/2026-12-29-ui-review.md`.

> **⚠ CORRECTION (2026-12-29, same session):** the "RNG / no positional pattern /
> nothing to mine" Headline + Deep-dive below tested the WRONG question (marginal
> uniformity via a pooled χ², which erases time order) — not the owner's actual
> hypothesis (a row's stale apple holds one spot for a *run of rounds*, then shifts).
> The odds model stands; the "pattern is settled" dismissal does **not**. See
> **"Realigned analysis"** at the bottom — the pattern question is NOT settled, it is
> **under-sampled**.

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

---

## Deep dive — can the outcome be predicted? (appended same session)
**Question (owner):** do the recordings reveal a predictable pattern?
**Answer: No. Apple of Fortune is RNG; the outcome is not predictable from any
screen-observable state.** Evidence:

**1. Structure, from the multiplier ladder (10 rows)**
`1.23, 1.54, 1.93, 2.41, 4.02, 6.71, 11.18, 27.97, 69.93, 349.68`. Per-row step ratios =
**1.25** (r1-4), **1.667** (r5-7), **2.5** (r8-9), **5.0** (r10) ⇒ survival P =
**0.8 / 0.6 / 0.4 / 0.2** ⇒ **bombs per row = 1 / 2 / 3 / 4** (of 5 tiles).

**2. Confirmed empirically** on 3 independent reveal frames (`258 f10`, `557 f16`,
`273 f30`): per-row bomb COUNT = **1,1,1,1,2,2,2** in all three (rows 1-7 clean; row 8 = 3).
Exactly matches the ladder.

**3. No positional bias.** Bomb column over 30 bombs (rows 1-7 × 3 reveals):
C1=5 C2=9 C3=4 C4=4 C5=8; uniform-expected 6 each; **χ²=3.67 (df=4, crit 9.49) ⇒ uniform**.
The bomb column within a row is random.

**4. House edge ~1% (RTP ≈ 98.4–99.0%), near-flat across cash-out rows.** Reach% / EV:
r1 80.0%/0.984 · r2 64.0%/0.986 · r3 51.2%/0.988 · r4 41.0%/0.987 · r5 24.6%/0.988 ·
r6 14.7%/0.989 · r7 8.9%/0.989 · r8 3.5%/0.990 · r9 1.4%/0.990 · r10 0.28%/0.990. **Every
cash-out is −EV;** higher rows = marginally better RTP but collapsing reach (variance, not edge).

**5. Decisive point (structural, not statistical):** the bomb layout is dealt server-side
per round and revealed only AFTER the pick. The screen shows nothing before the pick that
correlates with the outcome — the recordings contain the *result*, never a pre-tell. No
amount of frame analysis yields a predictor; the predictive information isn't in the
observable state. Rounds are independent (no streaks; "due for a win" is the gambler's fallacy).

**What the recordings ARE good for:** (a) the exact odds model → lets Pluck compute EV/variance
and enforce sane cash-out + stop-loss; (b) recognition ground-truth (tile/row/bomb visuals,
reveal layout). **Recommendation:** do not build or market a predictor (reaffirms vc39).
Pluck's leverage is **disciplined execution** — fixed stake, pre-set cash-out, strict
stop-loss / daily-loss (already in `Rules`) — and **reliable recognition**, not forecasting.

---

## ⚠ Realigned analysis — the pattern question is NOT settled (2026-12-29, Imani, same session)

Correction to the Headline + Deep-dive above. Their χ² **pooled** bomb columns across rounds
and rows → only *marginal* uniformity. The owner's hypothesis is **temporal**: on a row the
stale apple holds one spot for a RUN of rounds, then shifts (restart resets it). Pooling can't
see that. Odds model (bombs/row, ~1% edge) stands; the **"pattern settled / nothing to mine"
dismissal was premature.**

**Measurement:** stale-apple column per round, TIME ORDER, row 1 first (bomb = apple core;
col 1-5 L→R; row 1 = x1.23 bottom).

**Row 1 bomb, every readable reveal (time order):**
- S1 1798242618239 (bust→112): col 3 (center)
- S3 1798258654949 (bust→99.8): col 5 (rightmost)
- S6 1798273423233 f17: col 5 · f31/32 (same round): col 5
- S7 1798557799180 (bust→0.7, latest): col 4 (2nd-from-right)
- Player row-1 picks (S6 play frames): col 3, col 1 — both avoid col 5.

**Findings (honest):**
- Reveals are REAL per-round boards (differ each round) — position tracking is valid.
- Within S6 both readable row-1 bombs = col 5 + picks avoided col 5 → *consistent* with "it
  holds for a run", but n=2 reveals = suggestive, NOT proof.
- Across sessions row 1 varied (3/5 col 5) → fits "new pattern each visit"; leans RIGHTMOST,
  not the owner's "2nd from right" (col 4 seen once).
- Rows 2-4 (more sampled) varied/unpatterned round-to-round. No clean "trap" frame caught.

**Verdict:** owner's observation PLAUSIBLE, NOT contradicted — but recordings **too sparse to
confirm**: the app auto-scrolls row 1 off-screen at round-end ⇒ ~1-2 row-1 reveals/session.
Do NOT mark "confirmed", nor revert to "settled RNG", on this data.

**Blocker → backlog B-2026-12-29-1:** log the FULL revealed board (row-by-row bomb columns) at
every round-end, not just the scrolled screenshot. Then the time-ordered table fills densely and
the persistence claim proves out or dies. Working extraction (contact sheets + brightened
reveals from the 7 zips) is in scratchpad, not committed.
