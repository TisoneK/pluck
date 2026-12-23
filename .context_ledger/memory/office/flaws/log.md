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
