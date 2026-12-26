# Architectural Decisions (append-only, ADR-style)

Decisions already made — future agents respect these rather than
relitigating them. To reverse one, append a new ADR that supersedes it.

<!-- TEMPLATE — copy below the last entry:
---
## ADR-N: <short title> (YYYY-MM-DD)
- **Status:** accepted | superseded by ADR-M
- **Context:** <what forced the decision>
- **Decision:** <what was decided>
- **Consequences:** <trade-offs accepted; what future agents must respect>
-->

---
## ADR-1: Self-correcting recognition loop + how recognition is built (2026-12-26)
- **Status:** accepted
- **Context:** Recognition (the Eyes' interpretation half,
  `AppleOfFortuneRecognizer`) is the keystone that turns frames into
  `GameState`. Two failure modes must be designed out from the start: (a)
  acting on a misread (an animation/transition frame, a half-drawn board, an
  OCR slip) and (b) hard-coded config drifting from reality (the real Apple of
  Fortune board is 5×10 and scrolls; an earlier hard-coded ladder was wrong).
  Recognition also uses Android-only OCR, which must not make the logic
  untestable. Evidence from a real capture: multiplier labels and the active-row
  green pill are clearly legible at the current 0.5 capture scale, so OCR needs
  no fps sacrifice.
- **Decision:**
  1. **The loop never acts on an unconfirmed reading.** Each engine tick:
     capture → recognize (→ reading + confidence) → **clarify gate** (low
     confidence / transition / failed invariant ⇒ re-capture, up to a budget,
     before falling back to `UNKNOWN`/stop — clarify first, stop last, never
     guess) → **confirm/debounce** (same actionable state across N consecutive
     reads before acting) → Brain decides → **act + verify** (after a tap, poll
     until the predicted change appears or timeout ⇒ stop `TAP_NO_EFFECT`, never
     tap twice).
  2. **Auto-correct via invariants, not trust:** ladder monotonic-increasing and
     matching the card; `winnings ≈ stake × multiplier(rowsClimbed)`;
     `rowsClimbed` only +1 within a round; bounded balance deltas. A broken
     invariant triggers a re-read; a persistent one stops.
  3. **Auto-config:** a calibration pass reads the ladder from the screen and
     builds/validates the card (committing only when stable reads agree and the
     invariants hold), instead of trusting constants. `GameCard.verify()` keeps
     its spec-§4 job of stopping on a mismatch *during* play.
  4. **Testability:** recognition logic runs over a portable pixel abstraction
     (`PixelImage`) so it unit-tests in pure JVM against committed reference
     frames; the Android `Bitmap` is a thin adapter. OCR sits behind a
     `TextReader` interface (Android ML Kit impl + test fake); only OCR is
     Android-only. Confidence lives in the app layer so `core`'s `GameState`
     stays pure/portable.
- **Consequences:** Recognizers return a confidence-bearing reading, not a bare
  `GameState`. The engine owns the clarify/confirm/act-verify gates (filling the
  existing `PluckEngine.act()` TODO). More reads per decision (latency/CPU) in
  exchange for not acting on misreads — acceptable and the whole point. ML Kit
  is the chosen OCR (bundled, offline; ADR to be added when introduced in Phase
  2). Phase 1 adds classification/geometry over `PixelImage` + the clarify/
  confirm gate, with no new dependency.
