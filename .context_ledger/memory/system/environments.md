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

---
## Claude Code cloud sandbox (Fedora-based) (last verified 2026-12-29)
- **Identify by:** `$USER` is `user`; the pluck clone lives at `/home/user/pluck`. IMPORTANT: the session's *primary* working dir is a DIFFERENT repo (`/home/user/countdown`) — pluck is a secondary clone. (Hostname is ephemeral; don't match on it.)
- **OS:** Linux kernel 6.18.x (`-fc-` = Fedora-based), bash. Chromium + Playwright preinstalled.
- **Runtimes:** git present; **JDK 21 preinstalled but NOT JDK 17** (the build targets 17); Android SDK NOT preinstalled.
- **GitHub auth:** `git push` and `gh api` work **tokenless** — the agent proxy injects credentials (no PAT, no credential helper needed; unlike the z.ai sandbox above). Remote URLs stay plain `https://github.com/...`.
- **Verified commands (build the debug APK):** install a JDK 17 — download Temurin 17 from `github.com/adoptium/temurin17-binaries` releases, extract to `/home/user/jdk17`; install the Android SDK — `commandlinetools-linux` zip from `dl.google.com` (requires allowlisting `dl.google.com` on the environment's network — user approval needed once), unzip to `/home/user/android-sdk/cmdline-tools/latest`, then `sdkmanager --licenses` + `sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"`; write `local.properties` with `sdk.dir=/home/user/android-sdk`; then from the repo root `JAVA_HOME=/home/user/jdk17 ANDROID_HOME=/home/user/android-sdk ./gradlew :app:assembleDebug --no-daemon` → BUILD SUCCESSFUL, APK at `app/build/outputs/apk/debug/app-debug.apk` (~5.9 MB, debug-signed, installable).
- **Verified delivery (how to get the APK to the user — this was the hard part, don't repeat the struggle):**
  1. **There is NO access to the user's computer.** This is a cloud sandbox; "local" means the sandbox, not their Mac. Remote Control exposed no usable folder (every folder, Desktop included, returns `not_available` / `in_the_library_folder` "not offered to cloud sessions"), so you CANNOT copy to their Desktop. Don't promise to.
  2. **GitHub Releases are blocked** here: creating/editing/deleting a release → HTTP 403 "not permitted for this session type". Don't try to deliver via a Release.
  3. **What works:** pluck is a **public** repo. Commit the APK to your **working branch** (NOT `main`) under `downloads/` — `git add -f downloads/<name>.apk` (the root `.gitignore` ignores `*.apk`, so `-f` is required) — push, then hand the user the raw URL: `https://raw.githubusercontent.com/TisoneK/pluck/<branch>/downloads/<name>.apk`. Verify it with `curl -sIL` → expect `HTTP 200` + `content-type: application/octet-stream` before sending.
  4. **THE KEY GOTCHA:** the user must open that URL in a **real browser** (paste into the address bar), NOT click it inside the Claude app. The app resolves any clicked link/path against the session's PRIMARY repo (`countdown`) and returns a misleading 404 (`main branch of countdown does not contain ...`). Never hand the user a bare build-output path like `app/build/outputs/apk/debug/app-debug.apk` — the app linkifies it to the wrong repo. `SendUserFile` cards also work in principle but the user found them hard to use; the browser-opened raw URL is what actually succeeded.
  5. Keep binaries off `main`; strip the convenience APK from the branch at close-out. Name delivered APKs `Pluck-<versionName>-vc<versionCode>-debug.apk` (user wants a version number for traceability, **no git SHA**; confirmed 2026-12-26 — this is the shipped convention, matching every file in `downloads/`).
- **Quirks:** a `cd` inside a command changes the harness working directory — prefer `git -C <absolute path>` or absolute paths; Gradle toolchain auto-download (foojay) is network-blocked, so JDK 17 must be installed manually and the build run with `JAVA_HOME` pointing at it; `./gradlew` run on JDK 17 satisfies the `jvmToolchain(17)` request with no download.
- **Simpler JDK17 + unit-test run (verified 2026-12-29, Jabari OF01SS04):** `sudo apt-get update && sudo apt-get install -y openjdk-17-jdk-headless` installs JDK17 at `/usr/lib/jvm/java-17-openjdk-amd64`; Gradle's toolchain **auto-detects** it (no `JAVA_HOME` needed for the pure modules, `:vision:test :core:test :cards:test` → green). Android SDK: `commandlinetools-linux-11076708_latest.zip` from `dl.google.com` (already in the env allowlist) → `cmdline-tools/latest`, then `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 sdkmanager --sdk_root=/home/user/android-sdk --licenses` + `sdkmanager ... "platform-tools" "platforms;android-35" "build-tools;35.0.0"`, write `local.properties` (`sdk.dir=/home/user/android-sdk`, gitignored). Then `JAVA_HOME=.../java-17-openjdk-amd64 ANDROID_HOME=/home/user/android-sdk ./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon` → green. **Maven Central occasionally 429s** (shared egress) during dependency fetch — just re-run; downloaded jars cache, so retries fill in and succeed.
