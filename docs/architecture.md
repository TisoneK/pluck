# Pluck architecture

How the code maps to the spec's five parts (spec §2), and the rule that shapes
it: **adding a game means adding a card, not changing the Brain.**

## Modules

```
:core   pure Kotlin/JVM — no Android
:cards  pure Kotlin/JVM — depends on :core
:app    Android — depends on :core and :cards
```

Only `:app` knows about pixels, taps, databases and screens. Everything that
decides *what to do* is Android-free, so it can be replayed and unit-tested with
no device and no money (spec §12), and reused by a future browser version
(spec §13).

## The five parts

### Brain — `:core` `com.pluck.core.brain`

`Brain.decide(state, session, rules, card, signals)` is a **pure function**: it
takes what the Eyes read (`GameState`), the running totals (`SessionView`), the
locked `Rules` and the `GameCard`, and returns one `Decision`
(`StartRound`, `PickTile`, `CashOut`, `Wait`, `Stop`). It never does I/O.

- `LimitGuard` applies the §5 limits *worst-case*: it stops before a round whose
  loss would breach a session or daily limit, and on the profit target or round
  cap.
- `SessionTracker` accumulates round results into the totals the guard reads;
  daily totals are seeded from the logbook so they survive restarts (spec §5).

### Eyes — `:app` `com.pluck.app.eyes`

Two halves:

- `ScreenReader` **captures** a `Frame` — `MediaProjectionScreenReader` live, or
  `ReplayScreenReader` from saved files (spec §6).
- `ScreenRecognizer` **interprets** a `Frame` into a `GameState`. One per card.
  When the screen is not understood it returns `UNKNOWN`, which makes the Brain
  stop rather than guess (spec §8).

### Hands — `:app` `com.pluck.app.hands`

`Hands.tap(tap)` dispatches a tap. `AccessibilityHands` uses
`PluckAccessibilityService` (gesture dispatch) for Live; `NoOpHands` never taps,
for Watch-only and Replay. The **engine** confirms each tap had a visible effect
before the next — never tap twice blindly (spec §8).

### Game card — `:core` contract + `:cards` data + `:app` binding

- `:core` `GameCard` is the rule-level contract: layout, stakes, cash-out points,
  and `verify()` (does the screen still match the card? spec §4).
- `:cards` `AppleOfFortuneCard` supplies those values (spec §4).
- `:app` `CardBinding` couples the card with its `ScreenRecognizer` and
  `TapPlan` (the Android-specific recognition and coordinates). New games are
  registered in `CardRegistry`.

### Logbook — `:core` contract + `:app` Room

`:core` `Logbook` records rounds and sessions (spec §10). `:app` `RoomLogbook`
persists them (daily totals survive restart, spec §5); `InMemoryLogbook` backs
Replay and tests. No passwords are stored; failure screenshots stay on the phone.

## Session loop — `:app` `PluckEngine`

Implements spec §7 and enforces §8:

1. Start the session, seed daily totals from the logbook.
2. Loop: capture → recognize → `Brain.decide` → act (tap in Live; show in
   Watch-only) → confirm effect → record a resolved round → check rules.
3. End on any `Decision.Stop`, writing the stop reason to the logbook and the
   summary.

The engine refuses to run a non-`LIVE` card in Live mode (spec §6, §11). Mode
changes *what the Hands may do*; the Brain decides identically in every mode.

## What is stubbed

The decision/rules core is implemented and tested. Still to do (spec §11
bring-up, needs the target phone):

- `MediaProjectionScreenReader` frame capture.
- `AppleOfFortuneRecognizer` template matching + OCR of balance/stake/multipliers.
- `AppleOfFortuneTapPlan` real coordinates from the card's tap areas.
- `PluckEngine.act` tap-effect confirmation (poll until the screen changes or
  time out → `TAP_NO_EFFECT`).
- `FloatingControlService` launching the engine from the chosen Setup config.
