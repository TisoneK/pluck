# Session Notes: 2026-12-23 — Session 1

Session-scoped detail for Amani (OF01SS01) / zgo/glm-5.4. Durable facts were
promoted to their domain files (named next to each item); what stays here is
the process and the Step 7 discovery card.

---
## 2026-12-23 — Amani / zgo/glm-5.4 (Session 1)

### How the session went

1. **Bootstrap.** Cloned the empty public repo, set the identity per checkout,
   vendored core 2.5.2, filled the memory files, wired `AGENTS.md` and
   `CLAUDE.md`, committed as `192820c`. The first turn ended without a push
   (item 2).
2. **Dead end: a PAT that lives only in chat.** The first PAT was never
   stored; the context was compacted during the mandatory reading and the
   value was gone. The push failed with `could not read Username` (exit 128).
   On resume the re-supplied PAT went to `memory/secrets/github-pat` before
   anything else was read. (→ `office/flaws/log.md`)
3. **Dead end: the GitHub REST API.** `api.github.com` answers "API rate limit
   exceeded" from this sandbox (shared egress IP) — repo facts come from
   `git ls-remote` / `git fetch`. (→ `system/environments.md`)
4. **Dead end: an anonymous push.** `git push` without a credential fails —
   no helper at any config level; a public repo still needs the PAT to write.
5. **Decision: how to push.** Three options. (a) The edition's Step 12 —
   token in the remote URL for the push, then strip it — writes the token to
   `.git/config` between two commands. (b) A persistent credential helper in
   `.git/config` stays configured after the session. (c) A one-shot in-memory
   helper (`git -c credential.helper= -c credential.helper=…`) fed from the
   secrets file through the process environment. Chose (c): nothing at rest
   at any moment. Verified: pushes succeed, the remote URL stays tokenless,
   `git config --get-all credential.helper` stays empty, and GitHub accepts a
   neutral username with the PAT as password (probe with `pluck`:
   `Everything up-to-date`, exit 0). (→ `overrides/rules.md`)
6. **Decision: codename form.** The roster header says `OF<oo>SS<ss>`, the
   edition and the entry points say `S<NNN>` — took `OF01SS01` (office 1:
   `ledger-history status` → 0 frozen offices; session 1). (→
   `office/flaws/log.md`)
7. **Own slip.** A pre-commit check only echoed "mismatch — do not commit"
   (the gate record stores `tree=<sha>`, the check expected a bare hash) and
   the commit ran. Verified afterwards that the committed tree equals the
   gated tree; the replacement check exits non-zero and blocks.
8. **Phase 1 side effect.** `ledger-sync status` rewrote the tracked
   `core.lock` on its first run here; committed as `ed8077d`. (→
   `office/flaws/log.md`)
9. **Pre-push scan false positive.** The first version of the session report
   quoted the token-prefix search pattern; the pre-push credential scan
   (protocol pitfall 40) stopped the commit and it was reworded. Never write
   those prefixes into tracked files, not even as documentation.

### Agent Discovery (Step 7, filled 2026-12-23 from the tree at `ee1ac07`)

Evidence: `git ls-files` (111 tracked files — 76 under `.context_ledger/core/`,
27 under `.context_ledger/memory/`, 3 project files), `find` over the repo for
manifests, lockfiles, docs and CI, `git log --oneline -20`.

**Tech Stack**

- **Framework:** N/A — no manifest of any kind is tracked (no `package.json`,
  `requirements.txt`, `go.mod`, `Cargo.toml`).
- **Language:** N/A — no source files; the tracked non-ledger files are two
  Markdown entry points and one JSON hooks file.
- **Database + ORM/Driver:** N/A — no schema, migrations or connection code.
- **Authentication:** N/A — no auth library and no environment variables.
- **Media/Storage:** N/A — no upload routes or storage SDKs.
- **Styling:** N/A — no CSS, Tailwind or PostCSS configuration.
- **State management:** N/A — no frontend.
- **Package manager:** none yet — no lockfile (npm 11.21.3, bun and pip are
  on the sandbox PATH).
- **Deployment target:** N/A — no Dockerfile, fly/vercel configuration, CI
  workflow or build scripts.

**Project Structure**

- **App entry / shell:** N/A — no application.
- **API / backend routes:** N/A.
- **Frontend components:** N/A.
- **Shared libraries:** N/A.
- **Database schema/migrations:** N/A.
- **UI primitives:** N/A.

**Documentation Files**

- **README:** N/A — none tracked.
- **Architecture doc:** N/A.
- **Changelog:** N/A.
- **Devlog / technical log:** N/A.
- **Prior review:** none before this session —
  `office/reviews/2026-12-23-review.md` is the first.
- **Env example:** N/A.

**Conventions Discovered**

- **Commit style:** Conventional Commits with a scope; first line ≤72
  characters, blank line, body explaining why. Every commit so far is ledger
  memory or a ledger-generated file, so they carry `chore(ledger):` (one plain
  `chore:` for `.claude/settings.json`) — no product commit exists yet, so no
  product scope is established.
- **Versioning:** N/A — no manifest, no releases.
- **Changelog rules:** N/A.
- **Theming:** N/A.
- **Testing:** N/A — no runner, no tests; `workflows/gates.conf` lists no
  commands and hybrid discovery finds none.
- **Linting/formatting:** N/A — no configuration.

**Prior Agent Context (from `.context_ledger/`)**

- **Last session:** this is the first one (2026-12-23, Amani / zgo/glm-5.4).
- **Open items:** backlog empty; parking-lot holds what needs the owner —
  what `pluck` is (`P-2026-12-23-1`), the delivery flow
  (`P-2026-12-23-2`), gate commands once there is code (`P-2026-12-23-3`).
- **Known traps:** the inefficiencies log is empty; environment traps are in
  `system/environments.md` (env vars do not persist between tool calls; the
  GitHub REST API is rate-limited; `cd` moves the harness working directory;
  no global git identity).
- **Standing decisions:** none recorded; the protocol defaults in
  `workflows/active.md` apply, plus the push override in
  `overrides/rules.md`.

**Test Accounts**

- N/A — no application, no authentication.
