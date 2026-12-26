# User Preferences (update in place)

How the user likes things done **on this project**. Seeded from
Pre-Flight at bootstrap; grows as sessions reveal preferences —
corrections the user gives, patterns they approve, things they state
outright. This file exists so the user never has to give the same
correction twice.

## Learning rules

1. **Record preferences, not instructions.** A preference is standing:
   it would apply to future sessions ("plain-language changelog
   entries"). An instruction is one-off ("skip the tests this once") —
   it dies with the session and does not belong here.
2. **Every bullet carries provenance** — how and when it was learned:
   `(pre-flight)`, `(stated, YYYY-MM-DD)`, `(correction, YYYY-MM-DD)`,
   `(approved pattern, YYYY-MM-DD)`. An explicit statement or correction
   outranks an inferred pattern.
3. **Current-state file.** When the user changes their mind, update the
   bullet in place and refresh its provenance — don't keep the stale
   version. History lives in the session log, not here.
4. **A session instruction beats a recorded preference for that
   session.** Follow the instruction; afterwards, if it looked like a
   standing change of mind, update this file.
5. **Committed to git — keep it professional.** Working-style facts
   only. Never personal details, never opinions about people, never
   credentials.

<!-- TEMPLATE — keep these headings; add bullets under each as learned.
Format: - <preference> — <how to apply it> (provenance, YYYY-MM-DD)
## Workflow
- <e.g., push to main directly; one logical change per commit> (pre-flight)

## Communication
- <e.g., plain-language changelog, technical detail in reports> (stated, 2026-07-11)

## Code style
- <e.g., comment the why not the what; prefer DRY helpers> (correction, 2026-07-11)

## Review depth
- <e.g., fix safe issues, flag architectural ones for approval> (pre-flight)

## Risk & approvals
- <e.g., never bump a major version without flagging it; schema changes need explicit approval> (correction, 2026-07-11)
-->

## Workflow

- Handle credentials the way the Context Ledger prescribes: a pasted PAT is a transient `GIT_TOKEN` / a gitignored `memory/secrets/` file — never a tracked file, never echoed back, rotated after the session (stated, 2026-12-23)
- Not adopted unless the user states it here: the user's other ledger (gvi-agents) records a feature-branch → PR delivery flow carried through autonomously, a direct honest critique, and "prove it doesn't break `main` before merging". pluck has no code yet and no branch workflow was stated for it, so the protocol default (push to `main` after each commit) applies (cross-project observation, 2026-12-23 — not binding)
- When delivering a build, follow the **verified delivery protocol** in `system/environments.md` (don't improvise): APK on the working branch under `downloads/` (`git add -f`, not `main`), raw URL form `https://raw.githubusercontent.com/TisoneK/pluck/<branch>/downloads/<name>.apk`, verified with `curl -sIL` (expect `HTTP 200` + `content-type: application/octet-stream`) before sending. Present that link in the reply (not only the attached file) in a **fenced code block on its own** (a copy box), never inline backticks, and tell the user to **paste it into a real browser** — clicking it inside the Claude app 404s against the `countdown` primary repo (correction, 2026-12-26)

## Communication

- Nothing recorded yet for this project.

## Code style

- Nothing recorded yet for this project.

## Review depth

- Nothing recorded yet for this project.

## Risk & approvals

- Nothing recorded yet for this project.
