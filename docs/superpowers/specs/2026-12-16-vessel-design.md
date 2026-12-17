# Vessel (Yuji / Sukuna) — design

Owner-approved in conversation, 2026-12-16. Spoiler-safe: only what the anime has shown by the start of the Culling Game.

## Intent
One character who starts as **Yuji Itadori**, weak and scrappy, and grows into **Sukuna** by eating very rare cursed fingers. Early game he is bad; late game he is incredibly powerful. He is one of the three top-tier characters (with the Gojo-like Spatial Manipulation and Mahito) and will be **rarer** in the future random character select (that select isn't built yet; this project only marks him as top tier in data if a field exists, otherwise notes it).

## Goals
- Yuji at 0 fingers: no cursed technique, no domain. **Divergent Fist** (a punch whose second impact lands a moment later), **much better Black Flash odds**, a strong body (a bit faster, higher jump, harder bare-handed hits).
- **Cursed fingers**, 20 per world, very rare, **not craftable**. **Only a Vessel user can eat one**; anyone else gets "your body rejects it" and keeps the item. Eating is permanent (death doesn't take fingers away).
- Fingers unlock Sukuna's powers (thresholds in data, easy to move):

  | Fingers | Unlock |
  |---|---|
  | 1 | Dismantle: quick invisible ranged slash |
  | 4 | Healing: reverse cursed technique, slow regen while SE lasts |
  | 8 | Cleave: close cut that scales with the target's toughness |
  | 12 | Flame Arrow: charged fire arrow that explodes |
  | 16 | Malevolent Shrine (domain) |
  | 20 | Sukuna takeover (below) |

- **Takeover:** at 20 fingers, casting Malevolent Shrine lets Sukuna take over for the domain plus ~60 s: Sukuna's markings drawn over the player's skin (overlay, no new model), Dismantle/Cleave/Flame Arrow much stronger, fast healing, Yuji's moves replaced by Sukuna's. The player stays in control. Afterwards: back to Yuji with normal domain burnout. Below 20 fingers the domain works but no takeover.
- **Malevolent Shrine:** no barrier (like the show); **very destructive and dramatic**, slicing blocks and everything living in range. Respects the server's existing `abilitiesBreakBlocks` setting.
- **Finger sources:**
  - **Finger Bearers:** very rare, strong cursed versions of vanilla mobs (no new mob models; built like the Transfigured Human: tinted/stretched vanilla model, cursed-energy particles, own name). Spawn at night or deep underground. Drop a finger.
  - **Bosses:** Wither, Ender Dragon, Warden, Elder Guardian each drop a finger on a player's first kill of that boss.
  - **Rare chest loot:** ancient city, bastion, end city, trial-chamber vault.
  - **20 per world:** a world-wide counter; once 20 fingers have been created, no source makes more.
  - **Yuji's sense:** points roughly toward the nearest existing finger (a spawned Finger Bearer or a chest known to hold one).
- **K screen:** K opens a technique info page. Mahoraga's Wheel keeps its adaptation list there; Vessel shows "Fingers eaten: X / 20", what each finger tier unlocked, the next unlock, and the sense direction.
- **The finger item is a 3D model**, made from item-model boxes (no mob model): dried dark brown-grey finger, three jointed segments with knuckle bumps, slightly bent, long black claw nail. Not high detail, but accurate to the show.

## Non-goals
- No spoilers past the anime (no later Yuji or Sukuna techniques).
- No body animations, poses or hand signs; no new mob models (project rules).
- The random character select itself.

## Anti-goals
- Sukuna must never take control away from the player or attack allies on his own.
- Fingers must not become farmable or craftable.

## Approaches
- **A. One growing technique (chosen).** Technique `vessel`; each ability declares the fingers it needs; locked abilities show "needs N fingers". Finger count saved in `SpiritData`. Takeover is a timed state that powers up the same abilities. Fits how every technique already works; progress lives in one place.
- B. Two techniques (Yuji, Sukuna) swapped on takeover. Simpler swap, but fingers, cooldowns, menus and the future random select would juggle two characters. Rejected.

## Build order (each step playable on its own)
1. **Yuji and fingers:** technique, Divergent Fist, Black Flash boost, body buffs, finger item and 3D model, eating rule, K screen, Finger Bearers, boss and loot drops, 20-per-world cap, sense.
2. **Sukuna's powers:** Dismantle, Healing, Cleave, Flame Arrow, gated by fingers.
3. **Malevolent Shrine and takeover:** destructive domain, 20-finger takeover, markings overlay.

## Builder's calls (Claude's, not the owner's)
- Technique id `vessel`, display name "Vessel"; in-game text may name Yuji and Sukuna (only Gojo is never named).
- K becomes a per-technique info key (Mahoraga keeps adaptations).
- Pure rules in tested classes: unlock thresholds, eat permission, world cap, takeover timing, Cleave scaling.
- Numbers (damage, cooldowns, SE costs, drop chances, Finger Bearer stats and spawn odds) tuned to match the top tier; written in data.
