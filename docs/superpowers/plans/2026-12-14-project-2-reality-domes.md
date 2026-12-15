# Project 2 — Reality Domes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Domes that work like the show's Domain Expansions: a 1 s hand sign, an 18-block black sphere (fully surrounding, above and below ground — owner decision 2026-12-14) that traps
everything inside, sure-hit abilities, Sensory Void's paralysis that lingers, clashes, breaking in from outside, Burnout,
and Simple Domain as the counter.

**Architecture:** Dome *types* in Java (like ability types) + extended dome JSON. A server `DomeManager` owns active domes:
it places invisible `dome_barrier` blocks only where the hemisphere shell crosses air/replaceable blocks (snapshot saved to
a per-world `PersistentState`, restored on close/stop/next load), protects terrain on the shell, enforces the wall every
tick by position (covers walking, pearls, chorus fruit, teleports), and runs sure-hits and clashes. The client draws the
hemisphere (black from outside, the type's interior from inside) from a synced view payload. All rules with numbers live in
small pure classes so they are unit-tested.

**Tech Stack:** Java 21, Minecraft 1.21.1, Fabric Loader 0.17.3, Fabric API 0.116.7+1.21.1, Yarn 1.21.1+build.3, JUnit 5
(fabric-loader-junit).

**Spec:** `docs/superpowers/specs/2026-12-14-spirit-arts-revamp-design.md`, section 6 (and the research it cites:
`reports/Jujutsu Kaisen domain mechanics.md`).

## Global Constraints

- Branch `project-2-domes`, cut from `picker-redesign` (Project 1 + redesign, unmerged).
- Every number with a value in spec section 6 is data (dome JSON, `basics.json`) or server config, never a bare constant in
  behaviour code: radius 18, max duration 600 ticks, wind-up 20 ticks, wall HP 200, refinement 1.0, SE cost 0.8,
  backlash 4% of max SE per 1 HP, linger 1 tick per 3 exposed (max 200), spare radius 1.0, Simple Domain radius 2.5,
  drain 0.4 SE/tick, hold 120 ticks ÷ refinement, Burnout 3000 ticks (server config `burnout_ticks`).
- No text on the in-game HUD; every dome and Simple Domain number is explained in the technique screen.
- Art comes from `tools/art/ArtGenerator.java`; sounds are own sound events pointing at vanilla audio.
- One library dependency, by owner request ("use open-source mods instead of building the whole system"): **Veil** 4.5.2
  (FoundryMC, LGPL-3.0, `foundry.veil:veil-fabric-1.21.1`, maven.blamejared.com), bundled with `include` so players install
  nothing extra. It draws the dome (Task 7). Needs Loom 1.16.3 → Gradle 9.4.0. No open-source domain mod exists to reuse
  (ProjectJJK, ExpansionJJK are All Rights Reserved).
- Pure rule classes have no Minecraft world access, so tests run without a server.
- Commits end with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. Server stops or crashes with a dome up → every replaced block comes back on the next load; no `dome_barrier` left in
   the world. (Task 2 test: snapshot store round-trips through NBT and lists pending restores.)
2. Caster dies, logs out, changes dimension or is killed by Backlash during the cast → dome closes (or never opens),
   blocks restored, victims released with their linger. (Task 3 test: `CloseReason` for each event, Burnout applied.)
3. Dome cast near the world's top/bottom, in water, lava, or a cave → shell only touches in-bounds positions; water/lava/
   plants restored exactly; solid terrain never replaced. (Task 1 test: shape clipped to world bounds; Task 2 test:
   replacement rule.)
4. Clash where the newer dome sits inside the older → the newer places no blocks; when either ends, only its own blocks
   are restored and the survivor keeps working. (Task 6 test: newer dome has an empty snapshot; trapped = intersection.)
5. `/reload` while a dome is up → the dome keeps the definition it was cast with. (Task 3 test: `ActiveDome` stores the
   resolved definition; reload of `SpiritDefinitions` doesn't change it.)

---

### Task 1: Dome data and pure rules

**Files:**
- Modify: `src/main/java/dev/spiritarts/data/DomeDefinition.java`, `data/BasicsDefinition.java`,
  `config/SpiritServerConfig.java`, `energy/SpiritData.java`, `network/ClientInfo.java`
- Modify: `src/main/resources/data/spiritarts/spiritarts/dome/sensory_void.json`, `basics.json`
- Create: `src/main/java/dev/spiritarts/dome/{DomeShape,DomeCost,Linger,ClashMath,TrapRules,SimpleDomainRules,DomeAccess}.java`
- Test: `src/test/java/dev/spiritarts/dome/{DomeShapeTest,DomeCostTest,LingerTest,ClashMathTest,TrapRulesTest,SimpleDomainRulesTest,DomeAccessTest}.java`,
  additions to `data/DefinitionCodecTest.java`, `config/SpiritServerConfigTest.java`, new `energy/SpiritDataCodecTest.java`

**Interfaces:**
- Produces:
  - `record DomeDefinition(Identifier type, Identifier icon, float seCostFraction, float backlashPctPerHp, int radius,
    int maxDurationTicks, int windupTicks, float wallHp, float refinement, JsonElement params)` — JSON keys `type`
    (default `spiritarts:sensory_void`), `icon`, `se_cost_fraction` 0.8, `backlash_pct_per_hp` 4, `radius` 18,
    `max_duration_ticks` 600, `windup_ticks` 20, `wall_hp` 200, `refinement` 1.0, `params` (default `{}`).
  - `BasicsDefinition.simpleDomain()` → `record SimpleDomain(float radius, float drainPerTick, int holdTicks)`; JSON
    `simple_domain: {radius 2.5, drain_per_tick 0.4, hold_ticks 120}`.
  - `SpiritServerConfig.burnoutTicks()` default 3000, written to the default file like the other fields.
  - `SpiritData`: persisted `dome_unlocked` (bool, default false) and `burnout_ticks` (int, default 0), with
    `domeUnlocked()/setDomeUnlocked(boolean)`, `burnoutTicks()/setBurnoutTicks(int)`, `tickBurnout()`.
  - `ClientInfo.Dome` gains `radius, maxDurationTicks, windupTicks, wallHp, refinement, backlashPctPerHp` for screen text.
  - `DomeShape.shell(int radius, int minY, int maxY, int centerY) -> List<BlockPos>` offsets (relative to the centre
    block): full sphere surface (`r-0.5 ≤ |p| < r+0.5`), no duplicates, dropping offsets whose world Y is outside
    `[minY, maxY]`.
  - `DomeShape.contains(Vec3d center, double radius, Vec3d pos) -> boolean` (distance < radius).
  - `DomeCost.of(float se, float maxSe, float costFraction, float pctPerHp) -> Cost(float seAfter, int healthLoss)`.
  - `Linger.ticks(int exposedTicks) -> int` = min(200, exposed / 3).
  - `ClashMath.wearPerTick(float otherRefinement, float otherSeFraction) -> float` = refinement × (0.5 + 0.5 × f) × 0.4;
    `ClashMath.HIT_WEAR = 8f`; strength starts at `ClashMath.START = 100f`.
  - `TrapRules.canTrap(boolean isPlayer, boolean creativeOrSpectator, boolean pvpEnabled, boolean isEnderDragon) -> boolean`.
  - `TrapRules.spared(double distanceToCaster, double spareRadius) -> boolean`.
  - `SimpleDomainRules.breaks(double movedFromAnchor, boolean onGround, float se, int heldUnderPressure, int maxHold)
    -> Optional<Break>` with `enum Break { MOVED, LEFT_GROUND, NO_SE, WORN_DOWN }`;
    `SimpleDomainRules.maxHold(int holdTicks, float refinement) -> int` = round(holdTicks / refinement).
  - `DomeAccess.state(boolean unlocked, int burnoutTicks, boolean active, boolean windingUp, float seFraction,
    float costFraction) -> DomeAccess.State` with `enum State { LOCKED, READY, BACKLASH, WINDUP, ACTIVE, BURNOUT }`.

- [ ] **Step 1: Write the failing tests**

```java
// DomeShapeTest
@Test void topAndFloorPresent() { var s = DomeShape.shell(18, -64, 320, 64);
    assertTrue(s.contains(new BlockPos(0, 18, 0))); assertTrue(s.contains(new BlockPos(0, -1, 0)));
    assertTrue(s.contains(new BlockPos(18, 0, 0))); assertFalse(s.contains(new BlockPos(0, 5, 0)));
    assertEquals(s.size(), new HashSet<>(s).size()); }
@Test void clippedToWorldHeight() { var s = DomeShape.shell(18, -64, 70, 64);   // ceiling at 70
    assertTrue(s.stream().allMatch(p -> p.getY() + 64 <= 70)); }
@Test void clippedAtBottom() { var s = DomeShape.shell(18, -64, 320, -64);      // centre on the bottom layer
    assertTrue(s.stream().noneMatch(p -> p.getY() < 0)); }
@Test void containsIsAHemisphere() { var c = new Vec3d(0, 64, 0);
    assertTrue(DomeShape.contains(c, 18, new Vec3d(5, 64, 5))); assertFalse(DomeShape.contains(c, 18, new Vec3d(0, 61, 0)));
    assertFalse(DomeShape.contains(c, 18, new Vec3d(19, 64, 0))); }
// DomeCostTest
@Test void fullSePaysNoHealth() { var c = DomeCost.of(1000, 1000, 0.8f, 4); assertEquals(200, c.seAfter(), 1e-3); assertEquals(0, c.healthLoss()); }
@Test void shortfallPaidInHealth() { var c = DomeCost.of(200, 1000, 0.8f, 4); assertEquals(0, c.seAfter(), 1e-3); assertEquals(15, c.healthLoss()); }
@Test void partialPercentRoundsUp() { assertEquals(1, DomeCost.of(790, 1000, 0.8f, 4).healthLoss()); }
// LingerTest
@Test void oneTickPerThree() { assertEquals(20, Linger.ticks(60)); assertEquals(0, Linger.ticks(2)); }
@Test void cappedAtTenSeconds() { assertEquals(200, Linger.ticks(600)); }
// ClashMathTest
@Test void fullSeEqualRefinement() { assertEquals(0.4f, ClashMath.wearPerTick(1f, 1f), 1e-6); }
@Test void emptySeHalves() { assertEquals(0.2f, ClashMath.wearPerTick(1f, 0f), 1e-6); }
@Test void refinementScales() { assertEquals(0.36f, ClashMath.wearPerTick(0.9f, 1f), 1e-6); }
// TrapRulesTest
@Test void mobsTrapped() { assertTrue(TrapRules.canTrap(false, false, true, false)); }
@Test void creativeNotTrapped() { assertFalse(TrapRules.canTrap(true, true, true, false)); }
@Test void playersSafeWithoutPvp() { assertFalse(TrapRules.canTrap(true, false, false, false)); }
@Test void dragonNotTrapped() { assertFalse(TrapRules.canTrap(false, false, true, true)); }
@Test void touchingCasterSpared() { assertTrue(TrapRules.spared(0.9, 1.0)); assertFalse(TrapRules.spared(1.5, 1.0)); }
// SimpleDomainRulesTest
@Test void holds() { assertTrue(SimpleDomainRules.breaks(0.1, true, 50, 10, 120).isEmpty()); }
@Test void movingBreaks() { assertEquals(Optional.of(Break.MOVED), SimpleDomainRules.breaks(0.4, true, 50, 0, 120)); }
@Test void jumpingBreaks() { assertEquals(Optional.of(Break.LEFT_GROUND), SimpleDomainRules.breaks(0, false, 50, 0, 120)); }
@Test void emptySeBreaks() { assertEquals(Optional.of(Break.NO_SE), SimpleDomainRules.breaks(0, true, 0, 0, 120)); }
@Test void wornDown() { assertEquals(Optional.of(Break.WORN_DOWN), SimpleDomainRules.breaks(0, true, 50, 120, 120)); }
@Test void refinementShortensHold() { assertEquals(120, SimpleDomainRules.maxHold(120, 1f)); assertEquals(60, SimpleDomainRules.maxHold(120, 2f)); }
// DomeAccessTest
@Test void lockedFirst() { assertEquals(State.LOCKED, DomeAccess.state(false, 0, false, false, 1f, .8f)); }
@Test void burnoutBeatsReady() { assertEquals(State.BURNOUT, DomeAccess.state(true, 10, false, false, 1f, .8f)); }
@Test void activeShown() { assertEquals(State.ACTIVE, DomeAccess.state(true, 0, true, false, 1f, .8f)); }
@Test void windupShown() { assertEquals(State.WINDUP, DomeAccess.state(true, 0, false, true, 1f, .8f)); }
@Test void backlashWhenShort() { assertEquals(State.BACKLASH, DomeAccess.state(true, 0, false, false, .5f, .8f)); }
@Test void readyWhenEnough() { assertEquals(State.READY, DomeAccess.state(true, 0, false, false, .8f, .8f)); }
```

Codec tests: `DefinitionCodecTest.domeDefaults` (only `icon` given → every default above),
`DefinitionCodecTest.domeFull` (every key read), `basicsSimpleDomainDefaults`; `SpiritServerConfigTest.burnoutDefault`
(3000, and present in the written default file); `SpiritDataCodecTest.oldSaveLoads` (NBT/JSON without the two new keys →
unlocked false, burnout 0) and `roundTrip` (true, 1234 survive).

- [ ] **Step 2: Run to verify they fail** — `./gradlew test` → compile errors naming the missing classes.
- [ ] **Step 3: Implement** the signatures above. `DomeShape.shell` iterates the bounding cube once; `DomeShape.contains`
  measures from the feet-level centre. `DomeCost`: `cost = costFraction × maxSe`; if `se ≥ cost` → `se − cost`, 0;
  else `seAfter 0`, `healthLoss = ceil((cost − se) / maxSe × 100 / pctPerHp)`. Update `sensory_void.json` to list every key
  explicitly and `basics.json` with the `simple_domain` block.
- [ ] **Step 4: Run** `./gradlew test` → all green (previous 60 + new).
- [ ] **Step 5: Commit** `feat: dome data, Simple Domain basics, and the pure dome rules`.

### Task 2: Barrier block, shell placement and crash-safe restore

**Files:**
- Create: `src/main/java/dev/spiritarts/block/DomeBarrierBlock.java`, `registry/ModBlocks.java`,
  `dome/BarrierSnapshot.java`, `dome/SnapshotStore.java`, `dome/Replacement.java`, `dome/DomeProtection.java`
- Create: `src/main/java/dev/spiritarts/mixin/{ExplosionMixin,PistonHandlerMixin}.java`; register in `spiritarts.mixins.json`
- Modify: `SpiritArts.java` (register blocks, SERVER_STARTED restore, block-break event)
- Create resources: `blockstates/dome_barrier.json`, `models/block/dome_barrier.json` (no model, `"textures": {"particle": "minecraft:block/black_concrete"}`), lang `block.spiritarts.dome_barrier`
- Test: `src/test/java/dev/spiritarts/dome/{ReplacementTest,BarrierSnapshotTest}.java`

**Interfaces:**
- Consumes: `DomeShape.shell`.
- Produces:
  - `DomeBarrierBlock` — `BlockRenderType.INVISIBLE`, full collision, hardness −1, blast resistance 3_600_000, no drops,
    not pistons-movable (`PistonBehavior.BLOCK`), `isTransparent` true, never replaceable.
  - `Replacement.decide(boolean isAir, boolean replaceable, boolean isFluidSource, boolean hasBlockEntity) -> Action`,
    `enum Action { PLACE, PROTECT }`: air / replaceable (plants, snow layer, fluids) → PLACE; anything else → PROTECT.
  - `record BarrierSnapshot(UUID domeId, RegistryKey<World> world, Map<BlockPos, NbtCompound> replaced)` —
    each entry stores `NbtHelper.fromBlockState(state)` plus optional `"be"` block-entity NBT; `toNbt()/fromNbt(..)`.
  - `SnapshotStore extends PersistentState` on the overworld (`"spiritarts_domes"`): `put(BarrierSnapshot)`,
    `remove(UUID)`, `all()`; `static SnapshotStore get(MinecraftServer)`.
  - `DomeProtection.isProtected(World, BlockPos) -> boolean` (true for positions on an active dome's shell, from
    `DomeManager` in Task 3; until then backed by a `Set<BlockPos>` per world that Task 3 fills).
  - `DomeProtection.restoreAll(MinecraftServer)` — puts every stored snapshot back (block state, block entity NBT) and
    clears the store; called on SERVER_STARTED (crash recovery) and SERVER_STOPPING.

- [ ] **Step 1: Failing tests** — `ReplacementTest`: `airPlaces`, `plantsAndSnowPlace` (replaceable → PLACE),
  `waterAndLavaPlace` (fluid source → PLACE), `stoneProtected`, `chestProtected` (has block entity → PROTECT even if
  replaceable is false). `BarrierSnapshotTest.roundTrip`: build a snapshot with two entries (raw `NbtCompound`s with a
  `"Name"` string and one with a `"be"` tag), `fromNbt(toNbt())` equals the original.
- [ ] **Step 2: Run** → compile failure.
- [ ] **Step 3: Implement.** Block protection: `PlayerBlockBreakEvents.BEFORE` returns false when protected;
  `ExplosionMixin` removes protected positions from the list of blocks to destroy (inject at the head of
  `Explosion.affectWorld(boolean)` and filter `getToDestroy()`); `PistonHandlerMixin` makes `PistonHandler.calculatePush()`
  return false when any moved position is protected. If a Yarn name differs in 1.21.1, target the method that fills or
  reads the destroy list / move list — log the substitution as a ruling.
- [ ] **Step 4: Run** `./gradlew test build` → green, no warnings.
- [ ] **Step 5: Commit** `feat: dome barrier block and crash-safe shell snapshots`.

### Task 3: Dome types and the DomeManager (open, enforce, close, Burnout)

**Files:**
- Create: `src/main/java/dev/spiritarts/dome/{DomeType,DomeBehavior,DomeTypes,ActiveDome,CloseReason,DomeManager}.java`
- Modify: `SpiritArts.java` (tick, death, disconnect, dimension change, stop), `energy/SpiritTicker.java` (tick Burnout),
  `technique/TechniqueManager.java` (Burnout blocks ACTIVATE; starting Burnout calls `disableAllToggles`)
- Test: `src/test/java/dev/spiritarts/dome/{CloseReasonTest,ActiveDomeTest}.java`

**Interfaces:**
- Consumes: Task 1 rules, Task 2 snapshot/protection, `Targeting`, `SpiritEnergy`, `SpiritServerConfig.burnoutTicks()`.
- Produces:
  - `record DomeType<P>(Identifier id, MapCodec<P> paramsCodec, DomeBehavior<P> behavior)`; `DomeTypes.register/get`.
  - `interface DomeBehavior<P>`: `default void onOpen(ActiveDome d, P p)`, `default void tick(ActiveDome d, P p)`,
    `void applySureHit(ActiveDome d, LivingEntity victim, P p)` (called each tick for every trapped entity the sure-hit
    reaches), `default void onClose(ActiveDome d, CloseReason r, P p)`,
    `default boolean burnoutAfter(CloseReason r) { return true; }`.
  - `enum CloseReason { TIMEOUT, CLOSED_EARLY, BROKEN_FROM_OUTSIDE, LOST_CLASH, CASTER_DOWN, CASTER_LEFT, RULE, SERVER_STOP }`
    with `static CloseReason forCasterEvent(Event e)` (`enum Event { DIED, DISCONNECTED, CHANGED_DIMENSION }` → DOWN, LEFT, LEFT).
  - `final class ActiveDome`: `UUID id`, `UUID owner`, `ServerWorld world`, `Vec3d center`, `BlockPos centerPos`,
    `DomeDefinition definition` (copied at cast — reload-safe), `ResolvedDomeType type`, `int ticks`, `float wallHp`,
    `float clashStrength`, `Set<UUID> trapped`, `Map<UUID,Integer> exposure`, `@Nullable ActiveDome clashWith`,
    `boolean nested` (true for the newer dome in a clash), `BarrierSnapshot snapshot`.
  - `DomeManager.open(ServerPlayerEntity caster, ResolvedDome dome) -> ActiveDome`; `close(ActiveDome, CloseReason)`;
    `activeOf(ServerPlayerEntity) -> Optional<ActiveDome>`; `domesAt(ServerWorld, Vec3d) -> List<ActiveDome>`;
    `isTrapped(LivingEntity) -> boolean`; `sureHitReaches(ActiveDome, LivingEntity) -> boolean` (not owner, trapped, not
    clashing, not `TrapRules.spared`, not inside a Simple Domain — hook filled by Task 8); `tick(MinecraftServer)`.
- Behaviour to implement in `DomeManager`:
  - **open:** trap every living entity with `DomeShape.contains` and `TrapRules.canTrap` (pvp from
    `server.isPvpEnabled()`, dragon = `EnderDragonEntity`); for each `DomeShape.shell` offset apply `Replacement.decide`:
    PLACE → snapshot (state + block-entity NBT), set `dome_barrier` with flag 2 (no neighbour drops), PROTECT → add to
    the protected set. Save snapshot to `SnapshotStore` before placing anything. Call `onOpen`.
  - **enforce (every tick):** trapped entities outside `contains` → teleport back to their last inside position;
    untrapped entities inside → teleport to their last outside position (covers pearls, chorus fruit, `/tp`); zero their
    velocity on correction. Store last-good positions per entity in `ActiveDome`.
  - **sure-hit:** for each trapped entity where `sureHitReaches` → `exposure++`, `behavior.applySureHit`.
  - **close:** restore snapshot, remove from store, clear protection, run `onClose`, start Burnout on the owner
    (`data.setBurnoutTicks(config.burnoutTicks())`, `TechniqueManager.disableAllToggles`) when `burnoutAfter(reason)`,
    sync. Server stop closes every dome with SERVER_STOP (no Burnout change needed; restore matters).
  - Ends: `ticks ≥ definition.maxDurationTicks()` → TIMEOUT; owner death/disconnect/dimension change → `forCasterEvent`.
- Burnout: `SpiritTicker` counts it down; `TechniqueManager.handleInput` ACTIVATE → `deny` while `burnoutTicks > 0`.
- [ ] **Step 1: Failing tests** — `CloseReasonTest.casterEventsMap` (DIED→CASTER_DOWN, DISCONNECTED→CASTER_LEFT,
  CHANGED_DIMENSION→CASTER_LEFT); `ActiveDomeTest.keepsCastDefinition` (construct with a definition, then build a new
  `SpiritDefinitions` with a different radius — the dome's `definition().radius()` is unchanged) and
  `exposureCounts` (`addExposure(uuid)` ×3 → 3).
- [ ] **Step 2–4:** run red, implement, run `./gradlew test build` green.
- [ ] **Step 5: Commit** `feat: dome manager — open, wall enforcement, close and Burnout`.

### Task 4: Casting — unlock, hand sign, cost, alert, sync

**Files:**
- Modify: `technique/TechniqueManager.java` (ULTIMATE), `command/SpiritCommand.java`, `network/SyncSpiritPayload.java`,
  `client/ClientSpiritState.java`, `client/SpiritHud.java`, `alert/Alerts.java`, `SpiritArts.java` (damage event),
  `registry/ModSounds.java`, `assets/spiritarts/sounds.json`, lang
- Create: `src/main/java/dev/spiritarts/dome/DomeCasting.java`
- Test: `src/test/java/dev/spiritarts/network/SyncSpiritPayloadTest.java`

**Interfaces:**
- Consumes: `DomeManager`, `DomeCost`, `DomeAccess`, `Alerts.broadcast(player, verbKey, subtitleKey)`.
- Produces:
  - `DomeCasting.press(ServerPlayerEntity)`: own dome active → `close(CLOSED_EARLY)`; locked / Burnout / picking → `deny`;
    else start wind-up (runtime `SpiritData.windupTicks`); particles `PIXEL_SHARD` spiralling in + `ModSounds.DOME_WINDUP`.
  - `DomeCasting.onDamaged(ServerPlayerEntity)` — any damage during wind-up cancels it, plays deny sound, no cost
    (`ServerLivingEntityEvents.AFTER_DAMAGE`).
  - On wind-up end: `DomeCost.of(...)`; set SE; apply `healthLoss` as damage from `damageSources().magic()` (Totem works,
    can kill); if the caster died, stop. Else `DomeManager.open`, `Alerts.broadcast(player, "alert.spiritarts.expands",
    "dome.spiritarts.<path>")`, sound `DOME_EXPAND` for everyone within 64 blocks.
  - `/spirit dome unlock|lock <targets>` (op level 2) sets `domeUnlocked`.
  - `SyncSpiritPayload` gains `byte domeState` (`DomeAccess.State.ordinal()`), `int burnoutTicks`, `int domeTicksLeft`.
  - `ClientSpiritState.DomeState` replaced by `DomeAccess.State`; HUD dome slot draws: LOCKED hidden; READY normal;
    BACKLASH red-tinted; WINDUP pulsing; ACTIVE lit with a draining veil (`domeTicksLeft / maxDuration`); BURNOUT the
    existing `hud/dome_burnout` sprite with a veil (`burnoutTicks / config`).
  - Sound events: `dome_windup`, `dome_expand`, `dome_close`, `dome_shatter`, `wall_crack`, `simple_domain_up`,
    `simple_domain_break` (vanilla audio: beacon.activate, wither.spawn at low volume, beacon.deactivate, glass break,
    chain hit, amethyst chime, glass break high pitch — pitch in sounds.json).
  - Lang: `alert.spiritarts.expands` = "Expands".
- [ ] **Step 1: Failing test** `SyncSpiritPayloadTest.roundTripsDomeFields` (encode/decode keeps state, burnout, ticks left).
- [ ] **Step 2–4:** red, implement, green (`./gradlew test build`).
- [ ] **Step 5: Commit** `feat: casting a dome — hand sign, cost, Backlash, alert and HUD`.

### Task 5: Sure-hit and Sensory Void

**Files:**
- Create: `src/main/java/dev/spiritarts/dome/sensory/{SensoryVoidBehavior,SensoryVoidParams}.java`,
  `registry/OverloadedEffect.java`
- Modify: `registry/ModEffects.java`, `combat/Targeting.java`, the three spatial ability behaviours,
  `mixin/LivingEntityMixin.java` or a new `MobEntityMixin.java` (skip AI while overloaded), `SpiritArts.java`
  (attack/use callbacks), `client/SpiritHud.java` (overload overlay), lang, ArtGenerator (`textures/gui/overload.png`
  white-noise star tile, `textures/mob_effect/overloaded.png`)
- Test: `src/test/java/dev/spiritarts/dome/sensory/SensoryVoidParamsTest.java`, `combat/LockOnTest.java`

**Interfaces:**
- Consumes: `DomeBehavior`, `DomeManager.sureHitReaches`, `Linger.ticks`, `TrapRules.spared`.
- Produces:
  - `record SensoryVoidParams(double spareRadius, int lingerMaxTicks, int lingerDivisor)` — defaults 1.0, 200, 3.
  - `spiritarts:overloaded` status effect: movement speed −100% (multiply total), jump strength −100%, attack damage
    −100%; while present: `AttackEntityCallback`, `AttackBlockCallback`, `UseItemCallback`, `UseBlockCallback`,
    `UseEntityCallback` return FAIL; ability input denied; mobs skip AI (`MobEntity.tickNewAi` cancelled) and lose velocity.
  - `SensoryVoidBehavior.applySureHit` gives `overloaded` for 2 ticks (refreshed every tick); `onClose` gives each
    victim `Linger.ticks(exposure)` more.
  - `Targeting.sureHitTargets(ServerPlayerEntity caster) -> List<LivingEntity>` (empty unless caster's dome is up and not
    clashing); `Targeting.lockOn(Vec3d eye, Vec3d look, List<Vec3d> candidates) -> int` index of the candidate inside a
    90° cone with the smallest distance, else the nearest overall, else −1 (pure, testable).
  - Abilities: area abilities (Repulse, Infinity Barrier) add every `sureHitTargets` entity to their target set;
    Attract aims its orb at the `lockOn` target when `sureHitTargets` is non-empty.
  - Client: overlay `gui/overload.png` drawn full-screen at 35% alpha with a slow scroll while the local player has
    `overloaded`.
- [ ] **Step 1: Failing tests** — `SensoryVoidParamsTest.defaults` (empty JSON → 1.0, 200, 3);
  `LockOnTest.prefersInCone` (one candidate behind closer, one ahead farther → ahead), `fallsBackToNearest`
  (none in cone → nearest), `noneMeansMinusOne`.
- [ ] **Step 2–4:** red, implement, green.
- [ ] **Step 5: Commit** `feat: sure-hit targeting and Sensory Void paralysis`.

### Task 6: Domain clash

**Files:**
- Modify: `dome/DomeManager.java`, `dome/ActiveDome.java`, `SpiritArts.java` (damage on a clashing caster)
- (Client view sync comes in Task 7; this task is server logic only.)
- Test: `src/test/java/dev/spiritarts/dome/ClashSetupTest.java`

**Interfaces:**
- Consumes: `ClashMath`, `DomeShape.contains`.
- Produces:
  - `DomeManager.findClashPartner(ServerWorld, Vec3d center, int radius) -> Optional<ActiveDome>`: any dome whose centre
    is closer than the sum of radii, or which has the caster trapped.
  - `static Set<UUID> ClashSetup.nestedTrapped(Set<UUID> newerInRange, Set<UUID> olderTrapped, UUID olderOwner)` —
    intersection, plus the older dome's owner.
  - On open with a partner: the newer dome is `nested` — **places no blocks** (empty snapshot), uses the older wall;
    both `clashStrength = ClashMath.START`; both sure-hits off (`sureHitReaches` false while `clashWith != null`).
  - Each tick: `strength −= ClashMath.wearPerTick(other.definition.refinement(), otherOwnerSeFraction)`; damage dealt to
    a clashing caster by anyone → their dome `−= ClashMath.HIT_WEAR`. At ≤ 0 → `close(LOST_CLASH)`; the partner's
    `clashWith` clears so its sure-hit resumes at once. If the older dome closes first, the nested dome becomes the
    sole dome: it places its own shell then (snapshot saved before placing).
- [ ] **Step 1: Failing tests** — `ClashSetupTest.nestedIsIntersection` (newer {a,b,c}, older {b,c,d}, owner o →
  {b,c,o}); `ClashSetupTest.nestedPlacesNothing` (`ActiveDome` built as nested has an empty snapshot).
- [ ] **Step 2–4:** red, implement, green.
- [ ] **Step 5: Commit** `feat: domain clashes — sure-hits off, barriers wear down`.

### Task 7: Seeing the dome — view sync, renderer, breaking in from outside

**Files:**
- Create: `network/DomeViewPayload.java`, `client/render/DomeRenderer.java`, `client/ClientDomes.java`,
  `mixin/ProjectileEntityMixin.java`
- Modify: `network/SpiritNetworking.java`, `client/SpiritArtsClient.java`, `dome/DomeManager.java`, `SpiritArts.java`
  (AttackBlockCallback), ArtGenerator (`textures/dome/shell.png` 64×64 near-black with faint purple sheen,
  `textures/dome/sensory_void.png` 64×64 black with scattered 1–2 px stars), `client/SpiritHud.java` (clash bar)
- Test: `src/test/java/dev/spiritarts/network/DomeViewPayloadTest.java`, `dome/WallDamageTest.java`

**Interfaces:**
- Produces:
  - `record DomeViewPayload(List<View> domes)`; `record View(UUID id, Identifier type, Vec3d center, float radius,
    boolean inside, float clashOwn, float clashOther)` — sent to each player every 5 ticks for domes within 128 blocks,
    and immediately on open/close. `inside` = that player is trapped in or owns it.
  - `ClientDomes` holds the latest views; `DomeRenderer` (WorldRenderEvents.AFTER_TRANSLUCENT) draws each dome as a
    32×32-segment full sphere through a Veil render type (`assets/spiritarts/pinwheel/rendertypes/dome.json`) with a
    Veil shader (`pinwheel/shaders/program/dome.json`): outside → outward faces, near-black with a faint sheen;
    inside → inward faces with the type's interior (Sensory Void: black with drifting stars, animated by
    `VeilRenderTime`), covering the whole view since the sphere surrounds the player.
  - HUD: while the local player owns a clashing dome, a 2-colour pixel bar (own blue, other red) above the hotbar,
    sprites `hud/clash_bar_bg`, `hud/clash_bar_own`, `hud/clash_bar_other`.
  - `static float WallDamage.amount(boolean projectile, float attackDamage)` — projectile 4, melee = attack damage
    (min 1). `DomeManager.damageWall(ServerWorld, BlockPos, Entity attacker, float amount)`: only if the attacker is not
    trapped in / owner of that dome; crack particles + `WALL_CRACK`; at ≤ 0 `close(BROKEN_FROM_OUTSIDE)` with
    `DOME_SHATTER`. Hooks: `AttackBlockCallback` on a protected/barrier position; `ProjectileEntityMixin` at the head of
    `onBlockHit` when the hit position is protected/barrier.
- [ ] **Step 1: Failing tests** — `DomeViewPayloadTest.roundTrip`; `WallDamageTest.projectileFlat` (4),
  `meleeUsesAttack` (7 → 7), `meleeMinimumOne` (0 → 1).
- [ ] **Step 2–4:** red, implement, green.
- [ ] **Step 5: Commit** `feat: dome rendering, clash bar, and breaking a dome from outside`.

### Task 8: Simple Domain

**Files:**
- Create: `src/main/java/dev/spiritarts/combat/SimpleDomain.java`
- Modify: `network/ReinforcePayload.java` handling (crouch + hold), `combat/Reinforcement.java` (off while Simple Domain
  is up), `dome/DomeManager.java` (`sureHitReaches` consults Simple Domains), `energy/SpiritTicker.java`,
  `network/SyncSpiritPayload.java` (+ `boolean simpleDomain`), `client/ClientSpiritState.java`, client particles,
  `client/screen/ScreenPages.java` (Basics entry), lang
- Test: `src/test/java/dev/spiritarts/combat/SimpleDomainCircleTest.java`

**Interfaces:**
- Consumes: `SimpleDomainRules`, `BasicsDefinition.simpleDomain()`.
- Produces:
  - Server: holding Reinforce while sneaking and on the ground raises Simple Domain (anchor = feet position); while up:
    drain `drainPerTick` (not in creative), Reinforcement suppressed, white ring of `PIXEL_SHARD` particles at the radius
    every 4 ticks. Each tick `SimpleDomainRules.breaks(moved, onGround, se, heldUnderPressure, maxHold)` where
    `heldUnderPressure` counts only ticks spent trapped in an enemy dome whose sure-hit is active and
    `maxHold = SimpleDomainRules.maxHold(holdTicks, strongest enemy refinement)`; on a break play
    `SIMPLE_DOMAIN_BREAK`, 20-tick re-raise cooldown (60 if WORN_DOWN). Releasing either key lowers it quietly.
  - `SimpleDomain.protects(ServerWorld, Vec3d pos) -> boolean` — inside any raised circle (horizontal distance ≤ radius,
    |dy| ≤ 2). `DomeManager.sureHitReaches` returns false when it protects the victim.
  - Usable during Burnout and without a technique dome.
  - Basics page entry `basics.spiritarts.simple_domain` with `.stats` "{radius} blocks · {drain} SE/s · holds {hold} s
    against a refinement-1 dome" and `.desc` explaining: crouch + hold Reinforce; stops a dome's sure-hit inside the
    circle; can't move or jump; strong domes break it faster.
- [ ] **Step 1: Failing test** `SimpleDomainCircleTest` — pure `SimpleDomain.inside(Vec3d anchor, double radius,
  Vec3d pos)`: (2,0,0) inside 2.5; (3,0,0) outside; (0,3,0) outside (|dy| > 2).
- [ ] **Step 2–4:** red, implement, green.
- [ ] **Step 5: Commit** `feat: Simple Domain — the counter to a dome's sure-hit`.

### Task 9: Technique screen text and art

**Files:**
- Modify: `client/screen/ScreenPages.java` (dome entry), `assets/spiritarts/lang/en_us.json`, `tools/art/ArtGenerator.java`
  (any sprite not yet drawn by Tasks 5, 7), generated PNGs
- Test: `client/screen/DescriptionFormatterTest.java` addition

**Interfaces:**
- Produces:
  - Dome entry meta: LOCKED shows "Locked" (red) until `domeUnlocked`; otherwise "{percent}% of max SE · {radius} blocks
    · up to {seconds} s".
  - `dome.spiritarts.sensory_void.desc` rewritten to cover: 1 s hand sign a hit cancels; traps everything within
    {radius} blocks for up to {seconds} s; your abilities can't miss anyone trapped; everyone trapped is paralysed except
    anyone touching you; paralysis lingers 1 s per 3 s inside (max {linger} s); press G again to close early; walls can't
    be broken from inside but {wall} damage from outside shatters it; costs {percent}% of max SE, shortfall paid at 1
    heart-half per {backlash}%; afterwards Burnout disables your technique for {burnout} min.
  - New placeholders filled from `ClientInfo.Dome` and the synced config burnout (add `burnoutTicks` to
    `DefinitionsSyncPayload`).
- [ ] **Step 1: Failing test** `DescriptionFormatterTest.domeDescriptionHasNoLeftoverPlaceholders` — fill the English
  dome description with the Sensory Void values; result contains no `{`.
- [ ] **Step 2–4:** red, implement, green; run ArtGenerator, check sizes verified.
- [ ] **Step 5: Commit** `feat: dome and Simple Domain explained in the technique screen`.

### Task 10: Integration pass

**Files:** whatever the checks below touch.

- [ ] **Step 1:** `./gradlew clean test build --warning-mode all` → 0 warnings, all tests green.
- [ ] **Step 2:** `runClient` boot to the title screen; log has no Spirit Arts errors.
- [ ] **Step 3:** Hand the owner the in-game checklist: `/spirit dome unlock @s`, cast near zombies (hand sign, card,
  paralysis, linger), close early with G, Burnout countdown, cast with 20% SE (Backlash), cast in water and a cave
  (blocks restored), quit to title mid-dome and reload (restored), second player or `/execute as` clash, hit the wall from
  outside until it shatters, Simple Domain inside an enemy dome (holds ~6 s, jumping breaks it).
- [ ] **Step 4: Commit** `chore: project 2 integration fixes` (only if anything changed).
