# Pluck: Product Spec (v1)

*Pick one, get out. Sign-off: "peace-out".*

## 1. Purpose

A just-for-fun tool that plays ladder-style games on screen, following rules set by the owner. Android first. Apple of Fortune is the first game card. A browser version may follow.

This spec states **what** Pluck must do. The Developer agent decides how.

**Not goals:** predicting where apples are, raising stakes to recover losses, depositing, withdrawing, or running unattended for long periods.

## 2. Structure

| Part | Job |
|---|---|
| Eyes | Read the screen: game state, balance, stake, result |
| Brain | Apply rules and decide the next action |
| Hands | Perform taps and confirm they worked |
| Game card | Everything specific to one game |
| Logbook | Record rounds and sessions |

Adding a game must mean adding a card, not changing the Brain.

## 3. Game card contract

Each card provides:

- Name, and how to recognise its screen
- Reference images and tap areas
- Round flow: start, pick, reveal, cash out, end
- Available cash-out points
- Stake to use and the game's minimum stake
- What win, loss and interrupted screens look like
- Card status: draft, watch-only, or live

## 4. First card: Apple of Fortune

- 5 tiles per row; climb from the bottom.
- Stake: KSh 2 (confirm the app allows it).
- Cash-out choices: x1.23 (row 1), x1.54 (row 2), x1.93 (row 3).
- Tile choice: random (default) or a fixed column.
- Read multipliers and balance from the screen. If they differ from the card, stop.

## 5. Rules

Set before a session and locked while it runs. Starting values are suggestions.

| Rule | Start value |
|---|---|
| Stake | KSh 2, fixed |
| Cash-out point | x1.23 |
| Session loss limit | KSh 10 |
| Session profit target | KSh 4 |
| Max rounds per session | 10 |
| Daily loss limit | KSh 20 |

- Stop before any round that could take losses past a limit.
- Daily totals survive an app restart or phone reboot.
- Never touch deposit, stake-increase or bonus buttons.
- The owner withdraws the deposit by hand first. Pluck only asks for the bankroll figure and never exceeds it.

## 6. Modes

1. **Replay:** runs on saved screenshots and recordings. No live app.
2. **Watch-only:** reads the live screen and shows what it would tap.
3. **Live:** taps, within the rules.

## 7. Session flow

1. Owner picks a card, mode and rules.
2. Pluck checks permissions, screen, balance and stake.
3. It plays one round, confirming each tap before the next.
4. It logs the result and checks the rules.
5. It repeats or ends with a summary and "peace-out".

## 8. Stop conditions

Pluck stops and does not guess when:

- The stop button is pressed
- A limit or target is reached
- The screen is unknown (pop-up, login, update, deposit page)
- A tap has no visible effect in time (never tap twice blindly)
- The balance or stake doesn't match what's expected
- The connection drops, a call comes in, the screen locks or another app takes over
- The battery is critically low

After an interrupted round, it must not resume by itself. The owner checks the game history first.

## 9. Controls and screens

- **Setup:** card, mode, rules
- **Floating control:** stop, current mode, rounds, profit or loss
- **Summary:** why it stopped and the result
- **History:** past sessions

## 10. Logbook

Per round: time, card, mode, stake, tile picked, cash-out point, result, balance before and after, and errors. Logs can be exported. Screenshots of failures stay on the phone, and no passwords are captured or stored.

## 11. Before going live

- [ ] Linebet's terms checked for automation. If it's banned, stay in replay mode or use your own practice screen, since the account and balance could be frozen.
- [ ] Screen capture and tapping work on the target phone and app
- [ ] Minimum stake confirmed

## 12. Done means

- Replay: every saved screen is identified correctly.
- Watch-only: 50 rounds of screens read with no wrong decision (can use recordings, so no money is needed).
- Stop button works from every state.
- Each stop condition has been tested on purpose.
- Live: a full session at KSh 2 ends on a rule, and the log matches the app's history.

## 13. Later

- Gems & Mines and other cards
- Browser version that controls the browser directly
- Practice screen that imitates the game, for free testing
