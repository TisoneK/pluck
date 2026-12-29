# Agent + Model Registry (update in place)

Which agents and models have worked on this repo — and what they've
shown they can and can't do here. Update your row each session (last
seen + session count); add a row only if this **(agent, model) pair** is
new. The Observations section is how the user learns which agent to hand
which task, and how agents learn a predecessor's blind spots (and verify
its work accordingly).

> **Update in place — do NOT append a duplicate.** This is not an
> append-only log. There is exactly one row per (agent, model) pair: to
> correct a count, model note, or date, **edit that row** — its prior value
> is safe in git history, so you lose nothing. Never add a second row for a
> pair that already exists (that is how a registry ends up with two rows
> and conflicting counts). Different models for the same agent are separate
> rows — that is expected, not a duplicate. `sh .context_ledger/core/bin/ledger-mem
> check` (Windows: the `.ps1`) flags a duplicated (agent, model) key.

<!-- TEMPLATE — one row per agent+model pair:
| <agent name> | <model id> | YYYY-MM-DD | YYYY-MM-DD | <count> |
-->

| Agent | Model | First seen | Last seen | Sessions |
|---|---|---|---|---|
| z.ai agent | zgo/glm-5.4 | 2026-12-23 | 2026-12-23 | 1 |
| Claude Code | claude-opus-4-8 | 2026-12-25 | 2026-12-29 | 3 |

## Observations

Concrete, evidence-based capabilities and limits — things demonstrated
in this repo's sessions, not marketing claims or self-assessment.
Update in place when a newer session contradicts an old observation.

<!-- TEMPLATE — one bullet per observation:
- **<agent> / <model>:** <what was observed — concrete and checkable, e.g. "Read tool truncates files >500 lines; needs offset/limit", "SSRF fix shipped with regression test, verified green"> (YYYY-MM-DD)
-->

- **z.ai agent / zgo/glm-5.4:** Bootstrapped `.context_ledger/` into an empty repo from core 2.5.2: read every package script before running it, `ledger-sync verify` came back `core OK`. The Read tool truncates long files — the 1137-line protocol edition took three ranged reads. Shell env vars do not survive between tool calls. (2026-12-23)
- **z.ai agent / zgo/glm-5.4:** Same session, after a context compaction: a credential that lived only in chat was lost with the context — the first push failed and the session needed a second user turn; recovered once the PAT was re-supplied and written to `memory/secrets/` first. Wrote a pre-commit check that only echoed "do not commit" on a mismatch, and the commit ran anyway (the committed tree was verified equal to the gated one afterwards); the replacement check exits non-zero and blocks. Every push of the session went through a one-shot in-memory credential helper with the remote URL tokenless throughout. (2026-12-23)
- **Claude Code / claude-opus-4-8:** Session 4 (Jabari) implemented B-2026-12-29-1 full-board capture end-to-end: design-first ADR, pure JVM-tested `:vision` read+stitch, `:core` codec, `:app` engine/recorder/logbook wiring with a Room v1→v2 migration; set up JDK17 (apt) + Android SDK and ran `:app:assembleDebug` + all four modules' unit tests green before each commit; drew the `:core` must-not-depend-on-`:vision` boundary correctly (persisted data in core, recognition in vision). Held the honest line on unverifiable work: recognised the committed reveal fixtures are the dimmed overlay (tile colour unreadable) and marked colour-threshold + multi-frame-stitch verification as owner-on-device rather than claiming it. (2026-12-29)
