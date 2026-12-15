# Spirit Arts — Revamp Design

Date: 2026-12-14
Status: draft, awaiting owner approval
Target: Minecraft 1.21.1, Fabric Loader 0.17.3, Fabric API 0.116.7+1.21.1, Java 21, Yarn 1.21.1+build.3

## 1. Intent

Spirit Arts is an anime fan mod (supernatural combat; techniques may be modelled openly on the show, owner decision 2026-12-14): players awaken an Innate Technique, fight with
Spirit Energy (SE), and eventually unlock a Reality Dome (a domain-style ultimate).

A working prototype exists (Steps 1–2: SE, reinforcement, Critical Soul Strike, a technique framework and the
Spatial Manipulation technique). The owner played it and judged it **unfinished and amateur**: the HUD is a gradient bar
with a line of text, and nothing in-game explains what a technique or ability does.

The revamp makes it feel like a **real, official, team-made mod**. The owner's reference is **Cobblemon**: it takes
something foreign to Minecraft and makes it look like it was always part of the blocky world. Every ability, screen and
effect should feel like Mojang could have shipped it.

The owner also wants weight: using a technique — especially a dome — should be **expensive, risky, and rewarding**.

## 2. Goals, non-goals, anti-goals

**Goals**
- Clean, minimal, vanilla-styled UI (pixel art, vanilla panel/font/spacing), with every ability fully explained in-game.
- An Origins-style technique picker on first join, ending in an "upgraded enchanting" awakening ceremony.
- Abilities with their own blocky visual identity (icons, custom particles, blocky models where they help, own sound events).
- Server-wide cinematic alerts when a player unlocks or casts a Reality Dome.
- Progression with real stakes: Mastery → near-death awakening to unlock the dome; Burnout/Backlash on every dome cast.
- Binding Vows: permanent restriction ↔ permanent power, with harsh penalties for breaking them.
- Easy to add techniques later (the owner plans more): adding one = one ability-behaviour class per new ability + data files + art.

**Non-goals (for now)**
- More than one technique at launch (only Spatial Manipulation ships; everything must still be built for many).
- Config screens / modpack-facing config UI.
- Multiloader (NeoForge) support.

**Anti-goals (would be a failure even if it works)**
- Text on the in-game HUD. Names, numbers and descriptions belong in the technique screen and tooltips.
- Smooth gradients, glows or "web UI" looks that don't match vanilla.
- Any ability whose exact behaviour (cost, cooldown, range, effect) a player cannot look up in-game.
- Alerts that black out the whole screen mid-fight.
- A Mastery meter that can be filled by farming (AFK mob farms, spawners, own pets).

## 3. Constraints

- Minecraft 1.21.1 / Fabric, versions above. Keep dependencies to Fabric API unless a library clearly pays for itself.
- **Art is generated programmatically** (no human pixel artist yet). It must be clean and consistent, and every texture must be
  swappable by replacing a file — no code change.
- Sounds are registered as the mod's own sound events (`sounds.json`) even when they initially point at vanilla `.ogg`
  files, so real audio can be dropped in later.
- Server-authoritative: the client only sends key presses and menu choices.

## 4. Approaches considered

1. **Polish on top of the existing code** — fastest, but every technique's names, descriptions and numbers stay hardcoded in Java;
   adding techniques stays painful.
2. **Full rebuild, Origins-style data-driven** — everything in JSON; most flexible, most work, throws away working parts.
3. **Hybrid (chosen by the owner)** — keep the working core (SE data/attachment, networking, Soul Strike, cooldown & toggle
   manager, Targeting); move all *tuning and text* (costs, cooldowns, drains, ranges, damage, descriptions, icons, vows) into
   datapack JSON; ability *behaviour* stays in Java, registered as ability types.

**Project order (owner-approved), each playable before the next:**
1. Foundation & presentation
2. Reality Domes
3. Mastery & the awakening
4. Binding Vows
5. Second technique: Fever Jackpot (needs Reality Domes from Project 2)

---

## 5. Project 1 — Foundation & presentation

### 5.1 Data-driven techniques and abilities

