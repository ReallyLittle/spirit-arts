# The Roll: random characters for multiplayer — design

Approved by the owner 2026-12-17. Branch `project-16-the-roll` (on `project-15-vessel`).

## Why
The owner runs a homelab server for themself, their brother and friends. Everyone should get a *random* character, with
the strongest ones rarer, and no two players sharing one. Cursed fingers must be earned by exploring.

## Goals
1. **Roll instead of pick.** The first-join screen still lets you browse every character for as long as you like, but
   instead of Awaken there is one **Roll** button. The server picks; the client plays a slot-style spin that lands on it,
   then the usual awakening ceremony.
2. **Rarity tiers** (owner's): **Rare** Spatial Manipulation, Idle Transfiguration, Vessel. **Uncommon** Fever Jackpot,
   Mahoraga's Wheel. **Common** Straw Doll (Nobara has no special technique of her own). Odds per character (my call):
   Common 40, Uncommon 20, Rare 7 (weights), rescaled over what's still free. Each page shows its tier and current odds.
3. **One player per character.** A character someone has (online or not) can't be rolled and its page says who has it.
   If every character is taken, the roll falls back to all of them (so a 7th player still gets one).
4. **The roll is final** (my call). An op frees someone with `/spirit technique clear [player]`; they roll again and the
   old character goes back in the pool.
5. **Finger Bearers only in structures** (my calls): a player inside an Ancient City, Stronghold, Woodland Mansion,
   Nether Fortress, Bastion, End City or Trial Chambers may meet one; at most one per structure per player. No more
   random night/underground spawns. Chests and boss drops unchanged.
6. **Mascot image slots.** Three swappable pictures beside the Roll button: idle, spinning, win. The mod ships neutral
   placeholders; the owner supplies the real art. Anyone can swap them without rebuilding: drop PNGs in
   `config/spiritarts/images/`.
7. **Easy config.** Odds, tiers and the one-per-character switch live in `config/spiritarts-roll.json`, written on first
   start with a plain-English help note inside.

## Non-goals
No rerolls for players, no reroll item, no drawing of the show's characters (images are the owner's to provide).

## How (my calls)
- Pure rules `technique/RollRules` (weights, odds %, pick, fallback) with JUnit tests.
- Claims: a saved server list (PersistentState `spiritarts_claims`, player UUID → technique + name), updated whenever a
  technique is set or cleared.
- Network: `RollTechniquePayload` (C2S, empty) replaces the free choice; `RollResultPayload` (S2C technique id);
  `OpenTechniqueScreenPayload` carries per-character tier, odds and holder.
- The server sets the technique after the 3 s spin (player stays frozen), so the ceremony starts as the reel stops.
- Structure check via a structure tag `spiritarts:finger_bearer_lairs` (`getStructureContaining`), every 10 s, 25 %.
- Client images: `client/RollMascot` loads `config/spiritarts/images/roll_{idle,spin,win}.png` into dynamic textures if
  present, else the built-in placeholders; a README.txt in that folder explains it.
