# Parking Lot (deferred knowledge — not a queue)

The backlog is a work queue you act on; this file is the knowledge base
you **don't** act on yet. Research findings, open design questions,
advisory "should we…?" items, deferred work, and someday ideas live here
so the backlog stays a queue an agent can actually work from. Nothing
here is urgent, nothing here is capped, and nothing here blocks a gate.
The record of a finding is its own row plus the commit / session entry
that produced it; git history keeps every row, so promoting or dropping
one loses nothing.

**One rule keeps the two files honest: a parking-lot row is not a task.**
If an item becomes actionable — it now has a clear next step and someone
to take it — **promote** it: cut the row here, add an actionable row to
`backlog.md` (a fresh `B-` ID, one line, pointing back at this row's `P-`
ID if the context matters), and leave it here only as a one-line
"→ promoted to B-… " stub if you want the breadcrumb. An item that turns
out to be wrong or moot is just deleted — history remembers it.

Every row gets a stable **ID** — `P-<added YYYY-MM-DD>-<n>`, n = that
date's next sequence in the file — and a **Summary** cell with enough
context that a future session can pick it up cold. Keep status
qualifiers in the text ("advisory", "needs a decision", "blocked on X",
"deferred by owner"). There is **no cap** here and **no priority** —
items are grouped by *kind*, because the whole point is that these are
not competing for the top of a queue.

This file belongs to the **current office**. When the office closes, the
parking lot is **not** re-seeded wholesale: the closing session promotes
what is now actionable into the new backlog and records the rest in the
permanent record (`history/office-<NNN>.md`, "Open threads"). A cold
idea earns its way into the next office by becoming work, not by being
copied.

Full spec: `.context_ledger/core/schemas/ledger-schema.md` →
"The parking lot".

## Findings

What we learned that isn't work yet — observations, measurements, root
causes, "the current design does X because Y".

| ID | Summary |
|----|---------|

## Open questions

Advisory questions, decisions still up for grabs, "should we…?" — a
question is not a task until it has an owner and a next step (then it
becomes a backlog row or an ADR in `plans/decisions.md`).

| ID | Summary |
|----|---------|
| P-2026-12-23-1 | Open question, needs the owner: what is `pluck`? The repo has no README, code, manifest or CI — only the Context Ledger and its entry points — so its purpose is recorded nowhere. Once stated, write a README and a `.gitignore` from facts rather than guesses (asked in the 2026-12-23 review) |
| P-2026-12-23-2 | Open question, needs the owner: how should feature work reach `main` — feature branch → pull request, or direct push? Bootstrap used the protocol default (direct push) because the repo was empty and no branch workflow was stated; the answer goes into `workflows/active.md` and `user/preferences.md` |
| P-2026-12-26-1 | Recognition review (2026-12-26) deferred notes. (D) `MlKitTextReader.read` blocks on `Tasks.await`, so the engine loop MUST run off the main thread (Dispatchers.Default/IO) when wired into the service, or OCR silently returns empty. (E) `PluckEngine.recordResolution` logs the *configured* `cashOutRow` multiplier/stake, not the actual row — fine for Live strategy play, inaccurate for Watch-only logging now that rows/winnings are OCR'd; use the read row for Watch. (F) the loop stops on 2 confirmed UNKNOWN frames (by design, §8), so the engine must be started in-game; tolerate a brief startup grace if lobby/loading blips prove annoying. Fixed in the same review: winnings OCR region no longer overlaps the ladder column; rows are no longer guessed from a default stake; an unaligned ladder on a play screen briefly lowered confidence (clarify) instead of a hard CARD_MISMATCH — but that was REVERTED in 0.5.6 (vc21): tying screen confidence to ladder alignment sank real READY/PICKING reads below the confirm gate (0.6), so the overlay showed only "Paused" and never a read. Screen confidence is now the classifier's alone; see P-2026-12-26-2 for where the misaligned-ladder safety must instead live for LIVE. |
| P-2026-12-26-2 | LIVE safety (from the vc21 confidence revert): a ladder that does not align to the card is reported as-read in `GameState.readCashOuts` (rows as-read, `Alignment.NoMatch`) but no longer lowers confidence. Before LIVE tapping cashes out based on a row, the misalignment MUST be caught at the act/decision layer — `GameCard.verify` (§4) and/or the Brain refusing CashOut on a non-aligned ladder — NOT at the read gate. Otherwise a wrong-row cash-out could fire. Decide the exact guard when wiring `AppleOfFortuneTapPlan` + LIVE. |

## Deferred work

Real tasks, consciously parked — not now, but keepable. This is where a
backlog row goes when the cap forces a prune and the item still matters:
out of the queue, not into the void.

| ID | Summary |
|----|---------|
| P-2026-12-23-3 | Deferred until there is code: `workflows/gates.conf` lists no project commands and hybrid discovery finds none, so every pre-commit gate passes with a NOTICE — add the lint / typecheck / test / build lines once `pluck` has a manifest |
| P-2026-12-26-3 | Blocked on the owner's on-device recordings (this cloud session has no device, so nothing on the recognition/LIVE line can be on-device-verified — only against the 8 committed fixtures). Needed from the owner: Settings → "Record entire session" → play a run through win AND loss → Stop → Export, ideally one in LIGHT and one in DARK theme (device is dark; fixtures may be another theme). Unblocks: (a) confirm/retune win/loss classification for the device theme — see B-2026-12-26-6; (b) LIVE tap landing — `AppleOfFortuneTapPlan.tapFor` stays a stub and the card stays DRAFT until a real run confirms taps, see P-2026-12-26-2; (c) lobby account-balance OCR (outside the board) — separate target, deferred. Resume the recognition/LIVE work once recordings arrive. |

## Someday

Loose ideas with no owner and no hook yet. The lowest-pressure shelf.

| ID | Summary |
|----|---------|

<!-- TEMPLATE — add one row to the matching section:
| P-<YYYY-MM-DD>-<n> | <enough context that a future session can pick
      this up cold — status qualifiers in the text; promote to the
      backlog when it becomes actionable> |
-->
