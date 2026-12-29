# Architecture Decision Records

Short records of significant, hard-to-reverse decisions. Each ADR states the
context, the decision, and its consequences, so later work (and later sessions)
can see *why*, not just *what*.

| ADR | Title | Status |
|-----|-------|--------|
| ADR-1 | Recognition architecture & confidence — screen classification is colour-based and pure (`:vision`, JVM-tested); OCR lives in `:app`; a `GameState`/`Reading` carries a confidence that drives a confirm gate; an un-understood screen is `UNKNOWN` so the Brain stops rather than guesses. Described in [`../architecture.md`](../architecture.md) (the Eyes section) and referenced throughout the `:app`/`:vision` code. | Accepted (implicit) |
| [ADR-2](0002-ocr-read-reliability.md) | OCR read reliability — layered fallbacks so a miss is harmless and misses are rare (crop+upscale, per-field memory, sanity bounds, multi-frame voting, a never-stored second-look re-capture). | Proposed (partially implemented) |
| [ADR-3](0003-full-board-capture.md) | Full-board capture — read each revealed row's bomb column(s) per frame, key by the row's unique multiplier, stitch across the reveal/scroll frames into one per-round board, finalize at round end; persist per-round + time-ordered in the recording and logbook so the pattern track gets dense position data. | Proposed (impl.; real-reveal tuning owner-on-device) |
