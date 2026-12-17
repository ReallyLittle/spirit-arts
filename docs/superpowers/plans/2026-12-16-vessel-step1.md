# Vessel Step 1 (Yuji and fingers) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Playable Yuji (technique `vessel`) with Divergent Fist, a Black Flash boost and body buffs, plus 3D cursed fingers that only he can eat, their rare sources, a 20-per-world cap, Yuji's sense, and the K finger screen.

**Architecture:** Pure rules in `ability/vessel/VesselRules` (tested). Finger count in its own persistent player attachment (SpiritData's codec is at the 16-field limit). A world `FingerLedger` (PersistentState) owns the cap and the sense targets. Client gets a small `FingerSyncPayload`.

**Tech Stack:** Fabric 1.21.1 (Yarn), Fabric API attachments / networking / loot events, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-16-vessel-design.md` (step 1 only).

## Global Constraints
- Spoiler-safe (anime up to the Culling Game start). Gojo never named; Yuji and Sukuna may be.
- No new mob models, no body animations/poses/hand signs. The finger is an item model built from boxes.
- Fingers: never craftable; at most 20 in a world at once; only a `vessel` user can eat one; eating is permanent (kept on death).
- `./gradlew test build` passes; pure rules in small tested classes; plain-language text with `{placeholders}`.
- Never `git add logs/` or `run/`.

## Review Focus
- A finger destroyed (lava, cactus, void, despawn) must return to the pool, or the world runs dry: `FingerLedger.lost()` on ItemEntity removal (test `lostFingersReturnToThePool`).
- A non-Yuji right-clicking a finger keeps it and gets "your body rejects it" (test `onlyAVesselCanEat`).
- Eating at 20 fingers is refused, the item kept (test `cannotEatPastTwenty`).
- K for every other technique still opens Mahoraga's adaptation list exactly as before.
- A technique with no ultimate (Yuji below 16 fingers) must not crash or cast on G: deny with the soft click.

---

### Task 1: Pure rules
**Files:** Create `src/main/java/dev/spiritarts/ability/vessel/VesselRules.java`; Test `src/test/java/dev/spiritarts/ability/vessel/VesselRulesTest.java`
**Produces:** `enum Eat { OK, NOT_VESSEL, FULL }`; `static Eat eat(boolean vessel, int fingers)`; `static final int MAX_FINGERS = 20`; `static boolean unlocked(int fingers, int needed)`; `static OptionalInt nextUnlock(int fingers, List<Integer> needs)` (smallest need > fingers); `static boolean canCreate(int existing)` (existing < 20); `static float blackFlashWindow(float base, boolean vessel)` (×2.0 for vessel).
- [ ] Tests: `onlyAVesselCanEat` (eat(false,0)==NOT_VESSEL, eat(true,0)==OK); `cannotEatPastTwenty` (eat(true,20)==FULL, eat(true,19)==OK); `nextUnlockSkipsWhatYouHave` (needs [1,4,8,12,16], fingers 4 → 8; 16 → empty); `worldHoldsTwentyAtMost` (canCreate(19) true, canCreate(20) false); `vesselDoublesTheWindow` (blackFlashWindow(3f,true)==6f, (3f,false)==3f); `lostFingersReturnToThePool` lives in Task 3.
- [ ] Run `./gradlew test --tests '*VesselRulesTest'` → fails to compile; implement; → PASS. Commit.

### Task 2: Data plumbing (fingers, gating, optional ultimate)
**Files:** Modify `energy/SpiritAttachments.java` (add `FINGERS`: `AttachmentType<Integer>`, persistent `Codec.INT`, `copyOnDeath()`); Create `network/FingerSyncPayload.java` (`record FingerSyncPayload(int fingers, Optional<Vec3d> sense)`, S2C, registered like the other payloads); Create `ability/vessel/Fingers.java` (`get(p)`, `set(p,n)` which syncs, `sync(p)` on JOIN); Modify `data/AbilityDefinition.java` (new optional `fingers` int, default 0); Modify `data/TechniqueDefinition.java` (`ultimate` optional, default `spiritarts:none`); Modify `technique/TechniqueManager.java` (ability with `fingers` > current → deny + actionbar `message.spiritarts.vessel.locked` "Needs {n} fingers"; ultimate `none` → deny).
**Produces:** `Fingers.get(ServerPlayerEntity): int`, `Fingers.set(ServerPlayerEntity,int)`; client `ClientFingers.count`, `ClientFingers.sense`.
- [ ] Existing suite still green (`BundledTechniquesTest` covers optional fields). Commit.

### Task 3: World ledger (cap, loss, sense)
**Files:** Create `ability/vessel/FingerLedger.java` (PersistentState on the overworld, like `dome/SnapshotStore`: `int existing`; `boolean tryCreate()` uses `VesselRules.canCreate`, increments; `void lost()` decrements, floor 0; `void eaten()` — eaten fingers still count as existing); Create `ability/vessel/FingerTracker.java` (finger ItemEntities and Finger Bearers in loaded worlds → `nearest(ServerPlayerEntity): Optional<Vec3d>`; on ItemEntity removal with reason KILLED/DISCARDED that wasn't a pickup → `lost()`); Test `FingerLedgerTest`.
- [ ] Test `lostFingersReturnToThePool`: ledger at 20 → tryCreate false; lost(); tryCreate true. Pure logic in a `FingerCount` value class so it runs without a world. Commit.

### Task 4: Technique, Divergent Fist, body, Black Flash
**Files:** Create `data/spiritarts/spiritarts/technique/vessel.json` (abilities `[spiritarts:vessel/divergent_fist]`, icon `spiritarts:item/cursed_finger`, no ultimate); Create `ability/vessel/VesselAbilities.java` + `DivergentFistParams(range 3.5, damage 6, echoDelayTicks 8, echoFraction 0.7)`; Create `ability/vessel/VesselBody.java`; Modify `combat/BlackFlash.window(...)` to pass through `VesselRules.blackFlashWindow`; data `ability/vessel/divergent_fist.json` (se 20, cooldown 40).
- Divergent Fist: lunge-free punch at the living target in reach (`Targeting`), hits now, then a second impact `echoDelayTicks` later for `damage × echoFraction` with a CRIT burst and a delayed thud; knockback on the echo.
- VesselBody: while technique is `vessel`, temporary attribute modifiers `spiritarts:vessel_body` (+10 % speed, +2 attack damage, +0.1 jump strength); removed when the technique changes (same pattern as `SelfTransfiguration.reset`).
- [ ] Add `vessel` to `BundledTechniquesTest` and `GuideRulesTest` lists; suite green. Commit.

### Task 5: Cursed finger item and eating
**Files:** Create `item/CursedFingerItem.java` (maxCount 1, rarity EPIC, fireproof; use = eat animation 32 ticks; on finish: `VesselRules.eat` → OK: `Fingers.set(n+1)`, `FingerLedger.eaten()`, decrement stack, sound + SOUL particles + actionbar "{n} / 20 fingers"; NOT_VESSEL/FULL: keep item, actionbar `message.spiritarts.vessel.rejects` / `.full`); register in `ModItems` (COMBAT group); Create `assets/spiritarts/models/item/cursed_finger.json` (3D: three bent cuboid segments with knuckle bumps and a thin black claw, `display` for gui/ground/fixed/thirdperson/firstperson) and a 16 px texture `textures/item/cursed_finger.png` (dried brown-grey skin, darker joints, black nail).
- [ ] Suite green. Commit.

### Task 6: Finger sources
**Files:** Create `entity/FingerBearerEntity.java` (extends `ZombieEntity`; 80 HP, 8 attack, speed 0.28; never burns; drops one finger on death; name "Finger Bearer") + `client/render/FingerBearerRenderer.java` (zombie model, `GrayTextures`-style dark purple tint, scale 1.6, cursed-energy particles client-side); register in `ModEntities` with attributes; Create `ability/vessel/FingerSources.java`:
- Bearer spawning: every 1200 ticks per online player, chance 0.04 at night on the surface or below y 0, if `FingerLedger.tryCreate()` → spawn 24–40 blocks away on a valid spot; a bearer that despawns/unloads calls `lost()`.
- Bosses: `ALLOW_DEATH`/`AFTER_DEATH` for Wither, Ender Dragon, Warden, Elder Guardian killed by a player who hasn't had that boss's finger (tracked as `goal_counts["finger_boss:<id>"]`) and `tryCreate()` → drop a finger.
- Loot: `LootTableEvents.MODIFY` on ancient city, bastion treasure, end city, trial-chamber reward vaults: one pool with condition `spiritarts:finger_available` (new `LootConditionType` calling `tryCreate()`) and random chance 0.08.
- [ ] Suite green. Commit.

### Task 7: K screen, sense, text, vault
**Files:** Modify `client/SpiritKeybinds.java` (K: if technique is `vessel` open `FingerScreen`, else the old adaptation request); Create `client/screen/FingerScreen.java` (vanilla-styled: "Fingers eaten: X / 20", the unlock list with ✔ / "needs N", next unlock, and a direction arrow + rough distance from `ClientFingers.sense`); lang for technique/ability/item/entity/messages/screen/hint `vessel_start`; Modify `progression/GuideRules.HINTS` (+`vessel_start`); vault note `Techniques/Vessel.md` + Home link + Roadmap row 15 + Owner Decisions.
- [ ] `./gradlew test build` green; Prism copy; commit.
