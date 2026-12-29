# Flaws Log (append-only — flows to the protocol package)

Friction caused by the `.context_ledger/` system or the protocol itself. See
`README.md` in this directory for the split between `flaws/` and
`inefficiencies/`.

Append-only, but compactable — the log never grows without bound:

- **Resolved entries move verbatim** to cold storage: once an entry is
  explicitly marked `RESOLVED` / `superseded` / fixed, cut it unchanged
  into `archive.md` in this directory so startup reads only the live
  entries. Age alone never makes an entry eligible — an unresolved flaw
  stays here as a live trap.
- **Repeats roll up:** when 3+ entries describe the same recurring
  protocol trap, append ONE consolidated `Recurring` entry — the pattern,
  how many times, the current workaround — and move the individual
  entries verbatim into `archive.md`. The live log keeps the pattern, not
  the repeats.

`ledger-mem prune` reports log sizes, archive-eligible entries (`--list`
names them), and roll-up candidates.

<!-- TEMPLATE — copy below the last entry:
---
## YYYY-MM-DD — <agent> / <model> (Session N)

- **Flaw:** <what in the protocol or .context_ledger/ system didn't work>
- **Symptom:** <what happened to the agent — the observable friction>
- **Root cause:** <why the protocol/.context_ledger/ let this happen>
- **Suggested fix:** <concrete change to the package — a step, a pitfall,
  a template, a rule>
- **Status:** open | fixed in package <commit-sha or date>
-->

---
## 2026-12-23 — Amani / zgo/glm-5.4 (Session 1)

- **Flaw:** Cloud edition Step 1 is scoped "Obtain PAT (private repos only)" and tells the agent "If the repo is public, skip — clone directly", and the secrets file is framed as "a convenience" ("The `GIT_TOKEN` env var is the primary store; the file is a convenience"). A sandbox still needs the PAT to *push* to a public repo, so the protocol never makes "persist the chat-pasted PAT" an explicit early action.
- **Symptom:** Public repo, so it was cloned without a token. The PAT existed only in the user's chat message; the mandatory reading phase that follows was long and the conversation context was compacted, and the summary (correctly) carried no credential, so the value was gone for good. Bootstrap steps 1a–1d were completed locally and committed (`192820c`), then the push failed with `could not read Username` (exit 128; no credential helper at any config level). The session is blocked until the user pastes a PAT again — one wasted user turn, and nothing on `main` at the end of the first session.
- **Root cause:** The only store the protocol leaves for a public-repo cloud session is the chat message, and a chat message does not survive context compaction, while the gitignored `memory/secrets/github-pat` file does (within the sandbox). The protocol argues about the file's *reset* durability but never about its *context* durability.
- **Suggested fix:** (1) Rescope Step 1 to "Obtain PAT (private clone OR any push)": a public repo is cloned anonymously but still needs the PAT to push — do not skip. (2) Make the first write after the secrets directory exists (i.e. right after `ledger-sync bootstrap`, before any reading) be the pasted value in `memory/secrets/github-pat` (mode 600, `git check-ignore` proven), and read `GIT_TOKEN` from that file in each command. (3) Add a pitfall: "A chat message does not survive context compaction — a credential that exists only in chat is lost with it; the secrets file is the session's store, not a convenience."
- **Status:** open

---
## 2026-12-23 — Amani / zgo/glm-5.4 (Session 1)

- **Flaw:** The codename form a new session should take is stated three different ways. `office/agents/roster.md` says "Use the structured form `OF<oo>SS<ss>` … new sessions take the structured form". `ledger-mem`'s usage says "a live roster codename must be S<NNN> (solo) or OF<NN>SS<NN> (cohort)". The cloud edition (lines 427, 443, 445, 1088), the generated `AGENTS.md` and `CLAUDE.md` (from `core/templates/`) and `memory/collaboration/README.md` (lines 14, 34, 50) all say `S<NNN>` and never mention the structured form.
- **Symptom:** An agent that follows the edition or the entry points signs `S001`; one that follows the roster header signs `OF01SS01`; one that reads the `ledger-mem` help is told the structured form is for cohorts. This session met the rule only in the roster header and took `OF01SS01`.
- **Root cause:** core 2.4.0 taught the tools the structured form and later PATCHes fixed the tooling ("both forms match now", "usage and error strings … name both forms"), but the prose that tells a new session which form to *take* was unified nowhere: the roster template got one sentence, every other document kept `S<NNN>`.
- **Suggested fix:** State the rule once (in `ledger-schema.md` → "The live office") and reference it from the roster header, the check-in step of both editions, Pitfall 45, the `AGENTS.md`/`CLAUDE.md` templates and `collaboration/README.md`; align the `ledger-mem` usage line with it.
- **Status:** open

