# Environments (update in place)

Machines and sandboxes agents have run on, and what it takes to work on
this project from each. One block per environment; update the matching
block (and its "last verified" date) every time you run on it again.

## Rules

1. **Match before you add.** At session start, check whether the machine
   you're on already has a block (use its "Identify by" line). Update the
   match; add a new block only for a genuinely new environment.
2. **Record what you verified, not what you assume.** A command belongs
   under "Verified commands" only after it ran successfully on this
   environment, this project.
3. **Agents never delete blocks.** An environment the project no longer
   uses may be pruned by the user; if you can't verify a block, leave it
   alone — its last-verified date already says how stale it is.
4. **Machine facts only.** Secret values go in `secrets/`; user
   preferences in `user/`; project-wide decisions in `plans/`.

<!-- TEMPLATE — one block per environment:
---
## <stable label — hostname, "Z sandbox", "GitHub Actions ubuntu-24.04"> (last verified YYYY-MM-DD)
- **Identify by:** <how an agent recognizes this env — hostname, $USER, workspace path>
- **OS:** <e.g., macOS 15.5 / Ubuntu 24.04 sandbox>
- **Runtimes:** <node X, python Y, ...>
- **Package manager:** <npm/bun/pnpm/pip/...>
- **Verified commands:** <install / test / lint / typecheck / dev-server commands that actually worked here, with cwd if it matters>
- **Quirks:** <e.g., "no psql installed", "port 3000 usually taken", "system Python locked down">
-->

---
## z.ai cloud sandbox (Debian 13) (last verified 2026-12-23)
- **Identify by:** `$USER` is `z` and the workspace root is `/home/z/my-project`; the project clone lives at `/home/z/my-project/pluck`, the package clone as its sibling `../context-ledger` (never match on the hostname — it is ephemeral)
- **OS:** Debian GNU/Linux 13 (trixie), kernel 5.10 x86_64, bash 5.2; no PowerShell engine, so `ledger-sync verify` skips its ps1 parse check
- **Runtimes:** git 2.47.3, node v24.23.0 / npm 11.21.3, bun 1.3.14, Python 3.12.16, GNU coreutils 9.7 (`sha256sum` present)
- **Package manager:** none in use — the repo has no code yet (npm, bun and pip are on PATH)
- **Verified commands:** from the repo root — `git clone https://github.com/TisoneK/pluck.git <dir>` (public, no PAT); `sh .context_ledger/core/bin/ledger-sync verify` → `core OK` 2.5.2; `sh .context_ledger/core/bin/ledger-sync status` (rewrites `core.lock` once per host — commit it); `sh .context_ledger/core/bin/ledger-guard install` (git hooks + `.claude/settings.json`, committed on its own); `sh .context_ledger/core/bin/ledger-gates checkpoint` and `run pre-commit` → PASSED (no project commands exist yet, so pre-commit runs the universal checks only); `sh .context_ledger/core/bin/ledger-gates run integration --session <codename> --issue <slug>` → PASSED (`collaboration check passed: 2 event(s), all claims resolved and agreements/releases complete`) and `sh .context_ledger/core/bin/ledger-gates run exit` → PASSED (`exit-check: … session logged, task cleared, row not left Working`) — both run bare; `git push -u origin main` — PAT required: supplied by a one-shot in-memory credential helper reading gitignored `memory/secrets/github-pat` (recipe in `memory/overrides/rules.md`), remote URL tokenless throughout
- **Quirks:** shell env vars do not survive between tool calls, so `GIT_TOKEN` is re-read from the gitignored `memory/secrets/github-pat` inside each push command; the GitHub REST API answers "API rate limit exceeded" from this sandbox (shared egress IP) — ask `git` itself for repo facts; a `cd` inside a command changes the harness working directory — prefer `git -C <absolute path>`; no global git config is written — set `user.name` / `user.email` per checkout; `ledger-sync status` rewrites the tracked `core.lock` the first time it runs on a host (source provenance with an absolute path) — commit the change; the conversation context can be compacted mid-session, so anything that lives only in chat (a pasted credential) is lost — store it in `memory/secrets/` before any long read
