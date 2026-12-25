# Protocol Overrides (update in place — project-owned)

Project-local adjustments to the protocol. Sessions read this file
right after loading their edition; where an override and the edition
conflict, **the override wins** — except the two rules nothing can
override: secret handling and append-only guarantees.

Overrides are standing, project-shaped deltas — not session
instructions (those die with the session) and not user preferences
(those live in `../user/preferences.md`). Core updates never touch
this file: customizations here survive every core version bump.

Because they survive core bumps, an override can quietly keep a project
diverged from a core that was later fixed — or diverged from a core that
is *still* broken everywhere else. So tag every override by kind:

- **`[core-defect]`** — core is wrong/broken here and this bullet is a
  local patch. `ledger-sync harvest` collects these into the package so
  the fix ships in a future core and the next project bootstrapped from
  it never rediscovers the workaround.
- **`[project-local]`** — core is fine; this project just works
  differently (git-flow, house style). Never harvested; stays local.

<!-- TEMPLATE — one bullet per override, tagged by kind, with provenance:
- **[core-defect]** <what core says> → <what THIS project does instead> —
  <why + which core version is broken> (set by <user/agent>, YYYY-MM-DD)
- **[project-local]** <what core says> → <what THIS project does instead> —
  <why this project differs> (set by <user/agent>, YYYY-MM-DD)

Examples:
- **[core-defect]** ledger-sync verify hashes with `sha256sum` → use
  `certutil -hashfile <file> SHA256`; `sha256sum` isn't on stock Windows
  PATH — core assumes POSIX coreutils (set by agent, 2026-07-20)
- **[project-local]** Push to main after each commit → push to the
  `develop` branch; main is release-only — repo uses git-flow (set by
  user, 2026-07-14)
-->

- **[project-local]** Cloud edition Step 12 pushes by re-adding the token to the remote URL, pushing, then stripping it → in `pluck` the remote URL never carries the token, not even between two commands: a push reads the PAT from gitignored `memory/secrets/github-pat` (line 1) into a one-shot in-memory credential helper (`git -c credential.helper= -c 'credential.helper=<helper that prints the host, a username and the token as password>' push origin main`; any non-empty username is accepted — verified with `pluck` on 2026-12-23), so nothing is written to `.git/config`. A machine with its own credential helper (a local agent) uses that instead; the rule is only that the URL stays tokenless — stricter than the edition, with the same secret-handling guarantees (set by agent, 2026-12-23)
- **[project-local]** Push to `main` directly after each commit → a session whose harness confines it to a `claude/*` branch (cloud/CI, e.g. session_015pTZXo16pQYDCN27nCX5Vr) commits to that branch and opens a PR; `.context_ledger/` memory rides to `main` when the PR merges. A local agent not so restricted still pushes to `main` per the edition. The restriction is the harness's, not a project preference — a session that *can* push to `main` should. Check-in's roster row + `ledger-gates run pre-commit` are still done locally and never deferred; only the push target changes (set by agent, 2026-12-25)