- Ability behaviours are Java classes registered under an **ability type** id (e.g. `spiritarts:repulse`).
- Datapack files define instances:
  - `data/<ns>/spiritarts/ability/<id>.json`: `type`, `se_cost`, `cooldown_ticks`, optional `drain_per_tick` (toggles),
    `icon` (texture id), and a `params` object with typed, per-type values (radius, damage, strength…). Each type declares a codec
    for its params; invalid files log a clear error and are skipped.
  - `data/<ns>/spiritarts/technique/<id>.json`: `abilities` (exactly 3 ability ids, in slot order), `ultimate` (dome id; used in
    Project 2), `icon`.
  - Display text comes from lang keys derived from the id: `technique.<ns>.<path>`, `technique.<ns>.<path>.desc`,
    `ability.<ns>.<path>`, `ability.<ns>.<path>.desc`. Descriptions may contain placeholders filled from the ability's numbers
    (e.g. `{radius}`), so text and balance never drift apart.
- Loaded with a server resource-reload listener; on join and on `/reload`, the server sends the full definitions to clients
  so screens and tooltips show the *server's* numbers.
- Existing behaviour of Repulse, Attract and Infinity Barrier is kept; their numbers move to JSON with today's values as defaults.
- Player data keeps referencing techniques/abilities by id. A player whose technique id no longer exists is treated as "no
  technique" and gets the picker again.

### 5.2 Technique screen (picker + viewer)

One screen, two modes.

**Picker mode (first join):**
- Opens automatically when a player with no technique joins (or respawns/reloads into that state).
- Cannot be closed (Esc does nothing) until a technique is chosen. Server-side, all technique input is ignored until then.
- Left/right arrows to page between techniques; arrows are hidden when only one exists.
- Shows: technique icon, name, short description; then each ability (icon, name, one-line description, cost, cooldown or drain,
  key numbers such as range); then the Reality Dome (icon, name, "costs 80% of max SE", locked state).
- Hovering any ability shows a vanilla-style tooltip with the full description and all numbers.
- **[ Awaken ]** button sends the choice; the server validates it and runs the awakening ceremony.

Approved layout sketch:
```
┌──────────────────────────────────────────┐
│  ◄   [icon]  SPATIAL MANIPULATION    ►   │
│      Bend space to push, pull, and hold  │
│      the world at bay.                   │
│  ────────────────────────────────────    │
│  [■] Repulse        120 SE · 8s          │
│      Blasts everything within 7 blocks   │
│      away from you.                      │
│  [■] Attract        180 SE · 12s         │
│  [■] Infinity Barrier   toggle · 24 SE/s │
│  [◆] Sensory Void Dome   80% of max SE   │
│                       [ Awaken ]         │
└──────────────────────────────────────────┘
```

**Viewer mode:** opened any time with a keybind (default `J`, my call). Same layout, no arrows/Awaken button, shows the
player's own technique, and (from Project 3) a Mastery tab and (from Project 4) a Vows tab. Built with tabs from the start so
later projects add tabs rather than new screens.

Visual style: vanilla 9-slice panel (the same look as vanilla container screens), vanilla font, vanilla button widgets,
vanilla tooltip rendering. Sprites go through the 1.20.2+ GUI sprite atlas (`textures/gui/sprites/...`).

### 5.3 Awakening ceremony

