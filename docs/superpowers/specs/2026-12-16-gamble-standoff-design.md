# Project 13: Idle Death Gamble standoff — design

## Why
The owner wants Hakari's domain closer to canon and more of a moment. Canon: the domain is a pachinko machine whose story is a train romance (*Private Pure Love Train*). The owner's version: a one-on-one standoff where nobody can act, both sit and watch the numbers spin, and the result decides the fight. **Jackpot:** the enemy knows they are almost certainly losing. **Bust:** the enemy gets an easy opening. The scary part is Hakari's jackpot buffs, never damage from the domain itself.

**Balance rule (owner):** Hakari's kit and domain are absurdly strong *only when he wins the gamble*. Realistically too overpowered, but it rides on luck. A win should feel unfair; a loss should leave him wide open.

## Goals
- Only 2 people: Hakari and one enemy.
- Both placed on one straight line, about 14 blocks apart, facing each other.
- Two tracks run the length of the line, one on each side, with trains passing both players nonstop. The trains are scenery only.
- Neither person can move, attack, use abilities or items, or take damage until the domain ends.
- Look closer to canon: a departure-board screen with the three numbers, train-romance cutaway cards on a reach, and a rules card for the enemy at the start.

## Non-goals
- No changes to the jackpot (4:11, buffs, music) or to the regular kit (Shutter Strike, Pachinko Ricochet). The regular kit is a later project.
- No freezing over raw terrain (approach C), and no block changes in the real world.

## Anti-goals
- Any damage to anyone while the domain is up.
- Trains that hurt, block or push.
- Terrain or blocks lost or changed after the domain ends.

## Approaches
- A. Temporary stage in the world. Clear a corridor inside the sphere, put the stage there, then restore every block afterwards. It reuses the barrier snapshot code, but there's terrain risk.
- **B. Temporary arena world (picked by owner).** Built on the Fantasy library (NucleoidMC, LGPL-3.0, `0.6.4+1.21`; check that it loads on 1.21.1). It's a void world opened for each domain and deleted after. It looks cleanest and doesn't touch real terrain. Return position, logout and death still need handling.
- C. Freeze in place over the terrain. Cheapest, but hills and trees cut through the line and the trains.

## Decided by the owner
- Approach B: a temporary arena world (Fantasy).
- Exactly 2 people.
- Lined up, about 14 blocks apart, facing each other.
- Trains run nonstop past both players and are scenery only.
- Nobody can do anything until the domain ends.
- Nobody takes damage during the domain.
- The jackpot stays as it is.
- Jackpot chance per domain: a coin flip, about 1 in 2.
- The whole domain glows softly white. The only things visible in it: the other person and two very fast trains, one on each side of the line, passing both players.

## The flow
1. **Cast.** The target is the lock-on target if any, else the living entity nearest the crosshair within a 45° cone, else the nearest living entity in range (18). If there's no target, the domain doesn't open, costs nothing, and the actionbar says "No one to gamble with."
2. **Setup** (during the existing 20-tick windup). The dome sphere still forms in the real world as the cast visual.
   - Then a temporary Fantasy void world opens. Hakari and the target are moved there to ±7 blocks from the arena centre, facing each other. No floor or other objects; both simply hang in the glow.
   - Original world and position, rotation and velocity are stored so both can be returned at the end.
3. **Frozen.** Both have no movement, no jumping, no gravity drift, no attacks, no item use and no abilities. Looking around is allowed. Mobs get their AI paused. All damage to either is cancelled, whatever the source.
4. **Spins.**
   - The first spin is at 1 s, then one every 4 s, **5 spins at most** (about 17–20 s with reach slowdowns).
   - It ends early on a jackpot.
   - Spins cost nothing extra: the cast already costs 100% SE. The per-spin SE/heart cost and the All In (+50% damage taken) state are removed.
5. **Spin effects become show only.**
   - Reserve Balls: shown only on the HUD reels (no objects in the arena).
   - Shutter Doors: shown only on the HUD reels (no objects in the arena).
   - Consecutive: nothing to undo, so it only counts toward its 4-in-a-row rule.
   - Colours still raise the odds. Fever stacks earned outside still count.
6. **End.**
   - Both are returned to their original world and position, then the arena world is deleted.
   - **Jackpot:** the existing jackpot starts as today. The shockwave knocks the enemy back without damage.
   - **Bust:** the existing Burnout ×2 and Exhausted apply to Hakari. The enemy is freed at the same instant.

## Look
- **Arena (owner).** Pachinko-board shader removed. Everything is a soft, even white glow (white sky, fog and light, no floor, no horizon). **Nothing else is visible in the world except the other person and the two trains.** The dome shell seen from outside in the real world turns white to match (my call).
- **Trains.** Exactly two trains, one per track, very fast. Drawn by the client at full frame rate, not server-moved display entities, so they stay smooth at high speed. Two lanes at ±4 blocks from the line, with no rails drawn. On each track a train (the existing train look, drawn client-side) loops end to end, one each way, appearing and vanishing at the corridor ends, with a passing whoosh and bell. No collision.
- **Numbers (owner).** No screen in the world. The reels show on **both players' screens, top middle**.
  - **Hakari's player** gets a gold frame with the label **"YOUR GAMBLE"** (subtitle "3 of a kind = jackpot").
  - **The enemy** gets a red frame with the label **"<caster name>'S GAMBLE"** (subtitle "If they match, <caster name> wins big"), so it's clear the roll is the caster's and not theirs.
  - The exact wording and colours are my call. The existing reel animation and the reach slowdown are kept.
- **Reach.** A short train-romance card (existing scenario names: Transit Card, Seat Struggle, Potty Emergency, Friday Night Final Train) shows on each player's HUD (not in the world) while the last number slows.
- **Rules card.** The enemy (if a player) gets a short plain-language card at the start: "You're in a gamble. Nobody can move or be hurt. If three numbers match, Hakari hits a jackpot. If not, he's left drained."

## Builder's calls (marked as mine)
- **Odds.** Retune `GambleOdds` for 5 spins with no bonus spins, to a **coin flip: about 1 in 2 domains hits the jackpot** (owner's choice; was about 4 in 5). Check it with the `GlassCannonTest` simulation.
- **Clash.** While the standoff runs, no other domain can be opened over it. Idle Death Gamble can't be opened into another domain's clash, and the actionbar says so.
- **Logout or death.** If Hakari logs out or dies, it's a bust. If the target logs out, dies or is removed, the domain ends with no penalty for Hakari. Anyone who logs back in inside a deleted arena is sent to their stored return spot, or else to world spawn.
- **Escape attempts.** Ender pearls, chorus fruit and similar are blocked while frozen. Knockback from outside is cancelled.

## Left to the builder
Exact corridor size and the display-block palette for the stage and tracks; train speed (about one pass every 2–3 s per track); screen size and font. Pure rules (target choice, line placement, freeze checks, the 5-spin limit, end resolution) go in small testable classes.
