# Project 9: Learn by playing (design, owner approved 2026-12-16)

## Why
The owner: the info pages are so long that players get bored. "I really want to hook the user into playing, especially if this is a multiplayer type mod." The owner picked **learn by playing, with the short lines** (not screens-only, not a guided first fight).

## Approaches
- **A. Learn by playing (chosen):** short screens, first-time hint popups, advancement goals.
- B. Better screens only: still reading before playing.
- C. A guided first fight: very hooking once, heavy per technique, stale on replay.

## Design
1. **Short screens.** The technique screen and the picker show each technique's one-line **hook** (`technique.<id>.summary`, `dome.<id>.summary`, `screen.spiritarts.basics_hook`), then for each entry its name, cost line and one-line summary. A **More/Less** button at the window's top right, or holding **Shift**, shows the full text with every number. A missing summary falls back to the full text.
2. **First-time hints.** A vanilla `SystemToast` (top right), shown once per player, ever, and saved on `SpiritData` (`hints_seen`). Key names are live keybind text. Hints:
   - **Basics:** start, Soul Strike, first Burnout.
   - **Spatial:** first frozen projectile, Strain ≥ 50, Strained.
   - **Mahoraga:** first wheel turn, first full adaptation.
   - **Hakari:** first own domain cast, first Fever stack.
   - **Straw Doll:** first blood nail.
3. **Goals.** A custom criterion `spiritarts:goal` with a `goal` id, and advancements under `awakened` in the Spirit Arts tab. Vanilla announces them in chat.

| Line | Goals |
|---|---|
| Basics | `soul_strike`, `expansion` (first domain or ultimate) |
| Spatial | `not_one_step_closer` (freeze 10 projectiles, counter saved in `goal_counts`), `return_to_sender` (Red flings back), `erased` (Purple hits something) |
| Mahoraga | `the_wheel_turns`, `lava_swimmer` (in lava, adapted to fire), `pierce_the_infinite` (your hit lands through Infinity), `full_mastery` |
| Hakari | `fever_pitch` (5 Fever stacks), `goes_bust`, `jackpot` |
| Straw Doll | `first_blood`, `long_distance_curse` (Resonance ≥ 50 blocks away), `mass_resonance` (3+ targets) |

## Claude's calls
- The More toggle; popups rather than chat; hints never repeat; the goal names.
- The cost line stays as short text rather than icons.

## Testing
- Pure `GuideRules` (counter thresholds, the seen set) are unit-tested.
- `BundledAdvancementsTest`: every goal JSON names a known goal id, and every lang key exists.
- Build passes, the game boots, then the owner plays.
