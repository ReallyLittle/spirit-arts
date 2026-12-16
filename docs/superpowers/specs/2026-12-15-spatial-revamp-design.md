# Project 7 — Spatial Manipulation revamp (design)

## Why
Spatial Manipulation is modelled on Gojo (never named in game). The owner said it "doesn't really feel like Gojo, and because it doesn't feel like Gojo it must be weak". Gojo is the strongest sorcerer in the show by a long way, so anything short of great undercuts him. Research: vault `Reference/Gojo Reference.md`.

## Goals
- It feels like Gojo: Infinity is always on, Blue pulls, Red blasts, Hollow Purple erases, and the domain is overwhelming.
- It is the strongest technique in the mod by a clear margin.
- **It has a real price that comes from canon (owner chose option A): Strain.** Heavy use wears out your brain. When Strain fills up, Infinity drops and the technique stops working for a while. That is the opening others can punish.

## Non-goals
- No Domain Amplification (owner said no).
- No 200% Purple incantation, no Inverted Spear item, no Mahoraga (Project 8) and no sealing item. These can come later.
- No new libraries.

## Anti-goals
- **The player must never be invincible.** Infinity always has a way through.
- Gojo is never named in the game's text.

## Approaches considered
1. **Rework the existing abilities in place (chosen).** Keep the data-driven ability, dome and HUD systems and change the behaviours and data. This is the cheapest path and reuses everything that already works.
2. Make a new technique next to the old one. Rejected: it duplicates code and leaves a weak "Gojo" in the picker.
3. A full player-animation and particle overhaul (GeckoLib, PlayerAnimator). Rejected for now: it costs too many tokens. Veil particles may be added later.

## The kit
Technique `spatial_manipulation`: three ability slots plus the domain. New branch `project-7-spatial-revamp` off `project-6-straw-doll`.

| Slot | Ability | Behaviour | Starting numbers (data, tune later) |
|---|---|---|---|
| passive | **Six Eyes** | This technique's abilities cost less SE (shown in the description; the numbers below already include it). The domain is not reduced. | — |
| passive | **Infinity** (replaces the Infinity Barrier toggle) | Always on while you have this technique, have SE, and aren't Strained. It slows projectiles to a stop and keeps attackers just out of reach, like today's barrier. Each hit it stops costs SE: `8 + 2 × damage`. | field 5, core 1.1, mob 3.5 (as today) |
| 1 | **Blue** (was Attract) | The gravity orb, stronger. Sneak and use it to throw the orb and pull yourself toward it: a fast dash of up to 16 blocks. | 110 SE, 10 s cd, pull 11, crush 3.5, implode 10; dash 60 SE |
| 2 | **Red** (was Repulse) | An aimed blast instead of a ring. A fast red shot flies up to 24 blocks and bursts on the first hit: big knockback and damage in a radius of 3. It still flings projectiles and breaks fragile blocks. | 90 SE, 8 s cd, 9 dmg, strength 3.5 |
| 3 | **Hollow Purple** (new) | Hold for 1.5 s while Blue and Red orbs merge in front of you (you are slowed and can be interrupted by any hit). Then a purple sphere travels 48 blocks in a straight line, about 3 blocks wide, erasing blocks (if `abilitiesBreakBlocks`; never bedrock or block entities) and dealing very heavy damage to everything it touches. | 300 SE, 40 s cd, 28 dmg |
| ult | **Sensory Void** (stronger) | Same dome, cost and 30 s maximum as now. Changes: refinement 1.6, so it wins most clashes. The freeze lingers longer: 1 s per 1.5 s spent inside, up to 20 s. Its burnout is half the usual length (in canon his healing repairs the burnt-out technique). | 80% SE, refinement 1.6, linger 400 max, divisor 1.5 |

Names: the abilities take their canon names Blue, Red and Hollow Purple. Those are technique names, not the character's name (Claude's call; the owner can veto). The technique and the domain keep their current names.

## Strain (the price)
- A meter from 0 to 100, shown next to the SE bar only for this technique, in purple. The HUD rules stay: pixels, no text.
- Gains: Blue +10, Blue dash +6, Red +10, Hollow Purple +45, domain cast +60, each Infinity stop +2.
- Decay: −2 per second, starting 3 s after the last gain.
- **At 100 you become Strained for 15 s:** Infinity is off, every ability of this technique is locked, you get Slowness I, and a cracking sound and purple haze play. Afterwards Strain resets to 40.
- So you can fire Purple twice in a row, or cast the domain and one Purple, before you crack.
- Pure rules go in `ability/spatial/StrainRules.java` and are unit-tested.

## Ways through Infinity
Unit-tested in `InfinityRules.java`:
1. **SE runs dry:** when a stop would cost more than you have, the hit lands.
2. **Strained:** Infinity is off.
3. **The attacker has Simple Domain up:** their melee and arrows land.
4. **An enemy domain's sure-hit:** inside someone else's dome, its sure-hit damage and effects ignore Infinity.
5. Lava, fire, fall, drowning, starvation, `/kill` and the void are never blocked. Infinity stops attacks, not the world.

## Text
Every ability gets an in-game description with `{placeholders}` from data, as usual: Six Eyes, Infinity, its counters (so fighters know how to beat it) and Strain. Plain language.

## Art and sound
- New icons for Blue, Red, Hollow Purple, Six Eyes and Strain from `ArtGenerator`.
- Red shot and Purple sphere: vanilla-style particle trails (dust in red or purple, end rods). Purple leaves a trench.
- Sounds: reuse vanilla sounds with pitch shifts. Custom sounds can come later.

## Left to the builder
- Exact HUD placement of the Strain bar.
- The renderer for the Red and Purple projectiles (a flying item entity or particles only).
- Balance numbers can be tuned after the owner plays it.

## Testing
- Unit tests for `StrainRules`, `InfinityRules`, Purple's line and width, and Red's aim.
- `./gradlew test build` passes and the game boots cleanly. Then the owner plays it.
- Update the vault notes: Spatial Manipulation, Owner Decisions, Roadmap, Testing.