When the server accepts a choice:
- Enchanting-table-style glyph particles rise from the ground and spiral into the player (custom particle using
  enchant-glyph-style pixel textures, larger and in the technique's colour), ending in a burst of pixel shards.
- Layered sound: a deep chime plus a rising tone (own sound events).
- The player receives **100 XP points** (my call; tunable in config).
- First time only: the advancement **"Awakened"** in a new **Spirit Arts** advancement tab (root advancement + this one;
  later projects add more). Granted from code via a custom criterion.
- The screen closes after the ceremony's opening beat; a short title-style line shows the technique's name.

### 5.4 HUD redesign

No text. Pixel-art elements drawn like vanilla's status bars:

```
                        [■][■][■]  ← 3 ability slots with icons;
                         ▔▔        selected one raised, cooldown
                                   sweeps over the icon like vanilla
                                   item cooldowns, toggle glows when on
  ◆◆◆◆◆◆◆◆◇◇  ← SE as pips in the same style as hearts/hunger,
               above the hunger bar; turn red "In the Zone"
  ❤❤❤❤❤❤❤❤❤❤        🍗🍗🍗🍗🍗🍗🍗🍗🍗🍗
  [ hotbar ...................................... ]
```

- **SE pips:** 10 pips, each 10% of max SE, with full / half / empty sprites, drawn in the hunger-bar column above it. Red
  variant while "In the Zone". A subtle pulse while reinforcing.
- **Ability slots:** 3 vanilla-slot-style frames with the ability icon; the selected slot is raised 2px with a highlight frame;
  cooldown is a vanilla-item-cooldown-style sweep; an active toggle gets an animated border.
- **Dome indicator:** small dome icon beside the slots. Hidden until the dome is unlocked (Project 3); lit normally when
  the player can pay the full cost in SE; lit **red** when casting would take the shortfall from health (Backlash); greyed
  with a countdown during Burnout (Project 2).
- Must never overlap vanilla elements: shift up when air bubbles, mount health or extra armor/absorption rows are shown, and
  respect the attack-indicator "hotbar" mode. Exact pixel positions are the builder's call.
- Hidden with F1, in spectator, and before a technique is chosen (except the SE pips, which show from the start).

### 5.5 Ability presentation overhaul

Each ability gets its own blocky identity; behaviour and numbers are unchanged.
- **Icons:** 16×16 pixel art for the technique, each ability and the dome.
- **Repulse:** a pixel-ring shockwave (custom particle: square shards on a flat expanding ring) + own sound event.
- **Attract:** the gravity orb becomes a real entity with a small blocky model (a dark core cube with orbiting smaller cubes,
  rendered with a vanilla `EntityModel`), plus inward-streaming pixel particles; implosion burst.
- **Infinity Barrier:** a faint shimmering pixel lattice around the player while active; frozen projectiles get a small
  "stalled" particle; blocked hits show a crisp ripple.
- **Critical Soul Strike:** keep black-and-red lightning but switch to custom pixel spark particles.
- **Reinforcement:** subtle blue pixel motes instead of soul-fire flames.

### 5.6 Keybinds

`C` hold reinforcement, `R` cycle ability, `V` use ability, `G` Reality Dome, `J` technique screen (new). All in a
"Spirit Arts" controls category.

### 5.7 Art pipeline

All textures (icons, pips, slot frames, panel, particles, dome icon, alert font) are produced by a generator script committed
with the source (my call: a single-file Java program, `tools/art/ArtGenerator.java`, run with `java tools/art/ArtGenerator.java`,
so it needs nothing beyond the JDK), writing PNGs into `src/main/resources/assets/...`. Generated PNGs are committed too. Replacing any PNG by hand is always allowed.

---

## 6. Project 2 — Reality Domes

From the original spec, plus decisions made in this conversation. To be detailed further before planning Project 2.

- **RealityDomeManager** (server): spawns a hollow sphere (default radius 18) of unbreakable, glowing `dome_barrier` blocks for
  30 s. Snapshots every replaced `BlockPos` + `BlockState` (and block-entity NBT) before changing anything, restores exactly on
  collapse and on server stop. My call: the snapshot is also written to disk so a crash doesn't destroy builds; restored on
  next world load.
- **Guaranteed hit:** inside an active dome, the caster's technique attacks lock onto trapped targets (via `Targeting`).
- **Dome clash:** a second dome cast inside an existing dome merges into a contested zone and starts a 5 s clash, resolved by each
  caster's current SE plus rapid `G` mashing. The loser's dome shatters (loser gets Burnout); the winner's dome takes over.
- **Sensory Void Dome** (Spatial Manipulation): pitch-black, star-speckled interior; every trapped entity except the caster has
  movement and AI frozen until the dome ends.
- **Cost of casting (owner decision, option B):** there is **no SE threshold**. A dome costs **80% of max SE** (per-dome,
  in the dome's data file) and can be cast at any time once unlocked. This replaces the original spec's "80%+ SE to activate".
  - **Backlash:** any SE shortfall is paid in health (conversion rate in data; my call: 1 HP per 4% of max SE missing).
    This can kill the caster. Totem of Undying works as normal.
  - **Burnout:** when your dome ends, your whole technique (abilities + dome) is disabled for ~2.5 min; only basic SE regen.
  - **Exposure:** the cast alert tells everyone.
- **Cast alert** (every player): top-middle black card, ~3 s, smooth fade in/out:
  ```
              8:31 P.M.
          MOONIE  EXPANDS
         SENSORY VOID DOME
  ```
  Time is the Minecraft in-game clock. Player name in red, other text white. Custom pixel serif font (bitmap font provider).

## 7. Project 3 — Mastery & the awakening

To be detailed further before planning Project 3.

- **Mastery meter:** fills from using your technique in real fights. Hits on spawner mobs and your own pets do not count;
  repeated hits on the same target give diminishing returns. Shown in the screen's Mastery tab.
- **Awakening:** with Mastery full, the dome unlocks the next time the player lands a Critical Soul Strike while at or below
  3 hearts.
- **Unlock alert** (every player, same card style as the cast alert):
  ```
              8:31 P.M.
          MOONIE  ARRIVES
  ```
- Advancement for unlocking the dome.

## 8. Project 4 — Binding Vows

To be detailed further before planning Project 4.

**What "gravity" means here (owner's words, paraphrased):** a vow is a sacrifice that follows you. Like an Origins drawback
(an origin that can't go into daylight), it is **a permanent condition you live with**, and it reshapes how you play for the
rest of the game. Not a debt, not a number that slowly shrinks.

- Available once the dome is unlocked. Sworn at a craftable **Vow Altar** block, with a heavy enchant-style ceremony and a
  clear "this is forever" confirmation.
- **Permanent forever.** No item, ritual or timer removes a vow. The only reset is the operator command that wipes a player's
  technique entirely (admin/testing tool, not a gameplay path).
- **Vows are enforced, not "breakable"** (my call): the game applies the condition itself (you simply can't hold an off-hand
  item, can't eat cooked food, can't sprint), so there is no broken-vow penalty system.
- Each vow pairs a lifestyle-defining condition with a strong permanent reward. Starting set (examples, owner to react):

  | Vow | What you live with, forever | What you gain |
  |---|---|---|
  | Severed Arm | No off-hand: no shield, no torch in the other hand (visibly shown on the player) | Max SE greatly increased |
  | Night-Bound | Technique only works at night or underground; in daylight under open sky you fight without it | All abilities much stronger |
  | Raw Hunger | Can only eat raw food | Much faster SE regeneration |
  | Stillness | Can never sprint | Reinforcement costs almost nothing |
  | Clouded Eye | Vision permanently dimmed | Soul Strike timing window much wider |

- At most 2 vows per player (my call). Vows are data-driven like abilities.
- The Vows tab shows every vow you've sworn, what it took and what it gave.

---

## 8b. Project 5 — Fever Jackpot (second technique)

To be detailed further before planning Project 5. Builds on Project 2's domes.

**Goal (owner's words):** "a 1:1 Hakari domain" — Hakari's domain from the show, brought into Minecraft as faithfully as
possible. It is the strongest technique **on purpose**, like in the show; the jackpot is not balanced against other
techniques. Where the show is specific, follow the show; where it is silent, follow the owner's brief below.

Owner's brief (as given):
- **Shutter Strike:** two heavy spectral train doors manifest in front of the caster and slam shut on a target: blunt
  damage and a brief root.
- **Pachinko Ricochet:** a glowing metal ball bounces between up to 3 nearby enemies; each hit adds a Combo/Fever stack
  that raises the caster's luck inside their dome.
- **Temporal Rewind (inside dome only):** returns the caster's position and health to 3 s ago, for a burst of SE.
- **Dome — Pachinko Roulette:** neon arcade floor, holographic slot reels on the HUD of everyone inside. Every 4 s the reels
  spin to three digits 1–7, with arcade chimes and fireworks; using Shutter Strike or Pachinko Ricochet in the dome
  triggers a bonus spin. ~15% base jackpot chance per spin, rising each spin, guaranteed by the 6th.
- **Jackpot:** three matching digits shatter the dome and grant 4-minute Fever Mode with music and an aura: SE locked at
  100%, extreme regeneration (several hearts/s, cures negative effects, only lethal one-shots kill), more movement and
  attack speed. When it ends, SE refills to 100% so the dome can be cast again at once (no burnout after a jackpot).

Open before planning: which show details to match where they differ from the brief (the show's jackpot lasts 4 min 11 s;
Temporal Rewind is not in Hakari's kit); what happens on a dome that ends without a jackpot (normal backlash/burnout?).

## 9. Decided by the owner (as decided)

- Clean, minimal, vanilla-styled UI; Cobblemon as the reference for "foreign thing made blocky".
- Origins-style picker (option A), mandatory on first join, built for many techniques even though one ships.
- Awakening feels like upgraded enchanting: particles, XP, advancement on first time.
- Two alerts — unlock ("ARRIVES") and cast ("EXPANDS") — as a black card at the top middle of every player's screen for a few
  seconds with a nice fade in/out. Style modelled on the reference title card, with the player's name.
- Dome unlock = Mastery full, then a Soul Strike near death. Burnout, Backlash and Exposure on every cast.
- Spirit Arts is a fan mod; techniques may be modelled on the show. Second technique: Fever Jackpot, a 1:1 Hakari
  domain, strongest by design.
- Binding Vows as their own system (option B): permanent, Origins-drawback-style conditions you live with forever.
- Domes: option B — no SE threshold, cost 80% of max SE, shortfall paid in health (Backlash), can be lethal.
- Hybrid data-driven approach; project order 1 → 4.

## 10. My calls (owner may override)

- `J` for the technique screen; 100 XP on awakening; 2.5 min Burnout; 2-vow limit; starting vow list; Backlash rate
  (1 HP per 4% of max SE missing); vows are enforced so there is no "breaking" penalty.
- Dome snapshot persisted to disk for crash safety.
- Art generated by a committed single-file Java program (`tools/art/ArtGenerator.java`); sounds as own sound events pointing at vanilla audio for now.
- No extra library dependencies (vanilla `EntityModel` for blocky models).
- **Prototype save data:** the prototype was never released. Random technique assignment (`AUTO_ASSIGN_TECHNIQUE`,
  `rollStartingTechnique`, the `technique_rolled` flag) is removed. Any player without a technique — including test players
  and anyone cleared with `/spirit technique clear` — gets the picker. Test players who already have Spatial Manipulation
  keep it silently (no ceremony). "No technique" is never a permanent state.
- **Basics are explained too:** Reinforcement, Critical Soul Strike and "In the Zone" get a **Basics** tab in the technique
  screen (with icons and tooltips like abilities), and their numbers move from `SpiritConfig` into a datapack file
  (`data/<ns>/spiritarts/basics.json`), synced like ability definitions. Project 4's vows modify these values.
- **Picker safety:** the picker opens on first join and whenever a player has no technique. While it is open the player is
  frozen and invulnerable, but cannot attack, use items or abilities, so it grants no advantage. This only ever applies to
  players who have not chosen yet.
- **Config file:** a small server config at `config/spiritarts.json` for server-owner numbers (awakening XP, Burnout length,
  vow limit, block-breaking toggle). Balance numbers for abilities/basics stay in datapacks.
- **Dome data in Project 1:** a minimal `data/<ns>/spiritarts/dome/<id>.json` (name/desc keys, icon, SE cost) is added now so
  the screen can show the dome row; Project 2 extends it.
- **Dome access during Project 2:** domes stay locked for everyone until Project 3 ships, except via an operator command
  (`/spirit dome unlock`) used for testing.

## 11. Left to the builder

- Exact JSON field names beyond those listed, codec structure, and file layout inside the packages.
- Exact HUD pixel positions and collision handling with vanilla elements.
- Particle counts, animation curves and timings within the described feel.
- Internal refactoring of the existing prototype as long as the kept parts keep working.