---
## 2026-12-23 — Amani / zgo/glm-5.4 (Session 1)

- **Flaw:** The solo-session claim/release ceremony is documented only in `memory/collaboration/README.md` ("Solo sessions use the same light path … your session still writes a `claim` … at start and a `release` … at close"). The step lists say otherwise by omission: cloud edition line 153 ("Without those IDs, the existing one-agent-per-repo workflow and `tasks/current.md` lock remain in force"), Step 3 (line 448) and Step 15 (line 587) tell only collaboration sessions to emit a `claim` / `release`, and `kickoff.md` Phase 3 routes a solo session to no event at all.
- **Symptom:** An agent that follows the steps never writes its solo claim or release. This session found the ceremony only because kickoff Phase 3 orders the collaboration README read in full, and could not tell from the docs whether the integration gate should take its own `--session <codename> --issue <slug>` scope.
- **Root cause:** The light path was extended to solo sessions in one document; the editions' steps and the kickoff were not updated with it.
- **Suggested fix:** In both editions' check-in step and Step 15, and in `kickoff.md` Phase 3: "Solo sessions write a `claim` at start and a `release` at close too (`collaboration/README.md`)", and say whether the integration gate takes the solo scope.
- **Status:** open

---
## 2026-12-23 — Amani / zgo/glm-5.4 (Session 1)

- **Flaw:** `ledger-sync status` rewrites the tracked `memory/core.lock` the first time it runs on a host (and whenever the source clone moves): `record_source` skips the write only when the `source_*` block is unchanged, and that block carries a host-specific absolute `source_path`. Neither `kickoff.md` Phase 1 (which ends at "commit a new `.claude/settings.json` on its own") nor Step 3 of the edition says what to do when `core.lock` changes.
- **Symptom:** Phase 1 left a modified tracked file with no instruction, and Phase 2 then expects "`git pull --ff-only` on a clean tree". Cost: one small commit (`ed8077d`) and a stop to decide whether a dirty `core.lock` was expected. A project worked on from several hosts gets one such commit per host switch.
- **Root cause:** Provenance recording writes to a tracked file as a side effect of a command the kickoff presents as a read-only check (`# drift: is a newer core available?`), and no commit instruction was added for the case where it changes.
- **Suggested fix:** One line in `kickoff.md` Phase 1 after `status`: "if `memory/core.lock` changed, commit it (`chore(ledger): record core source provenance`)". Optionally record the source path relative to the project so a host switch stops rewriting it.
- **Status:** open

---
## 2026-12-25 — Baraka / claude-opus-4-8 (Session 2)

- **Flaw:** The protocol assumes the check-in push is possible at session start and that the push policy is "push to `main` directly" (active.md, kickoff Phase 2). It has no path for a session that (a) cannot push at all at start, or (b) is restricted by its harness to a feature branch and may not touch `main`. Both are common for cloud/CI agents.
- **Symptom:** This session could not push at start (GitHub App not installed for the org → HTTP 403) and is confined to branch `claude/dreamy-newton-5il5ox`. Facing "check in (push) before any product work" with no way to push, the agent skipped the check-in and did the product work first (commit `10a98f5`), landing it with no roster row, no `ledger-gates` pass and no guard hooks — a straight protocol violation. The check-in (`326899d`) was only possible retroactively once push was restored.
- **Root cause:** Check-in is defined as a push, and the push target is fixed to `main`; neither the "no push yet" nor the "branch-only" case is covered, so the agent is forced to choose between stalling and violating.
- **Suggested fix:** (1) Split check-in into a local step (roster row + `ledger-gates run pre-commit`, committed) that is always required, and a push step that may be deferred until push is available — the local gate still prevents an ungated product commit. (2) Add a `[project-local]` push-policy override for branch-restricted sessions ("commit to `<branch>`, open a PR; memory rides in with the merge") and reference it from kickoff Phase 2 so a branch-only agent has a sanctioned path instead of a violation.
- **Status:** open

