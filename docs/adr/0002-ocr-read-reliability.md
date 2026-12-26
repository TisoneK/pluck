# ADR-2: OCR read reliability

**Status:** Proposed (partially implemented)
**Date:** 2026-12-26
**Relates to:** ADR-1 (recognition architecture & confidence), spec §6, §8

## Context

The Eyes read money and state off the screen in two ways (ADR-1): colour-based
**screen classification** (`AppleOfFortuneVision`, pure, JVM-tested) and **OCR**
of text regions (balance, stake, winnings, the ladder) via on-device ML Kit in
`:app`. OCR is probabilistic: a given frame can be blurry, caught mid-animation,
dimmed by a result overlay, or low-resolution (we capture at half-res, 360×788),
and ML Kit will occasionally miss or garble a value.

"Never miss" is not achievable from a single frame of a probabilistic model.
Observed misses so far:

- The **stake** not read on a loss screen, so the readout mislabelled the loss
  (fixed defensively in vc35 by remembering the stake from the picking phase).
- A **run-together winnings** value (`+2158498.20`) from a garbled read (bounded
  out in vc33).
- The **account balance** read only on the board, not the lobby (addressed in
  vc32 with a cropped top-left read).

So the goal is two-fold, in priority order:

1. **Make a miss harmless** — the system must never act on, or display, a wrong
   value; a miss means "wait / hold", never "guess". This is the spec §8 rule and
   it is what keeps LIVE safe.
2. **Make misses rare** — raise the raw per-read hit rate so the readout and
   (later) LIVE have fresh values most ticks.

## Decision

Treat reliable reading as a *pipeline with layered fallbacks*, not a single OCR
call. A value is trusted only after it survives the layers below; otherwise the
last good value is held (watch mode) or the action is withheld (LIVE).

### Make a miss harmless (highest priority)

- **"Couldn't read" ⇒ wait, never guess.** A missing field makes the Brain stop /
  the readout hold. For LIVE this is a safety feature: a missed read must never
  become a tap on a guess (spec §8). *(in place)*
- **Per-field memory with staleness.** Carry the last good value of a slow-moving
  field (stake, account balance) forward so a one-frame drop is invisible. The
  stake is remembered from the picking phase to label a loss. *(balance + stake
  in place; generalise + add staleness TTL)*
- **Sanity bounds.** Reject implausible values so a garble never replaces a good
  read — e.g. winnings ≤ stake × top-multiplier (or ≤ balance), currency-gated
  balance. *(in place: vc33 winnings cap, vc32 balance gate)*

### Make reads rare to miss

- **Crop + upscale + contrast per region.** OCR a small crop of each field
  (balance pill, stake, winnings bar) scaled 2–3× with a contrast/greyscale
  boost, instead of the whole half-res frame. Small, low-contrast text is where
  ML Kit fails most. *(balance crop in place (vc32); extend to stake/winnings)*
- **Read each value where it is biggest and most stable** — the stake on the
  stake-set screen and the STAKE button; the balance in the steady top-bar pill.
- **Multi-frame confirmation (temporal voting).** Require the same value on N
  consecutive reads before updating; hold otherwise. Kills both misses and
  one-frame wrong reads.
- **Second-look re-capture (verification duplicate).** When a read from the
  current frame is uncertain or missing, capture a *fresh* frame a short moment
  later (a few hundred ms) and read from it too. The current frame may be blurry
  or caught mid-animation at that instant; a duplicate taken slightly later often
  lands on a clean frame and resolves the read.
  - This verification frame is **held in memory only, for the duration of the
    check, and discarded immediately** — it is **never written to disk**, not even
    when "Record entire session" is on. It is purely a transient second look, not
    part of the recording, so it adds no storage and no privacy surface.
  - Scope it: trigger a re-capture only for a field that matters this tick and
    only up to a small retry budget, so it doesn't spin the capture loop.
- **Confidence threshold.** Prefer high-confidence OCR boxes; ignore low-
  confidence ones rather than trust a shaky read.

## Consequences

- OCR becomes a seam with fallbacks rather than a single call; the pure parsing /
  validation stays in `:vision` and unit-testable, while capture, cropping and
  re-capture live in `:app` (ADR-1 boundary holds).
- Watch mode shows steady values through transient bad frames; LIVE gains no new
  risk because a miss still means "don't act".
- Slightly more CPU per uncertain tick (an extra crop/OCR, an occasional second
  capture), bounded by the retry budget. Verification frames never persist, so no
  storage or privacy cost.
- "Never miss" is reframed honestly as "misses are rare and always harmless" —
  an absolute guarantee is not claimed.

## Status of the pieces

| Technique | State |
|-----------|-------|
| Couldn't-read ⇒ wait/hold | in place |
| Per-field memory (balance, stake) | in place; generalise + TTL |
| Sanity bounds (winnings, balance gate) | in place |
| Crop + upscale + contrast | balance only; extend |
| Multi-frame confirmation | planned |
| Second-look re-capture (never stored) | planned |
| Confidence threshold | planned |
