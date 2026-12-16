# Project 8 — Mahoraga's Wheel Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Mahoraga's Wheel technique. A wheel above the head turns a notch as you adapt; adaptation gives damage reduction, immunity and everyday perks; an adaptation list; a crafted Wheel Seal; Force a Turn, Mahoraga's Strength, Sword of Extermination, Full Manifestation.
**Architecture:** Pure `adapt/AdaptationRules` (a mutable `Wheel` plus key grouping) is unit-tested. `adapt/Adaptation` applies it on the server (hooks into damage, effects and ticks, persisted on `SpiritData`). The client draws the wheel with a player feature renderer from a generated item model, eased per notch.
**Tech Stack:** Fabric 1.21.1 (Yarn), Java 21, JUnit 5.
**Spec:** `docs/superpowers/specs/2026-12-16-mahoraga-design.md`

## Global Constraints
- No body animations or poses; the wheel's turn is a model rotation of 45° per notch.
- Plain-language text with `{placeholders}`; vanilla-styled screen; `./gradlew test build` passes.
- Branch `project-8-mahoraga` (off `project-7-spatial-revamp`).
- Ruling: the list key is **K**, not J (J already opens the technique screen).

## Review Focus
1. Damage cancelled by full adaptation must still count as exposure for other keys only; a fully adapted key never turns the wheel again.
2. Death clears unlocked keys even if the player relogs while dead.
3. Status-effect immunity must not block beneficial effects or the player's own Mahoraga's Strength.
4. The wheel renders only for players whose technique is the wheel; switching technique hides it.
5. A Wheel Seal used by a non-wheel player, or on an unfinished key, is refused without being used up.

---

### Task 1: AdaptationRules (pure)
`src/main/java/dev/spiritarts/adapt/AdaptationRules.java`; test `src/test/java/dev/spiritarts/adapt/AdaptationRulesTest.java`.
- Constants: `INTERVAL = 120`, `FAST_INTERVAL = 30`, `EXPOSURE_WINDOW = 100`, `FORCE_WINDOW = 200`, `FULL = 4`, `RECENT = 8`, `INFINITY = "infinity"`.
- `damageKey(String typeId, @Nullable String attackerType, boolean melee)`: in_fire/on_fire/lava/hot_floor/campfire → `"fire"`; explosion/player_explosion → `"explosion"`; melee with an attacker → `"mob:" + attackerType`; otherwise `"damage:" + typeId`. Also `effectKey`, `abilityKey`.
- `multiplier(int notches)` = max(0, 1 − 0.25·n).
- `Wheel`: `expose(key, now)`, `tick(now, interval) -> boolean turned`, `force(now) -> boolean`, `notches(key)`, `turns()`, `current()`, `recent() -> List<String>` (locked first, then most recent; non-locked trimmed to 8), `lock(key) -> boolean`, `onDeath()`.
- [ ] Tests: grouping, turns every interval only while exposed, one key at a time (the latest), full key never progresses, force uses the latest within 200 ticks, multiplier, recent order and trim, lock only when full, death keeps only locked.

### Task 2: Server adaptation
`adapt/Adaptation.java` (per-player `Wheel` on `SpiritData`, persisted via codec as a list of entries), hooks in `SpiritArts`, `CombatHooks.modifyIncomingDamage` (× multiplier; × 0.6 during Full Manifestation), ALLOW_DAMAGE (full → cancel), AFTER_DAMAGE (expose), a `LivingEntityMixin.canHaveStatusEffect` (full → refuse harmful effects), a tick (expose active harmful effects; perks: air, extinguish, frozen ticks, night vision when light < 4; turning, with a fast interval during Manifestation), death (`onDeath`), `InfinityField.pierces` (attacker adapted to Infinity) and expose INFINITY when your hit is stopped. Sync `WheelPayload(entityId, active, turns, adaptingNow)` to self and trackers on change and on start of tracking.

### Task 3: Wheel visual
`tools/art/wheel_model.py` → `models/item/wheel.json` (hub, 4 spokes at 0/90/±45, an octagon rim, 8 handle knobs; vanilla gold textures). A hidden item `spiritarts:wheel`. `client/render/WheelFeatureRenderer` (above the head, rotation = eased turns × 45°) and `client/ClientWheels`. Clunk sound `WHEEL_TURN`.

### Task 4: List screen and Wheel Seal
`client/screen/AdaptationScreen` (rows: name, 4 pips, lock; lock mode clickable). The K key sends `AdaptationRequestPayload`; the server replies with `AdaptationListPayload(rows, lockMode)`. `item/WheelSealItem` with a recipe; `LockAdaptationPayload(key)` checks the technique, the seal in hand and a full key, then consumes the seal.

### Task 5: Abilities and data
`ability/wheel/`: `force_a_turn`, `mahoragas_strength`, `sword_of_extermination`, `full_manifestation` (UltimateCost, 30 s, burnout at the end). Technique `mahoragas_wheel.json`; lang; icons; sounds. `BundledTechniquesTest` gets the new technique.

### Task 6: Verify
Build and tests, a boot check, Prism, vault notes.
