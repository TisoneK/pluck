# ADR-3: Full-board capture (per-round revealed-board recording)

**Status:** Proposed (implemented behind Watch recording; real-reveal
verification is owner-on-device)
**Date:** 2026-12-29
**Relates to:** ADR-1 (recognition architecture & confidence), ADR-2 (OCR read
reliability), backlog `B-2026-12-29-1`, enables the pattern track `B-2026-12-26-1`

## Context

The owner's hypothesis about Apple of Fortune is **temporal**: on a given ladder
row the stale-apple (bomb) holds one column for a *run* of rounds, then shifts
(a restart resets it). Testing it needs the bomb column **per row, per round, in
time order**.

Today we cannot sample that densely. At round-end the app reveals the whole
board and **auto-scrolls it up**, so row 1 (and the lower rows) scroll off-screen
within one or two frames. The 2026-12-29 pattern review (`reviews/…-pattern-review.md`,
"Realigned analysis") could recover only ~1–2 row-1 reveals per recorded session
across the 7 uploaded zips — too sparse to confirm or kill the hypothesis.

The full board is therefore **never in a single frame**. It is spread across the
sequence of reveal/scroll frames, each showing a different window of ~8 of the 10
rows. To capture it we must read each row as it passes and stitch the per-frame
reads into one per-round board.

### What the reveal looks like (evidence)

- A revealed cell is colour-coded by its **background**: **green background = safe**
  (a whole red apple on green), **red background = bomb** (the pale apple-core on
  red). The background is the discriminator, not the apple.
- Bombs-per-row are fixed and already confirmed on 3 reveals: rows 1–4 = 1 bomb,
  rows 5–7 = 2, rows 8–9 = 3, row 10 = 4.
- Each row carries a **unique** multiplier label down the left column
  (×1.23 … ×349.68). Multipliers never repeat, so the multiplier is a collision-free
  row key across scroll frames — the review already keys row-1 reveals this way.
- **Honest limit:** the two committed reveal fixtures (`04_result_win.jpg`,
  `05_result_loss.jpg`) are the **dimmed result overlay** (board ≈ black; the
  classifier keys REVEALED_WIN/LOSS off `dim ≥ 0.90`). On that dimmed overlay the
  per-cell colour is too dark to read reliably (verified by sampling the tile grid:
  channel values ~5–40, no clean red/green separation). The **vivid** reveal frames
  — where green/red backgrounds are unambiguous — exist only in the owner's
  uploaded recordings, which are **not** in this repo. So the pixel thresholds and
  the exact when-to-read window can only be *tuned and verified on a real
  on-device Watch run by the owner*; here we prove the algorithm on synthetic boards
  and keep the colour test deliberately permissive/parameterised.

## Decision

Add a capture path that reads each readable row's bomb column(s) per frame, keyed
by the row's unique multiplier, and stitches the per-frame reads into one
per-round board, finalised at round end. Keep the module split of ADR-1.

### Row keying