---
## 2026-12-29 — Imani / claude-opus-4-8 (Session 3)

- **Flaw:** The protocol models ONE work lifecycle — advisor gives a directive → agent sets one `current.md` task → execute → gate → commit → log → close out. Every primitive is convergence-shaped. There is no mode for **open / exploratory / co-discovered work** (analysis, research, design, strategy) where the goal is negotiated with the advisor across many exchanges rather than specified up front. (Owner raised this directly: the protocol "is trained on: advisor gives a task/directive then the agent works just like that — works for product work mostly … too shallow".)
- **Symptom:** In this review-only session the agent (a) took the advisor's direction ("go deep on the session patterns") as a spec to execute, froze early on a wrong reading ("prove it's RNG"), and produced a confident deliverable the advisor had not actually asked for — advisor: "I don't even think we are aligned"; (b) after each micro-step ran to commit/push and offered close-out, losing the thread — advisor: "once you go to the ledger you forget everything else." The per-turn re-injected floor (loudest lines: check-in / gates / commit / push / OPEN SESSION close-out) actively pulls toward banking-and-closing.
- **Root cause:** No open-inquiry primitive. `current.md` = "exactly one task" forces an early, possibly-wrong framing; `sessions.md` is a done-log; the close-out/commit nagging fires every turn regardless of whether the work is convergent. Nothing represents "goal still being negotiated — stay open, don't close." The one guard ("think past the literal") is prose, not machinery, and loses to the convergence pressure.
- **Suggested fix:** Add an **exploratory / inquiry mode** (kickoff + `workflows/active.md`): (1) an explicit ALIGN step — restate the goal in your own words and get the advisor's yes BEFORE producing, for analysis/design/strategy work; (2) let `current.md` hold an open question + a revisable "working understanding" instead of one frozen task; (3) suppress the close-out / commit-and-done nagging until the advisor signals convergence; (4) separate "banked a finding" from "inquiry is done".
- **Status:** open

---
## 2026-12-29 — Imani / claude-opus-4-8 (Session 3, incident)

- **Flaw / incident:** `core/templates/memory/office/agents/sessions.md` drifted from `core/MANIFEST.sha256` → `ledger-sync verify` FAILS (core integrity). 5 real session entries (vc40/41, vc44, vc45, vc46; 2026-12-26) were written into the **core template** instead of `memory/office/agents/sessions.md`. The edits are committed across `4b3e2a7 / 6f39818 / bd3ffa6 / dc58909`; the manifest was last written at bootstrap `192820c` and never regenerated.
- **Symptom:** exit gate + `ledger-sync verify` fail (CORE INTEGRITY FAILURE). The real session log was ALSO missing vc40-46 history (it lived only in the core template + git). Downstream risk: a fresh install copies this corrupted template as its skeleton; and a naive `ledger-sync rollback` would silently drop the leaked history if not rescued first.
- **Root cause:** a session wrote under `core/` (the "never write under core/" rule) — almost certainly editing the template path by mistake for `memory/.../sessions.md`; the manifest was not regenerated, so verify flags it. Secondary: nothing blocked or caught the core-template edit at commit time (neither the git pre-commit hook nor `ledger-mem lint` flags an edit to a `core/` file).
- **Suggested fix:** (1) restore core — `ledger-sync rollback` (after rescuing the 5 entries → done 2026-12-29 into real `sessions.md`); (2) add a guard that blocks commits touching `core/` outside a sanctioned release (git pre-commit), since every agent is told never to write core; (3) make the template path harder to mistake for the live log (distinct name / obvious read-only marker).
- **Status:** open — core still fails verify; `ledger-sync rollback` pending owner go-ahead. The 5 entries are rescued into `memory/.../sessions.md`.
- **Update (2026-12-29):** incident half RESOLVED — owner approved; core restored via `ledger-sync rollback` (commit 4433de0), `ledger-sync verify` passes (2.5.2). The 5 entries now live only in `memory/office/agents/sessions.md`. Flaw stays **open**: the guard (block `core/` edits at pre-commit, so this can't recur) is not yet implemented — for the maintainer.
