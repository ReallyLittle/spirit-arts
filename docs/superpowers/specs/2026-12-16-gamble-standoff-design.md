# Project 13: Idle Death Gamble standoff — design

## Why
The owner wants Hakari's domain closer to canon and more of a moment. Canon: the domain is a pachinko machine whose story is a train romance (*Private Pure Love Train*). The owner's version: a one-on-one standoff where nobody can act, both sit and watch the numbers spin, and the result decides the fight. **Jackpot:** the enemy knows they are almost certainly losing. **Bust:** the enemy gets an easy opening. The scary part is Hakari's jackpot buffs, never damage from the domain itself.

## Goals
- Only 2 people: Hakari and one enemy.
- Both placed on one straight line, about 14 blocks apart, facing each other.
- Two tracks run the length of the line, one on each side, with trains passing both players nonstop. The trains are scenery only.
- Neither person can move, attack, use abilities or items, or take damage until the domain ends.
- Look closer to canon: a departure-board screen with the three numbers, train-romance cutaway cards on a reach, and a rules card for the enemy at the start.

## Non-goals
- No changes to the jackpot (4:11, buffs, music) or to the regular kit (Shutter Strike, Pachinko Ricochet). The regular kit is a later project.
- No pocket dimension (approach B) and no freezing over raw terrain (approach C).

## Anti-goals
- Any damage to anyone while the domain is up.
- Trains that hurt, block or push.
- Terrain or blocks lost or changed after the domain ends.

## Approaches
- **A. Temporary stage in the world (picked by owner).** Clear a corridor inside the sphere, put the stage there, then restore every block afterwards with the existing barrier snapshot code. It works on any terrain and reuses code.
- B. Pocket dimension. Cleanest look, but much more work and risk: logout, death and return position.
- C. Freeze in place over the terrain. Cheapest, but hills and trees cut through the line and the trains.

## Decided by the owner
- Approach A.
- Exactly 2 people.
- Lined up, about 14 blocks apart, facing each other.
- Trains run nonstop past both players and are scenery only.
- Nobody can do anything until the domain ends.
- Nobody takes damage during the domain.
- The jackpot stays as it is.

## The flow
1. **Cast.** The target is the lock-on target if any, else the living entity nearest the crosshair within a 45° cone, else the nearest living entity in range (18). If there's no target, the domain doesn't open, costs nothing, and the actionbar says "No one to gamble with."
2. **Setup** (during the existing 20-tick windup).
   - The line runs from Hakari's spot towards the target, flattened to horizontal and centred on the dome centre.
   - A corridor about 9 wide × 6 tall × 34 long along the line is cleared to air and snapshotted. The stage floor is a strip of display blocks.
   - Hakari and the target are placed at ±7 blocks from the centre, facing each other.
   - Original positions are stored so both can be returned at the end.
3. **Frozen.** Both have no movement, no jumping, no gravity drift, no attacks, no item use and no abilities. Looking around is allowed. Mobs get their AI paused. All damage to either is cancelled, whatever the source.
4. **Spins.**
   - The first spin is at 1 s, then one every 4 s, **5 spins at most** (about 17–20 s with reach slowdowns).
   - It ends early on a jackpot.
   - Spins cost nothing extra: the cast already costs 100% SE. The per-spin SE/heart cost and the All In (+50% damage taken) state are removed.
5. **Spin effects become show only.**
   - Reserve Balls: steel balls pour past.
   - Shutter Doors: train doors slam shut beside the enemy, with no damage and no root.
   - Consecutive: nothing to undo, so it only counts toward its 4-in-a-row rule.
   - Colours still raise the odds. Fever stacks earned outside still count.
6. **End.**
   - Corridor restored, display entities removed, both returned to their original positions.
   - **Jackpot:** the existing jackpot starts as today. The shockwave knocks the enemy back without damage.
   - **Bust:** the existing Burnout ×2 and Exhausted apply to Hakari. The enemy is freed at the same instant.

## Look
- **Backdrop.** The pachinko-board shader (pins, falling balls, neon, bulbs, carpet) is replaced by a dark interior, with the sphere edge barely visible.
- **Trains.** Two tracks at ±4 blocks from the line. On each track a train (existing block-display `TrainModel`) loops end to end, one each way, appearing and vanishing at the corridor ends, with a passing whoosh and bell. No collision.
- **Screen.** A large departure-board screen at one end of the line, side-on so both players see it, shows the three numbers and the colour. It replaces the floating text board. The HUD reels stay.
- **Reach.** A short train-romance card (existing scenario names: Transit Card, Seat Struggle, Potty Emergency, Friday Night Final Train) shows on both screens while the last number slows.
- **Rules card.** The enemy (if a player) gets a short plain-language card at the start: "You're in a gamble. Nobody can move or be hurt. If three numbers match, Hakari hits a jackpot. If not, he's left drained."

## Builder's calls (marked as mine)
- **Odds.** Retune `GambleOdds` so the chance of a jackpot per domain stays about where it is today (about 4 in 5) with only 5 spins and no bonus spins. Check it with the `GlassCannonTest` simulation.
- **Clash.** While the standoff runs, no other domain can be opened over it. Idle Death Gamble can't be opened into another domain's clash, and the actionbar says so.
- **Logout or death.** If Hakari logs out or dies, it's a bust. If the target logs out, dies or is removed, the domain ends with no penalty for Hakari. The snapshot restore also runs on server stop (existing SnapshotStore).
- **Escape attempts.** Ender pearls, chorus fruit and similar are blocked while frozen. Knockback from outside is cancelled.

## Left to the builder
Exact corridor size and the display-block palette for the stage and tracks; train speed (about one pass every 2–3 s per track); screen size and font. Pure rules (target choice, line placement, freeze checks, the 5-spin limit, end resolution) go in small testable classes.
