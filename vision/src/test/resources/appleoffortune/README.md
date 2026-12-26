# Apple of Fortune — reference frames

Real frames from a captured LineBet **Apple of Fortune** session (Watch-only,
2026-12-25), kept as evidence and as golden fixtures for building and testing
screen recognition.

**Privacy:** the top band of each frame (status bar + account balance) is
blacked out on purpose — this is a public repo. In-game amounts (winnings,
stake) are left visible because they are game state the recognizer must read.

Frames are 360×788 (half-resolution capture, as the recorder saves them).

| File | State it captures |
|------|-------------------|
| `01_lobby.jpg` | LineBet games lobby, with the Apple of Fortune tile |
| `02_board_fresh_row1_bottom.jpg` | Fresh board scrolled to the bottom; row 1 (×1.23) active |
| `03_board_midround_scrolled.jpg` | Mid-round, board scrolled up; row 2 area active, current winnings shown |
| `04_result_win.jpg` | Win result ("Win / You won …"), full board revealed, Play again / New stake |
| `05_result_loss.jpg` | Loss result ("Better luck next time"), full board revealed |
| `06_loading_blank.jpg` | Blank/loading screen (non-gameplay) — must classify UNKNOWN |
| `07_splash_logo.jpg` | LineBet splash logo (non-gameplay) — must classify UNKNOWN |
| `08_lobby_sports.jpg` | LineBet sports lobby (non-gameplay) — must classify UNKNOWN |

Fixtures 06–08 are from a second Watch-only session (2026-12-26). They are the
**negative** cases: a real session spends roughly half its frames outside the
game (loading, splash, lobby), and the classifier must report UNKNOWN for them
rather than mistake a dark screen for a win. The guard is the jungle board
background, which only the game screens have.

## What these confirm about the game

- Board: **5 columns × 10 rows**, climbed from the bottom.
- Cash-out ladder (row 1 → 10): ×1.23, ×1.54, ×1.93, ×2.41, ×4.02, ×6.71,
  ×11.18, ×27.97, ×69.93, ×349.68.
- The board **scrolls**, showing ~8 rows at a time with the active row in view,
  so recognition must locate a row by its multiplier label, not a fixed Y.
- Minimum stake is KSh 2 (the result screen offers "Play again (2 KSH)").
- Recognition anchors: the "APPLE OF FORTUNE" title, the multiplier labels down
  the left, apple (win) vs. apple-core / mushroom tiles, "CURRENT WINNINGS",
  "TAKE WINNINGS", and the Win / "Better luck next time" result banners.
