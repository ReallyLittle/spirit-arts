# Straw Doll: hammer, offhand swap and real nails (design)

Project 12, branch `project-12-hammer-and-nails` (on `project-11-black-flash`). Approved by the owner: "Everything here looks good."

## Why
The owner likes the 3D doll, but "things like the nails just don't seem very high quality". Today the nail is a thick flat sprite that looks like a key. It's flat in the hand, a camera-facing snowball sprite in flight, and it vanishes on hit. There is no hammer, even though the canon move is *Hammer Flick*.

## The owner's idea
- A Straw Doll user's offhand holds **only the hammer or the doll**. One key swaps them, "like the elytra/chestplate swap mods". The item that isn't out is stashed out of sight.
- **Hammer out, nails in the main hand:** Nail Burst (several nails) and Hammer Flick (the single nail that draws blood and leads into the doll).
- **Doll out:** the doll actually works (Resonance, Mass Resonance).

## Rules
- **Offhand lock:** generalizes `OffhandLock`. The wanted item is the hammer or the doll, by a saved flag (`SpiritData.hammer_out`). Each tick:
  - the offhand is fixed to that item;
  - any copies elsewhere are removed;
  - a hammer or doll in the main hand is swapped back;
  - neither can be taken out of its slot (`SlotMixin`).
  - The drawback id stays `offhand_doll`.
- **Swap key:** vanilla's swap-hands key (**F**), so there's no new key.
  - The server intercepts `SWAP_ITEM_WITH_OFFHAND` for Straw Doll users, flips the flag and sets the other item.
  - It plays a short sound; vanilla's equip animation plays on its own.
  - It's refused while the doll screen is open.
  - For everyone else, F stays vanilla.
- **Abilities follow the offhand:** an ability definition can say `requires_offhand: <item>`.
  - Cycle only goes through usable abilities.
  - Swapping snaps the selection to the first usable one.
  - Activating an unusable one is refused.
  - The HUD only shows usable slots.
  - Straw Doll's list:
    - hammer: `hammer_flick`, `nail_burst`;
    - doll: `resonance`; the ultimate `mass_resonance` also needs the doll.
- **Nail Burst** (new):
  - 5 nails in a fan, uses up to 5 nails (at least 1 needed);
  - 3 damage each, **no blood**;
  - 25 SE, 3 s cooldown.
- **Hammer Flick:** unchanged (4 damage, draws blood, Cursed), but it needs the hammer.

## Nails look real
- **3D model** built from boxes: a thin square shaft, a flat wide head, and a point. Used for the item (hand and inventory) and the thrown nail. The blood nail has the same model with red on the shaft.
- **Flight:** an arrow-like projectile that points where it flies, with a faint black-red trail.
- **Sticking:**
  - in blocks, it stays like an arrow, and the thrower can pick it back up as a nail (none from creative);
  - in mobs and players, it lodges at the hit point and moves with them for **4 s**, then falls out and disappears. This is drawn on the client from synced data, so it's smooth.
- **Hammer:** a 3D box model (wooden handle, iron head), max stack 1, given on choosing Straw Doll and never dropped.
- Textures come from `ArtGenerator`; models come from a generator script like `doll_model.py`.

## Left to the builder
Model proportions, display transforms, trail look and sounds.

## Not doing
Mob-specific stuck-nail limits, nail recipes changes, and new hammer melee damage. The hammer is a focus, not a weapon.
