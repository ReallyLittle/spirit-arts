# Straw Doll — Design (Project 6)

Third technique: Nobara Kugisaki's Straw Doll Technique, from the owner's idea (2026-12-15). Follows the show where it
can; the doll screen is the owner's own design.

## Intent
Resonance should be a real moment, not a button press: you physically choose where the nail goes on the doll, and the
enemy, wherever they are, pays in that spot. Cost and risk: you're frozen while choosing, you need a piece of the enemy
first, and your off hand belongs to the doll forever.

## Goals / non-goals
- Goals: the doll screen; linking through a piece of the enemy; body-part effects; a permanent off-hand drawback.
- Non-goals: Hairpin (owner: not needed); a hammer item; a domain (Nobara has none in the show).
- Anti-goals: a Resonance that works on someone you never tagged; a doll screen that freezes the game for others.

## Approaches decided by the owner
- Target = **a piece of the enemy** (option A): a nail hit drops their Blood-Stained Nail; pinned on the doll it links
  them at any distance. (Rejected: crosshair target, last-hit target.)
- Ultimate = **Mass Resonance** (option A), an ultimate *ability*, not a dome. (Rejected: invented domain, no ultimate.)
- Drawback = **the Straw Doll always sits in the off hand**, whether used or not.

## Items
- **Nail**: crafted, 1 iron ingot → 8 nails; the awakening gives 32.
- **Straw Doll**: given on choosing the technique; lives locked in the off-hand slot.
- **Blood-Stained Nail** ("<name>'s Blood"): dropped when Hammer Flick hits a player or mob; stays fresh 3 min (shown on
  the item), then turns into a plain rusty nail.

## Abilities (2) + ultimate
1. **Hammer Flick** — with a Nail in the main hand: throw a nail and hammer it in flight. 4 damage, 30 SE, 1.5 s
   cooldown, uses 1 nail. A hit drops that enemy's Blood-Stained Nail at the caster's feet.
2. **Resonance** — nail in the main hand, a pinned piece on the doll (pin by using a Blood-Stained Nail, or drag it onto
   the doll in the screen; a new piece replaces the old). Use it:
   - Your movement stops, the screen dims, the doll pops up large in front of you (vanilla-styled pixel art).
   - Hover highlights a section; click one. **4 s** to choose or the chance is lost (SE refunded, no cooldown).
   - You're frozen and open to attack while choosing; other players' games never pause.
   - 80 SE, 12 s cooldown, uses 1 nail. Damage goes through armour (magic).

   | Part | Effect on the linked enemy |
   |---|---|
   | Head | 6 damage, Blindness 3 s, Nausea 5 s |
   | Torso | 9 damage, drains 25% of their SE |
   | Either arm | 4 damage, **Disarmed** 4 s: can't attack or use items |
   | Either leg | 4 damage, **Stunned** 3 s: can't move or jump |

3. **Mass Resonance** (ultimate) — every fresh Blood-Stained Nail in your inventory resonates at once: one pick on the
   doll screen hits every linked enemy, all consumed. Costs 80% of max SE (Backlash as domes), then Burnout. Alert
   "NAME RESONATES" for every player.

## The off-hand lock (technique drawback)
- The Straw Doll can't be moved out of the off-hand slot, swapped (F), dropped (Q) or dropped on death; it comes back on
  respawn. So: no shield, no totem of undying, no off-hand torch.
- The picker states it plainly before you choose ("Your off hand always holds the Straw Doll").
- Framework change: techniques get an optional `drawbacks` list in data; this is the first one.
- The planned vow **Severed Arm** is hidden for Straw Doll players (it would be a free reward).

## Being linked
- The linked enemy gets a visible **Cursed** status icon (a straw doll) while a fresh piece of them exists, so they
  know to hunt the caster.

## Framework changes
- A technique's `ultimate` can be a dome **or** an ultimate ability (new: `ultimate_ability`).
- Optional `drawbacks` on techniques.
- New effects: Disarmed, Stunned, Cursed.

## My calls (owner may override)
All numbers above; 3 min freshness; 4 s choose window; crafting recipe; 32 starting nails; Mass Resonance = dome-like
cost + Burnout; arms and legs grouped (left/right same effect); Cursed icon warns the target.

## Left to the builder
Doll sprite art and section hitboxes, particle/sound choices, exact HUD hint for "piece pinned", item models.
