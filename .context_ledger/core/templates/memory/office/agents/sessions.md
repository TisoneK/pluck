# Agent Sessions (append-only within the current office)

One entry per agent session in the **current office**, newest at the bottom.
Never edit or delete past entries — append corrections instead. This is not
append-only *forever*: when the office reaches `office_size` sessions (or a
milestone), `ledger-history close` freezes this whole office verbatim into
`.context_ledger/history/office-<NNN>/` (roster, registry, notes, logs —
nothing trimmed), writes the permanent accomplishments record
`.context_ledger/history/office-<NNN>.md`, and opens a fresh empty office
here. Closed offices in `history/` and `archive/` are never read at session
start. Before closing, note which open threads still matter — they are
re-seeded into the new office explicitly, and nothing else carries over.

<!-- TEMPLATE — copy below the last entry and FILL IN every placeholder:
---
## YYYY-MM-DD — Session N
- **Agent:** <name> | **Model:** <model id> | **Platform:** <machine/sandbox + OS> | **Role:** <engineer, or overlay from .context_ledger/core/roles/> | **Core:** <version from .context_ledger/core/VERSION>
- **Task:** <what this session set out to do>
- **Commits:** <count> (<first-sha>..<last-sha>)
- **Outcome:** <done / partial / blocked — one line>
- **Open items:** <pointers into tasks/backlog.md (actionable) or tasks/parking-lot.md (findings/questions), or "none">
- **Notes:** .context_ledger/memory/office/sessions/<date>-<N>/notes.md  (or "none")
- **Report:** .context_ledger/memory/office/reviews/YYYY-MM-DD-review.md
-->

## 2026-12-26 — UI polish: clean Games list + redesigned setup
- vc40/0.5.25: Games list card is now logo + name + status (was verbose tiles/rows/cash-out numbers). Added CardBinding.iconRes; Apple of Fortune gets an apple mark (placeholder). Detail/mode/settings stay on the game screen.
- vc41/0.5.26: redesigned the game setup screen — hero (logo+name+status), "How it runs" mode selector with a plain-language hint per mode, "Your plan" as two tiles (stake, cash-out), rest behind Game settings. Removed the all-caps labels, the specs dump and the six-row rules table.
- Context: owner's device blocks accessibility via work policy, so Live taps can't be verified on it; Watch + Show tap targets validates aim without accessibility.

## 2026-12-26 — brand palettes + Settings redesign (vc44/0.5.29)
- Appearance: 4 switchable brand palettes (Green default, Berry, Indigo, Teal), each a full M3 theme overlay (shared neutrals, distinct accent, light+dark). Applied per-activity via new ThemedActivity base; Settings picker recreates UI to apply live.
- Settings: grouped cards + per-row leading icons + section headers; trimmed wording to self-explanatory titles; folded entire-session choice into "What to record: Gameplay/Everything"; kept autosave/location/retention/clear.
- Removed the "LIVE" chip on the game list card; tightened Setup spacing (compact by default).
- Earlier this turn also shipped: vc40 clean game card, vc41 setup redesign, vc42 status-bar inset + cash-out label, vc43 recording controls/autosave.
- Still pending: build the Replay feature (reuse the autosaved recording).

## 2026-12-26 — Replay feature (vc45/0.5.30)
- Replay (spec §6): new ReplayActivity runs the real PluckEngine in Mode.REPLAY over ReplayScreenReader + RecognizingEyes with NoOpHands — no capture, no taps, no money.
- Steps a saved Watch recording's frames at a watchable pace; shows each frame, the Eyes' screen-state read, and the Brain's would-be decision (start/pick/cash-out/wait/stop); pause/resume + frame counter; ends cleanly when frames run out.
- confirmReads=1 / minConfidence=0 so each deduped frame yields one decision.
- Setup → Replay now opens the latest recording, or a chooser when several exist; nudges to Watch first if none.
- Pending: owner to run LIVE taps on a non-managed device, then build + merge to main (first merge for this branch; confirm PR vs direct).

## 2026-12-26 — teal default + light/dark + setup LIVE removal (vc46/0.5.31)
- Teal is now the base palette (md_* = teal, light + dark); Green is a selectable overlay (Theme.Pluck.Green). Default themeChoice = teal; bubble + all screens open teal.
- Appearance: added Light/Dark/System control, applied process-wide via AppCompatDelegate in PluckApplication (default follow-system) and live on change. Fixes "no light page".
- Removed the status ("Live") chip from the Setup hero (the list card chip was already gone in vc44).
