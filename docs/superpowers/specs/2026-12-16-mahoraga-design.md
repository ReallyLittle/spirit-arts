# Project 8: Mahoraga's Wheel (design)

## Why
The owner wants Mahoraga as a technique of its own, built around **the wheel and adaptation**, which are "very important". In canon, Sukuna puts Mahoraga's wheel over his own head to adapt without summoning it. The owner also plays single player, so the technique should be **useful in everyday play, not only in combat**. Balance philosophy (owner, 2026-12-16): every technique is very powerful, so no single one is too powerful.

## Goals
- An eight-handled wheel floats above your head. **Each time it adapts, it visibly turns one handle (45°)** with a heavy clunk. That turn is the key visual.
- You adapt to whatever hurts you or holds you down, in the world and in fights. Fully adapted, it can't hurt you, and some things can be broken through.
- An adaptation list shows everything the wheel has been working on.
- Dying resets your adaptations (canon). A crafted item locks one chosen adaptation so it survives death (owner chose option A, crafted).

## Non-goals and anti-goals
- No body animations, poses or dances; the wheel's turn is a model rotation only.
- No summoned Mahoraga (owner picked Full Manifestation for the big slot). No Megumi domain.
- Adapting must never be instant without effort. You earn it by exposure, or by spending SE to force it.

## Approaches
1. **A 3D wheel model drawn above the head (chosen).** It is generated like the Straw Doll (`tools/art/wheel_model.py`), drawn by a player feature renderer, and its angle is synced to every client.
2. A floating entity that follows the player. Rejected: it lags behind and needs its own tracking.
3. A flat texture on the HUD. Rejected: others can't see it, and it doesn't turn in 3D.

## Adaptation rules (pure, tested: `adapt/AdaptationRules.java`)
- **Phenomenon key:** what you're adapting to.
  - Vanilla damage → its damage type, with groups. `in_fire`, `on_fire`, `lava` and `hot_floor` count as **fire**. Mob melee is keyed by the attacker's entity type ("zombie hits"). Arrows are **arrow**. Explosions are **explosion**. `drown`, `fall`, `freeze`, `starve`, `cactus`, `sweet_berry_bush` and `wither` are their own keys.
  - Harmful status effects → the effect id (poison, wither, slowness, mining fatigue, darkness, blindness, hunger, weakness, levitation, plus the mod's Overloaded, Disarmed, Stunned and Cursed).
  - Spirit Arts abilities → the ability id (Red, Hollow Purple, Hammer Flick, Resonance and so on).
  - **Infinity** stopping your attack is its own key, `spiritarts:infinity`.
- **Exposure:** a key is active while it has affected you within the last 5 s.
- **Turning:**
  - The wheel works on one key at a time: the active key that most recently affected you (canon: one adaptation at a time).
  - Every **6 s** of continued exposure turns the wheel **one notch**.
  - **4 notches = fully adapted**, so 24 s of exposure in total.
  - Progress on a key is kept when the wheel switches to another.
- **Effect per notch on that key:**
  - Notch 1: −25 % damage. Notch 2: −50 %. Notch 3: −75 %.
  - Fully adapted: **immune**. Its damage is cancelled and its status effect can't be applied or is removed.
  - Plus these everyday or counter perks:

| Adapted to | You get |
|---|---|
| drowning | air never runs out |
| fire | fire never burns you; lava doesn't hurt (swim in lava) |
| fall | no fall damage |
| freeze | powder snow doesn't freeze you |
| darkness / blindness | immune, and night vision while in darkness (light level < 4) |
| mining fatigue | immune |
| **infinity** | your melee and projectiles get through an Infinity user's Infinity (a new pierce rule in `InfinityField`) |
| Overloaded (Sensory Void) | you can move and act inside Sensory Void |

- **The list:** the 8 most recent keys with their notch count; locked ones are pinned on top.
- **Death:** every adaptation is cleared except the locked ones.

## The wheel (visual)
- A golden, eight-handled dharma wheel about 0.9 blocks across. It floats 0.55 blocks above the head, upright, facing the way the player faces.
- On each notch it eases 45° over 10 ticks, plays a clunk (a vanilla sound, pitched low), and gives a short shimmer.
- The angle (total notches turned) syncs to everyone in tracking range. While a key is being adapted, a faint glow pulses on the handle that will turn next.
- Hidden in first person. Shown on the F5 view and to everyone else.

## The list screen
- Opened with a new key, **Adaptations** (default `J`). The wheel icon sits on the HUD only when this technique is active.
- Each row: the key's name in plain words ("Lava and fire", "Zombie hits", "Infinity"), 4 notch pips, and a lock icon if it is locked. Vanilla-style.

## The lock item: **Wheel Seal**
- Crafted: 4 gold ingots in the corners, 4 amethyst shards on the sides, 1 echo shard in the centre.
- Use it: the Adaptations screen opens in lock mode. Click a **fully adapted** key to lock it forever; one seal is used up. Locked keys survive death.
- Only Mahoraga's Wheel users can use it.

## Abilities

| Slot | Ability | What it does | Starting numbers |
|---|---|---|---|
| 1 | **Force a Turn** | The wheel turns one notch right now on the key that most recently affected you (within 10 s). Nothing recent: fails, nothing spent. | 120 SE, 15 s cd |
| 2 | **Mahoraga's Strength** | 30 s of Haste III and Strength II, plus +1 block reach. For mining, building and fights. | 150 SE, 60 s cd |
| 3 | **Sword of Extermination** | A wide slash in a 4-block, 120° arc in front of you: 10 damage, ×2 against undead (the blade is positive energy). If `abilitiesBreakBlocks` is on, it fells logs, leaves and plants in the arc. | 140 SE, 8 s cd |
| ult | **Full Manifestation** | 30 s: the wheel turns every 1.5 s instead of 6 s, and you take 40 % less damage from everything. Afterwards the usual burnout. | 80 % of max SE (UltimateCost), backlash as with domes |

## Text, art, sound
- Plain-language descriptions with `{placeholders}`, as with every ability. The technique text explains adaptation, the list, the Wheel Seal and death.
- Icons from `ArtGenerator` (technique, 3 abilities, ultimate, Wheel Seal item).
- The wheel model is generated by a script. Sounds are vanilla with pitch shifts, swappable later.

## Calls Claude made (owner can veto)
- The name "Mahoraga's Wheel" for the technique, and "Wheel Seal" for the item.
- All numbers above (timings, costs, recipe).
- No Simple Domain counter.

## Testing
- `AdaptationRules` unit tests: key grouping, turning every 6 s only while exposed, one key at a time, per-notch reduction, the immune and perk table, list order, death keeping only locked keys.
- Recipe JSON loads. `./gradlew test build` passes and the game boots cleanly, then the owner plays.
- Vault: a new technique note, Owner Decisions, Roadmap and Testing.
