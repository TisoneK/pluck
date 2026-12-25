# Pluck

*Pick one, get out. Sign-off: "peace-out".*

A just-for-fun tool that plays ladder-style games on screen, following rules
set by the owner. **Android first.** Apple of Fortune is the first game card.

This repository implements the [product spec](docs/spec.md) (v1). The spec says
*what* Pluck must do; the code decides *how*.

> **Responsible-use note.** Pluck is built around hard stops: fixed stake, loss
> limits, a profit target, a round cap and a daily loss limit, all locked once a
> session starts (spec §5). It never predicts outcomes, never chases losses and
> never touches deposit, stake-increase or bonus buttons. Before any live use,
> check the game operator's terms on automation (spec §11); if automation is
> disallowed, stay in Replay or a practice screen.

## Structure

The architecture mirrors the spec's parts (§2). **Adding a game means adding a
card, not changing the Brain.**

| Module | Spec part | What it holds |
|---|---|---|
| `:core` | Brain + contracts | Pure-Kotlin rules engine (`Brain`), domain model (`Money`, `Rules`, `GameState`, `Decision`…), and the `GameCard` / `Logbook` contracts. No Android. |
| `:cards` | Game cards | Rule-level game definitions. `AppleOfFortuneCard` is the first (spec §4). Pure Kotlin. |
| `:app` | Eyes, Hands, Logbook, UI | Android app: screen reading (MediaProjection / Replay), taps (AccessibilityService), the session engine, Room-backed logbook, and the Setup / History / Summary / floating-control screens. |

```
core/   com.pluck.core.{model,brain,card,logbook}
cards/  com.pluck.cards.appleoffortune
app/    com.pluck.app.{eyes,hands,card,engine,logbook,ui}
```

Keeping the Brain in a pure module is what lets Watch-only and Replay decisions
be unit-tested with no device and no money (spec §12).

## Modes (spec §6)

1. **Replay** — runs on saved screenshots/recordings. No live app, no taps.
2. **Watch-only** — reads the live screen and shows what it *would* tap.
3. **Live** — taps, within the rules. Requires a `LIVE`-status card (spec §11).

## Building

Requires the **Android SDK** (set `sdk.dir` in `local.properties`, or open in
Android Studio). JDK 17+.

```bash
# Logic tests (Brain, limits, money, cards):
./gradlew :core:test :cards:test

# Debug APK:
./gradlew :app:assembleDebug
```

The `:core` and `:cards` modules are plain Kotlin/JVM and have no Android
dependency; their tests were authored and verified against JDK 21.

## Status

Project scaffold. The Brain, domain model, limit rules and the Apple of Fortune
card definition are implemented and unit-tested. The Android layer (screen
recognition, tap coordinates, engine wiring to the UI) is stubbed with clear
`TODO`s marking the spec §11 bring-up work (screen capture + tapping on the
target phone).

## Engineering protocol

This repo runs the [`.context_ledger/`](.context_ledger/kickoff.md) protocol
(persistent agent memory + a vendored workflow). Start a session by reading
`.context_ledger/kickoff.md`.