- **Key every row by its multiplier**, rounded/compared to 2 dp (the labels show
  2 dp; reuse `LadderReader`'s `MATCH_TOLERANCE = 0.02`). Multipliers are unique
  per row, so two scroll frames showing the same physical row land on the same key
  — no double-count, no mis-key. Row **index** (1-based, bottom = 1) is derived
  only at finalize, by aligning the collected multipliers to the card ladder
  (`LadderReader.align`), so a row we never resolved to an index still carries its
  multiplier and bombs.

### Where the work lives (ADR-1 boundary)

- **`:vision` (pure, no Android, JVM-tested):**
  - `LadderReader.readLabels(boxes)` → the multiplier labels *with their Y*
    (`LadderLabel(multiplier, centerY, confidence)`); `read()` is refactored to use
    it so there is one label-filtering rule.
  - `AppleOfFortuneReader.readRevealedRows(img, boxes)` → for each readable ladder
    label, sample the 5 tile cells at that row's Y across the measured tile columns
    (`AppleOfFortuneVision.tileColumnCenters()`), classify each cell bomb (red-bg) vs
    safe (green-bg), and emit `RevealedRow(multiplier, bombColumns, confidence)`.
    A row is emitted only when its cells read **confidently** as reveal cells (every
    cell clearly red- or green-dominant); an ambiguous row (normal climbing board,
    wood/sprout tiles, or the dimmed overlay) yields nothing. That gate is what keeps
    it from firing on non-reveal frames without needing a new `ScreenKind`.
  - `RevealedBoardStitcher` — a **pure** accumulator (a mutable `multiplier → RevealedRow`
    map, no Android types): `add(rows)` merges a frame keeping, per key, the
    higher-confidence / more-complete read; `finalize(cardCashOuts)` aligns keys to
    row indices and returns a `core` `RevealedBoard`, then `reset()` for the next
    round.
  - *Note on the task's "stitch in `:app`":* the stitch **algorithm/state** is pure
    Kotlin with no Android dependency, so per ADR-1's testability principle it lives
    in `:vision` and gets real JVM unit tests (the alternative, `:app`, cannot
    unit-test without the Android SDK). `:app` owns only the **lifecycle** — when to
    feed frames, when to finalise, where to persist.
- **`:core` (pure data, so the logbook can hold it — `:core` must not depend on
  `:vision`):** `RevealedBoard(rows: List<RevealedBoardRow>)`,
  `RevealedBoardRow(row, multiplier, bombColumns)`, plus a compact string codec
  (`encode()`/`decode()`) for the Room column and the export file. `RoundRecord`
  gains `revealedBoard: RevealedBoard? = null`.
- **`:app` (stateful / Android wiring):**
  - `Reading` carries `revealedRows` (the per-frame read), computed by
    `AppleOfFortuneRecognizer` alongside geometry (it already holds the pixels + OCR).
  - `PluckEngine` holds a `RevealedBoardStitcher`; while a round is in flight it
    feeds each confirmed reading's `revealedRows`, and on the transition to a result
    screen it finalises the board, attaches it to the `RoundRecord`, and resets.
  - Persist: the `RoundRecord.revealedBoard` rides into the logbook (Room column +
    v1→v2 migration) and is surfaced in History. The engine also emits each
    finalised board to the recording via the existing listener seam, where the app
    writes a **time-ordered** `boards.jsonl` into the session folder (one line per
    round: `{round, ts, rows:[{row, multiplier, bombColumns}]}`) so it ships inside
    the Watch-recording zip the pattern track consumes.

### Finalize

- Finalise on the same transition the engine already uses to record a resolved
  round (`roundInFlight && screen.isResolved()`), so the board and the round row
  are written together. Then `reset()` the stitcher so the next round starts clean.
- A round that never produced a confident reveal read finalises to an **empty**
  board (persisted as null / omitted), never a guessed one (spec §8 discipline:
  couldn't-read ⇒ record nothing, don't invent).

## Consequences

- The pattern track gets a dense, time-ordered position table (every readable row
  of every round), not just the 1–2 row-1 reveals the scroll leaves on screen —
  so the persistence hypothesis can prove out or die on real data.
- The ADR-1 boundary holds: pixel reading + the pure stitch stay JVM-testable in
  `:vision`; `:core` gains only plain data; Android/stateful wiring stays in `:app`.
- New per-frame cost is one extra grid sample on frames that look like a reveal;
  negligible on non-reveal frames (the confidence gate drops them early).
- **Not verified against real reveals here.** The colour thresholds and the
  reveal-frame gate are proven on synthetic boards only; tuning + true multi-frame
  stitch verification require an owner on-device Watch run (same posture as the LIVE
  tap work). The PR and session entry say so plainly.

## Status of the pieces

| Piece | State |
|-------|-------|
| `LadderReader.readLabels` (multiplier + Y) | this change |
| `readRevealedRows` (per-frame bomb columns) | this change (synthetic-tested) |
| `RevealedBoardStitcher` (key-by-multiplier, merge, finalize) | this change (JVM-tested) |
| `core` `RevealedBoard` + codec | this change (JVM-tested) |
| `Reading.revealedRows` + recognizer wiring | this change |
| Engine stitch + finalize at round end | this change |
| Persist in logbook (Room v2) + History | this change |
| `boards.jsonl` in the recording / export | this change |
| Colour-threshold + reveal-gate tuning on real frames | **owner on-device** |
