# Project 1 — Foundation & Presentation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn the Spirit Arts prototype into a data-driven, vanilla-styled mod: techniques/abilities/basics defined in datapacks, an Origins-style technique picker with an awakening ceremony, a text-free pixel-art HUD, and a blocky visual identity for every ability.

**Architecture:** Keep the working core (SE attachment, networking, Soul Strike mixins, cooldown/toggle manager, Targeting). Ability *behaviour* stays in Java, registered as `AbilityType`s with a params codec; all numbers, icons and text live in datapack JSON loaded by a reload listener into an immutable `SpiritDefinitions` snapshot, which the server syncs to clients as display-ready info. Client code (screens, HUD, renderers, particles) lives only in `dev.spiritarts.client`.

**Tech Stack:** Java 21, Minecraft 1.21.1, Fabric Loader 0.17.3, Fabric API 0.116.7+1.21.1, Yarn 1.21.1+build.3, Loom 1.11.8, Gradle 8.14.3 wrapper, JUnit 5 via `fabric-loader-junit`.

**Spec:** `docs/superpowers/specs/2026-12-14-spirit-arts-revamp-design.md` (section 5 + section 10 calls). Read it before starting.

All paths below are relative to the `spirit-arts/` project root. Java sources live in `src/main/java/dev/spiritarts/`, abbreviated `java/`; resources in `src/main/resources/`, abbreviated `res/`; tests in `src/test/java/dev/spiritarts/`, abbreviated `test/`.

## Global Constraints

- Minecraft 1.21.1 / Fabric only; no dependencies beyond Fabric API (test-only `fabric-loader-junit` allowed).
- No text drawn on the in-game HUD.
- Vanilla look: GUI sprite atlas (`textures/gui/sprites/...`), vanilla font, vanilla button/tooltip rendering; no smooth gradients.
- Every texture is a plain PNG that can be replaced without code changes; every sound is a mod sound event in `sounds.json`.
- Server-authoritative: clients send only key presses and menu choices.
- No class outside `dev.spiritarts.client` (and `dev.spiritarts.mixin.client`, if added) may import `net.minecraft.client.*`.
- Ability behaviour and numbers stay as in the prototype; only where they live changes. Prototype numbers become JSON defaults.
- `config/spiritarts.json` holds server-owner values only: `awakening_xp` (100), `abilities_break_blocks` (true).
- Commit messages end with `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. **Broken datapack file** (typo'd ability id, 2 abilities instead of 3, bad param type): server still starts; the bad technique/ability is skipped with one clear log line naming the file; a player holding that technique gets the picker instead of a crash. → test in Task 4.
2. **`/reload` mid-play** with an active Infinity Barrier and changed numbers: the toggle keeps running with the new numbers, clients' tooltips update, nobody is disconnected. → test in Task 4 (snapshot swap keeps ids stable) + manual check in Task 14.
3. **Leaving or dying with the picker open:** state is cleared on disconnect, picker reopens on next join/respawn, no lingering invulnerability once a technique is chosen. → test in Task 7.
4. **Small window / max GUI scale (scaled 320×240) with air bubbles and a mount:** HUD pieces never overlap each other or vanilla bars; technique screen fits. → tests in Tasks 10 and 11.
5. **Dedicated server:** no client class is loaded on the server. → `ClientIsolationTest` in Task 0.

---

### Task 0: Repository, test harness and client-isolation guard

**Files:**
- Create: `.gitignore`, `test/ClientIsolationTest.java`
- Modify: `build.gradle`

**Interfaces:**
- Produces: `./gradlew test` runs JUnit 5 with Minecraft classes on the classpath.

- [ ] **Step 1:** `git init` in `spirit-arts/`; `.gitignore` with `.gradle/`, `build/`, `run/`, `out/`, `*.iml`, `.idea/`. Commit the current prototype as the baseline ("chore: baseline prototype").
- [ ] **Step 2:** In `build.gradle` add `testImplementation "net.fabricmc:fabric-loader-junit:${project.loader_version}"` and `test { useJUnitPlatform() }`.
- [ ] **Step 3: Write `ClientIsolationTest.commonCodeNeverImportsClient`** — walks `src/main/java/dev/spiritarts`, skips paths containing `/client/`, and asserts no file contains `import net.minecraft.client`. Also asserts no common file imports `dev.spiritarts.client`.
- [ ] **Step 4:** Run `./gradlew test` → PASS (prototype already complies).
- [ ] **Step 5:** Commit "test: add junit harness and client isolation guard".

### Task 1: Definition records and codecs

**Files:**
- Create: `java/data/AbilityDefinition.java`, `java/data/TechniqueDefinition.java`, `java/data/DomeDefinition.java`, `java/data/BasicsDefinition.java`
- Test: `test/data/DefinitionCodecTest.java`

**Interfaces:**
- Produces:
  - `record AbilityDefinition(Identifier type, float seCost, int cooldownTicks, float drainPerTick, Identifier icon, JsonObject params)`; `static Codec<AbilityDefinition> CODEC`; `boolean isToggle()` = `drainPerTick > 0`. `params` defaults to empty object; `drain_per_tick` defaults to 0.
  - `record TechniqueDefinition(List<Identifier> abilities, Identifier ultimate, Identifier icon)`; `CODEC` rejects lists whose size ≠ 3 (`Codec.list(...).validate(...)`).
  - `record DomeDefinition(Identifier icon, float seCostFraction)`; `se_cost_fraction` default 0.8.
  - `record BasicsDefinition(Energy energy, Reinforcement reinforcement, SoulStrike soulStrike)` with nested records, every field `optionalFieldOf` with the prototype default; `static BasicsDefinition DEFAULT`:
    - `Energy(maxSe 1000, baseRegenPerTick 0.5, zoneRegenMultiplier 3.0)`
    - `Reinforcement(drainPerTick 1.5, attackBonus 0.35, jumpBonus 0.5, safeFallBonus 4.0, damageReduction 0.30)`
    - `SoulStrike(windowTicks 3.0, randomChance 0.01, minCharge 0.9, exponent 1.6, floorMultiplier 2.5, seRestoreFraction 0.20, zoneDurationTicks 1200)`
  - JSON keys are snake_case (`se_cost`, `cooldown_ticks`, `drain_per_tick`, `max_se`, `window_ticks`, …).

- [ ] **Step 1: Write tests** (decode via `JsonOps.INSTANCE`):
  - `abilityDecodesWithDefaults`: `{"type":"spiritarts:repulse","se_cost":120,"cooldown_ticks":160,"icon":"spiritarts:icon/ability/repulse"}` → `drainPerTick()==0`, `isToggle()==false`, `params().size()==0`.
  - `techniqueRejectsTwoAbilities`: 2-element `abilities` → `result.error().isPresent()`.
  - `domeDefaultsCost`: `{"icon":"spiritarts:icon/dome/sensory_void"}` → `seCostFraction()==0.8f`.
  - `emptyBasicsEqualsDefault`: `{}` → equals `BasicsDefinition.DEFAULT`; `DEFAULT.soulStrike().windowTicks()==3.0f`.
- [ ] **Step 2:** Run `./gradlew test --tests '*DefinitionCodecTest'` → FAIL (classes missing).
- [ ] **Step 3:** Implement the four records with `RecordCodecBuilder`.
- [ ] **Step 4:** Run tests → PASS.
- [ ] **Step 5:** Commit "feat: datapack definition records".

### Task 2: Ability types and typed params

**Files:**
- Create: `java/ability/AbilityType.java`, `java/ability/AbilityTypes.java`, `java/ability/AbilityBehavior.java`, `java/ability/ToggleBehavior.java`, `java/ability/ResolvedAbility.java`, `java/ability/spatial/RepulseParams.java`, `AttractParams.java`, `InfinityBarrierParams.java`
- Test: `test/ability/ParamsCodecTest.java`

**Interfaces:**
- Produces:
  - `interface AbilityBehavior<P> { boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<P> ability); }`
  - `interface ToggleBehavior<P> extends AbilityBehavior<P> { void onTick(ServerPlayerEntity, SpiritData, ResolvedAbility<P>); void onDisable(ServerPlayerEntity, SpiritData, ResolvedAbility<P>); }` (`activate` = enable).
  - `record AbilityType<P>(Identifier id, MapCodec<P> paramsCodec, AbilityBehavior<P> behavior, Function<P, Map<String, String>> placeholders)`; `boolean isToggle()` = `behavior instanceof ToggleBehavior`.
  - `record ResolvedAbility<P>(Identifier id, AbilityDefinition definition, AbilityType<P> type, P params)`; `Map<String,String> placeholders()` = type placeholders plus `cost` (int SE), `cooldown` (seconds, 1 decimal), `drain` (SE/s, int).
  - `final class AbilityTypes { static <P> AbilityType<P> register(AbilityType<P>); @Nullable static AbilityType<?> get(Identifier); }` — static map, duplicate id throws.
  - Params with prototype values as defaults:
    - `RepulseParams(radius 7.0, damage 5.0, strength 2.2, blockRadius 4, maxBreakHardness 0.35, maxBlocks 48)` → placeholders `radius, damage, block_radius`.
    - `AttractParams(range 16.0, defaultDistance 9.0, lifetimeTicks 70, pullRadius 9.0, crushRadius 2.0, crushDamage 2.5, implodeDamage 7.0)` → `range, pull_radius, crush_damage, implode_damage, duration` (seconds).
    - `InfinityBarrierParams(fieldRadius 5.0, coreRadius 1.1, mobRadius 3.5, blockHitCost 25)` → `field_radius, block_cost`.
  - Behaviour classes are registered in Task 3 (this task only defines types/params).

- [ ] **Step 1: Write tests:** `repulseParamsDefaults` (`{}` → `radius()==7.0`, `maxBlocks()==48`); `repulseParamsOverride` (`{"radius":9}` → 9.0); `placeholdersFormatNumbers` (Repulse defaults → `placeholders` contains `radius=7`, `damage=5`; whole numbers print without `.0`, others with one decimal); `resolvedAddsCommonPlaceholders` (cost 120, cooldown 160 ticks → `cost=120`, `cooldown=8`).
- [ ] **Step 2:** Run → FAIL.
- [ ] **Step 3:** Implement. Number formatting helper `NumberText.of(double)` in `java/ability/NumberText.java`.
- [ ] **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit "feat: ability types with typed params".

### Task 3: Port Spatial Manipulation behaviours

**Files:**
- Create: `java/ability/spatial/RepulseBehavior.java`, `AttractBehavior.java`, `InfinityBarrierBehavior.java`, `java/ability/spatial/SpatialAbilities.java`
- Delete: `java/technique/spatial/*`, `java/technique/Ability.java`, `ToggleAbility.java`, `InnateTechnique.java`, `TechniqueRegistry.java`, `Techniques.java`
- Modify: `java/technique/TechniqueManager.java` (temporarily compile against Task 4's API — do Task 3 and Task 4 back to back; commit after Task 4)

**Interfaces:**
- Consumes: Task 2 types.
- Produces: `SpatialAbilities.init()` registering ability types `spiritarts:repulse`, `spiritarts:attract`, `spiritarts:infinity_barrier`. `InfinityBarrierBehavior.allowDamage(LivingEntity, DamageSource, float)` stays the Fabric `ALLOW_DAMAGE` hook, now reading `blockHitCost` from the player's resolved Infinity ability (look up the active toggle via `SpiritDefinitions`). The gravity-orb logic keeps living in `GravityOrbEffect` until Task 12.

- [ ] **Step 1:** Move each prototype ability's body into its behaviour class, replacing constants with `ability.params().x()`. Behaviour must be identical with default params.
- [ ] **Step 2:** Continue straight into Task 4 (build is red until then).

### Task 4: Datapack loading, validation and the `SpiritDefinitions` snapshot

**Files:**
- Create: `java/data/SpiritDefinitions.java`, `java/data/ResolvedTechnique.java`, `java/data/SpiritDataLoader.java`
- Create data: `res/data/spiritarts/spiritarts/ability/spatial/repulse.json`, `attract.json`, `infinity_barrier.json`; `res/data/spiritarts/spiritarts/technique/spatial_manipulation.json`; `res/data/spiritarts/spiritarts/dome/sensory_void.json`; `res/data/spiritarts/spiritarts/basics.json` (`{}`)
- Modify: `java/technique/TechniqueManager.java`, `java/SpiritArts.java`, `java/energy/SpiritEnergy.java`, `java/command/SpiritCommand.java`
- Test: `test/data/SpiritDefinitionsTest.java`

**Interfaces:**
- Consumes: Tasks 1–3.
- Produces:
  - `record ResolvedTechnique(Identifier id, TechniqueDefinition definition, List<ResolvedAbility<?>> abilities, Identifier domeId, DomeDefinition dome)`; `ResolvedAbility<?> ability(int index)` (floorMod 3).
  - `final class SpiritDefinitions`: `static SpiritDefinitions current()`; `static SpiritDefinitions EMPTY`; `@Nullable ResolvedTechnique technique(Identifier)`; `@Nullable ResolvedAbility<?> ability(Identifier)`; `Collection<ResolvedTechnique> techniques()`; `BasicsDefinition basics()`; and the pure builder
    `static SpiritDefinitions build(Map<Identifier, JsonElement> abilities, Map<Identifier, JsonElement> techniques, Map<Identifier, JsonElement> domes, @Nullable JsonElement basics, Consumer<String> errorLog)`.
  - `SpiritDataLoader` implements `SimpleSynchronousResourceReloadListener` (id `spiritarts:definitions`), finds `spiritarts/ability/**.json`, `spiritarts/technique/**.json`, `spiritarts/dome/**.json`, `spiritarts/basics.json`; ids come from file paths (`spiritarts:spatial/repulse`). Registered for `ResourceType.SERVER_DATA`; swaps the snapshot and, if a server is running, triggers Task 5's sync.
  - `TechniqueManager` works on `ResolvedTechnique`/`ResolvedAbility`; cooldown and toggle keys remain ability ids. A stored technique id that `current()` can't resolve counts as "no technique".
  - Data values equal the prototype: Repulse `se_cost 120, cooldown_ticks 160`; Attract `180, 240`; Infinity Barrier `se_cost 50, drain_per_tick 1.2, cooldown_ticks 80`. Technique abilities in slot order `spiritarts:spatial/repulse`, `spiritarts:spatial/attract`, `spiritarts:spatial/infinity_barrier`; `ultimate` `spiritarts:sensory_void`. Icons: `spiritarts:icon/technique/spatial_manipulation`, `spiritarts:icon/ability/repulse|attract|infinity_barrier`, `spiritarts:icon/dome/sensory_void`.

- [ ] **Step 1: Write tests** for `SpiritDefinitions.build` with in-memory JSON:
  - `validTechniqueResolves`: three valid abilities + technique → `technique(id).abilities().size()==3`, `ability(0).params()` instanceof `RepulseParams`.
  - `unknownAbilityTypeSkipsAbilityAndTechnique`: ability with `"type":"spiritarts:nope"` → that ability and any technique referencing it are absent; `errorLog` received exactly one line per skipped file, containing the file id.
  - `badParamTypeIsSkipped`: Repulse with `"params":{"radius":"far"}` → skipped with an error line.
  - `missingDomeSkipsTechnique`.
  - `missingBasicsUsesDefault`: `basics == null` → `basics()==BasicsDefinition.DEFAULT`.
  - `rebuildKeepsIds`: building twice with changed numbers yields the same ability ids with new numbers (guards `/reload` with active toggles).
- [ ] **Step 2:** Run → FAIL.
- [ ] **Step 3:** Implement `build`, the loader, the data files, and refactor `TechniqueManager`/`SpiritEnergy.sync`/`SpiritCommand` (suggestions from `current().techniques()`).
- [ ] **Step 4:** Run `./gradlew test build` → PASS.
- [ ] **Step 5:** Commit "feat: data-driven techniques and abilities" (includes Task 3).

### Task 5: Definitions sync to clients

**Files:**
- Create: `java/network/DefinitionsSyncPayload.java`, `java/network/ClientInfo.java` (records only), `java/client/ClientDefinitions.java`
- Modify: `java/network/SpiritNetworking.java`, `java/SpiritArts.java`, `java/client/SpiritArtsClient.java`
- Test: `test/network/DefinitionsSyncPayloadTest.java`

**Interfaces:**
- Consumes: `SpiritDefinitions`.
- Produces:
  - `ClientInfo.Ability(Identifier id, Identifier icon, float seCost, int cooldownTicks, float drainPerTick, boolean toggle, Map<String,String> placeholders)`
  - `ClientInfo.Technique(Identifier id, Identifier icon, List<Identifier> abilities, Identifier domeId)`
  - `ClientInfo.Dome(Identifier id, Identifier icon, float seCostFraction)`
  - `record DefinitionsSyncPayload(List<ClientInfo.Technique>, List<ClientInfo.Ability>, List<ClientInfo.Dome>, BasicsDefinition basics)`, codec built with `PacketCodecs.codec(...)` from each record's `Codec`; `static DefinitionsSyncPayload from(SpiritDefinitions)`.
  - `ClientDefinitions`: `static @Nullable ClientInfo.Technique technique(Identifier)`, `ability(Identifier)`, `dome(Identifier)`, `List<ClientInfo.Technique> techniques()`, `BasicsDefinition basics()`; reset on disconnect.
  - Sent on `ServerPlayConnectionEvents.JOIN` (before the first SE sync) and to all players on `ServerLifecycleEvents.END_DATA_PACK_RELOAD`.

- [ ] **Step 1: Write `roundTripPreservesEverything`**: build a payload with one of each record (placeholders `{"radius":"7"}`), encode into a `PacketByteBuf(Unpooled.buffer())`, decode, assert `equals`.
- [ ] **Step 2:** Run → FAIL. **Step 3:** Implement + wire. **Step 4:** `./gradlew test build` → PASS.
- [ ] **Step 5:** Commit "feat: sync definitions to clients".

### Task 6: Basics from data + server config file

**Files:**
- Create: `java/config/SpiritServerConfig.java`
- Modify: `java/SpiritConfig.java` (keep only `SYNC_INTERVAL_TICKS`), `java/energy/SpiritTicker.java`, `java/energy/SpiritData.java`, `java/combat/Reinforcement.java`, `java/combat/SoulStrike.java`, `java/ability/spatial/RepulseBehavior.java`
- Test: `test/config/SpiritServerConfigTest.java`

**Interfaces:**
- Produces: `record SpiritServerConfig(int awakeningXp, boolean abilitiesBreakBlocks)`, `DEFAULT = (100, true)`, `static SpiritServerConfig load(Path file)` (missing file → writes pretty-printed defaults and returns `DEFAULT`; malformed → logs and returns `DEFAULT` without overwriting), `static SpiritServerConfig current()`. Loaded on `SERVER_STARTING` from `FabricLoader.getInstance().getConfigDir().resolve("spiritarts.json")`.
- `SpiritData.createDefault()` uses `SpiritDefinitions.current().basics().energy().maxSe()`. All former `SpiritConfig` balance constants are read from `basics()`.

- [ ] **Step 1: Write tests** (JUnit `@TempDir`): `missingFileWritesDefaults` (returns DEFAULT, file now exists and contains `"awakening_xp": 100`); `partialFileFillsDefaults` (`{"awakening_xp":5}` → `(5, true)`); `malformedFileKeepsFile` (`{oops` → DEFAULT, file content unchanged).
- [ ] **Step 2:** FAIL. **Step 3:** Implement + replace constant uses. **Step 4:** `./gradlew test build` PASS.
- [ ] **Step 5:** Commit "feat: basics from datapack, server config file".

### Task 7: Technique picker — server flow

**Files:**
- Create: `java/technique/PickerManager.java`, `java/network/OpenTechniqueScreenPayload.java`, `java/network/ChooseTechniquePayload.java`
- Modify: `java/technique/TechniqueManager.java` (delete `rollStartingTechnique`), `java/energy/SpiritData.java` (drop `technique_rolled` field and `markTechniqueRolled`; old saves still decode because unknown keys are ignored), `java/SpiritConfig.java`, `java/SpiritArts.java`, `java/network/SpiritNetworking.java`, `java/command/SpiritCommand.java`
- Test: `test/technique/PickerRulesTest.java`

**Interfaces:**
- Produces:
  - `record OpenTechniqueScreenPayload(boolean picker)` S2C. `record ChooseTechniquePayload(Identifier technique)` C2S.
  - `PickerManager`: `static boolean isPicking(ServerPlayerEntity)`; `static void open(ServerPlayerEntity)` (records the freeze position, sends payload); `static void handleChoice(ServerPlayerEntity, Identifier)`; `static void clear(ServerPlayerEntity)`; `static void tick(ServerPlayerEntity)` (while picking: teleport back to the freeze position if moved > 0.01, zero velocity).
  - Pure rule class `PickerRules`: `static boolean needsPicker(@Nullable ResolvedTechnique current)` (true when null); `static Optional<String> validateChoice(SpiritDefinitions defs, boolean isPicking, Identifier choice)` → error key or empty. Errors: not picking → `"not_picking"`; unknown id → `"unknown_technique"`.
  - Wiring: `JOIN` and `AFTER_RESPAWN` and after `/reload` → `open` if `needsPicker`; `DISCONNECT` → `clear`. While picking: `ALLOW_DAMAGE` returns false; `AttackEntityCallback`, `AttackBlockCallback`, `UseItemCallback`, `UseBlockCallback`, `UseEntityCallback` return `FAIL`; `TechniqueManager.handleInput` ignores input. Valid choice → `TechniqueManager.setTechnique` → `clear` → `AwakeningCeremony.start` (Task 8; until then, a no-op stub with that signature).
  - `/spirit technique clear` now ends by calling `PickerManager.open`.

- [ ] **Step 1: Write tests:** `needsPickerWhenNoTechnique`; `rejectsChoiceWhenNotPicking`; `rejectsUnknownTechnique`; `acceptsKnownTechniqueWhilePicking`.
- [ ] **Step 2:** FAIL. **Step 3:** Implement + wire. **Step 4:** `./gradlew test build` PASS.
- [ ] **Step 5:** Commit "feat: mandatory technique picker (server)".

### Task 8: Awakening ceremony, sounds and advancement

**Files:**
- Create: `java/registry/ModSounds.java`, `java/registry/ModParticles.java` (types only), `java/progression/AwakenedCriterion.java`, `java/progression/ModCriteria.java`, `java/technique/AwakeningCeremony.java`, `java/technique/AwakeningAnimation.java`, `java/client/particle/PixelParticle.java`, `java/client/particle/ModParticleFactories.java`
- Create resources: `res/assets/spiritarts/sounds.json`, `res/data/spiritarts/advancement/root.json`, `res/data/spiritarts/advancement/awakened.json`
- Test: `test/technique/AwakeningAnimationTest.java`

**Interfaces:**
- Produces:
  - `ModSounds` (all `SoundEvent`, ids `spiritarts:<name>`): `AWAKENING_CHIME, AWAKENING_RISE, REPULSE_BLAST, ATTRACT_OPEN, ATTRACT_COLLAPSE, BARRIER_ON, BARRIER_OFF, BARRIER_BLOCK, SOUL_STRIKE`. `sounds.json` maps each to vanilla events with `"type":"event"` entries (e.g. chime → `minecraft:block.enchantment_table.use` + `minecraft:block.amethyst_block.chime`; rise → `minecraft:block.beacon.activate`; repulse → `minecraft:entity.warden.sonic_boom`; attract open/collapse → `minecraft:block.beacon.activate` / `minecraft:block.beacon.deactivate`; barrier on/off/block → `minecraft:block.beacon.power_select` / `minecraft:block.beacon.deactivate` / `minecraft:block.amethyst_block.chime`; soul strike → `minecraft:entity.lightning_bolt.thunder`), with the pitches the prototype used.
  - `ModParticles` (`SimpleParticleType`, registered in common code): `AWAKENING_GLYPH, PIXEL_SHARD, PIXEL_SPARK_BLACK, PIXEL_SPARK_RED, REINFORCE_MOTE, BARRIER_LATTICE, STALLED, RIPPLE, RING_SHARD`. This task also creates `java/client/particle/PixelParticle.java` (a `SpriteBillboardParticle` with lifetime, gravity, scale and fade parameters) and `java/client/particle/ModParticleFactories.java`, registering every type with `PixelParticle` defaults (lifetime 20, no gravity, scale 0.15, linear fade) so the ceremony renders now. Task 13 only tunes per-type settings and swaps the ability effects.
  - `AwakenedCriterion extends AbstractCriterion<AwakenedCriterion.Conditions>`, id `spiritarts:awakened`, `void trigger(ServerPlayerEntity)`.
  - Advancements: `root` (criterion `spiritarts:awakened`, icon `minecraft:amethyst_shard`, background `minecraft:textures/block/deepslate_tiles.png`, `show_toast false`, `announce_to_chat false`, title "Spirit Arts"); `awakened` (parent root, same criterion, frame `goal`, title "Awakened", description "Awaken your Innate Technique").
  - `AwakeningCeremony.start(ServerPlayerEntity, ResolvedTechnique)`: a `WorldEffect` of 40 ticks. Tick 0: `AWAKENING_RISE`; ticks 0–39: 6 `AWAKENING_GLYPH` particles per tick at `AwakeningAnimation.glyphOffset(tick, i, 6)` around the player; tick 40: `AWAKENING_CHIME`, 60 `PIXEL_SHARD` burst at chest height, `player.addExperience(SpiritServerConfig.current().awakeningXp())`, `ModCriteria.AWAKENED.trigger(player)`, title packet with empty title and subtitle = technique name (lang key), fade 10/40/20.
  - `AwakeningAnimation.glyphOffset(int tick, int index, int count) -> Vec3d`: spiral that starts at radius 2.5, height 0 and ends at radius 0.2, height 1.6 as `tick` goes 0→39; points evenly spaced by `index/count` around the circle, rotating 0.35 rad per tick.

- [ ] **Step 1: Write tests:** `startsWideAndLow` (tick 0 → horizontal length ≈2.5 ±0.01, y==0); `endsTightAndHigh` (tick 39 → horizontal ≈0.2 ±0.05, y≈1.6 ±0.05); `indicesSpreadAround` (tick 0, count 6 → 6 distinct angles 60° apart ±1°).
- [ ] **Step 2:** FAIL. **Step 3:** Implement. **Step 4:** `./gradlew test build` PASS.
- [ ] **Step 5:** Commit "feat: awakening ceremony, sound events, advancement".

### Task 9: Art generator and all textures

**Files:**
- Create: `tools/art/ArtGenerator.java` and every PNG/mcmeta listed below.

**Interfaces:**
- Produces these sprite ids (GUI atlas paths under `res/assets/spiritarts/textures/gui/sprites/`):
  - `hud/se_pip_full`, `hud/se_pip_half`, `hud/se_pip_empty`, `hud/se_pip_zone_full`, `hud/se_pip_zone_half` — 9×9, styled like vanilla hunger icons (diamond-shaped spirit flame; blue `#4FB8FF` family; zone variant red `#E0303C` family; dark outline).
  - `hud/ability_slot`, `hud/ability_slot_selected`, `hud/ability_toggle_frame_0..3` — 22×22, vanilla hotbar-slot style; toggle frames animate (4 frames).
  - `hud/dome_ready`, `hud/dome_backlash`, `hud/dome_burnout` — 16×16.
  - `screen/panel` — 9-slice (64×64, border 4) with `.png.mcmeta` `{"gui":{"scaling":{"type":"nine_slice","width":64,"height":64,"border":4}}}`, vanilla container grey `#C6C6C6` with white/dark bevel.
  - `screen/tab`, `screen/tab_selected` (28×32), `screen/arrow_left`, `screen/arrow_right`, `..._highlighted` (14×22), `screen/divider` (stretch, 1×2).
  - `icon/technique/spatial_manipulation`, `icon/ability/repulse`, `icon/ability/attract`, `icon/ability/infinity_barrier`, `icon/dome/sensory_void`, `icon/basics/reinforcement`, `icon/basics/soul_strike`, `icon/basics/in_the_zone` — 16×16, vanilla item-icon style (1px dark outline, 3-tone shading, top-left light).
  - Particles (`res/assets/spiritarts/textures/particle/`): `awakening_glyph_0..3`, `pixel_shard`, `pixel_spark_black`, `pixel_spark_red`, `reinforce_mote`, `barrier_lattice`, `stalled`, `ripple_0..3`, `ring_shard` — 8×8; plus matching `res/assets/spiritarts/particles/<name>.json` listing their textures.
  - Entity: `res/assets/spiritarts/textures/entity/gravity_orb.png` 64×32 matching Task 12's model UVs.
  - Re-draw `res/assets/spiritarts/textures/mob_effect/in_the_zone.png` (18×18) in the same style.
- `ArtGenerator` draws only with `java.awt.image.BufferedImage` pixel writes (no anti-aliasing), one method per asset, and writes into `src/main/resources/...` relative to the working directory.

- [ ] **Step 1:** Write the generator.
- [ ] **Step 2:** Run `java tools/art/ArtGenerator.java` from `spirit-arts/` → prints one line per file written, exits 0.
- [ ] **Step 3:** Verify: every file above exists with the stated dimensions (a small check at the end of the generator that re-reads each PNG and asserts its size; failure exits non-zero).
- [ ] **Step 4:** Open the icons and HUD sprites at 800% zoom and check against the style notes; adjust.
- [ ] **Step 5:** `./gradlew build` PASS; commit "art: generated pixel-art textures".

### Task 10: Technique screen (picker + viewer)

**Files:**
- Create: `java/client/screen/TechniqueScreen.java`, `java/client/screen/TechniqueScreenLayout.java`, `java/client/screen/ScreenTab.java`, `java/client/screen/TechniqueTab.java`, `java/client/screen/BasicsTab.java`, `java/client/screen/DescriptionFormatter.java`
- Modify: `java/client/SpiritArtsClient.java`, `java/client/SpiritKeybinds.java`, `res/assets/spiritarts/lang/en_us.json`
- Test: `test/client/screen/TechniqueScreenLayoutTest.java`, `test/client/screen/DescriptionFormatterTest.java`

**Interfaces:**
- Consumes: `ClientDefinitions`, `ClientSpiritState`, payloads from Task 7, sprites from Task 9.
- Produces:
  - `TechniqueScreen(Mode mode)` with `enum Mode { PICKER, VIEWER }`. PICKER: `shouldCloseOnEsc()` false; arrows only when `techniques().size() > 1`; **[ Awaken ]** sends `ChooseTechniquePayload`, disables itself, closes the screen 15 ticks later. VIEWER: shows the player's technique, no arrows/button.
  - `interface ScreenTab { Text title(); Identifier icon(); void render(DrawContext, int x, int y, int w, int h, int mouseX, int mouseY, float delta); }`. Tabs: Technique, Basics. Picker mode shows only the Technique tab. (Mastery and Vows tabs are added in later projects by implementing `ScreenTab`.)
  - Technique tab rows per the approved sketch: header (icon + name), description (wrapped), divider, three ability rows (icon, name, `"{cost} SE · {cooldown}s"` or `"toggle · {drain} SE/s"`, one-line summary), dome row (icon, name, `"80% of max SE"`, "Locked" tag). Hover any row → vanilla tooltip with the full description and all numbers.
  - Basics tab rows: Reinforcement, Critical Soul Strike, In the Zone — icon, name, one-line summary, tooltip with numbers from `ClientDefinitions.basics()`.
  - `DescriptionFormatter.fill(String template, Map<String,String> values) -> String`: replaces `{key}`; unknown keys stay literal.
  - `TechniqueScreenLayout.compute(int screenW, int screenH) -> Layout(panelX, panelY, panelW 256, panelH 220, rowY[5], tabsY)`; panel centred; if the screen is shorter than 240 the panel shrinks to fit and rows keep ≥18px spacing.
  - Keybind `key.spiritarts.technique_screen`, default `J`, opens VIEWER (only when the player has a technique). Client opens PICKER on `OpenTechniqueScreenPayload(true)` and, while `pickerRequired` is set, re-opens it whenever `currentScreen == null` (cleared when the synced technique becomes valid).
  - Lang keys (with `{placeholders}` from Task 2): `technique.spiritarts.spatial_manipulation(.desc)`, `ability.spiritarts.spatial.repulse(.desc,.summary)`, same for `attract`, `infinity_barrier`, `dome.spiritarts.sensory_void(.desc)`, `basics.spiritarts.reinforcement|soul_strike|in_the_zone(.desc,.summary)`, `screen.spiritarts.awaken|locked|tab.technique|tab.basics|picker_title`. Descriptions state exactly what the ability does with its numbers (e.g. Repulse: "Blasts every enemy within {radius} blocks away from you, dealing up to {damage} damage, flinging incoming projectiles back, and shattering glass, leaves and plants within {block_radius} blocks.").

- [ ] **Step 1: Write tests:** `DescriptionFormatterTest.fillsKnownKeepsUnknown` (`"{radius} and {x}"`, `{radius=7}` → `"7 and {x}"`); `layoutCentredAt1080p` (480×270 scaled → panel centred ±1); `layoutFitsSmallestScreen` (320×240 → panel within bounds, all `rowY` inside panel, consecutive rows ≥18 apart).
- [ ] **Step 2:** FAIL. **Step 3:** Implement screen, tabs, keybind, lang. **Step 4:** `./gradlew test build` PASS.
- [ ] **Step 5:** Commit "feat: technique screen with picker and viewer".

### Task 11: HUD redesign

**Files:**
- Rewrite: `java/client/SpiritHud.java`
- Create: `java/client/hud/HudLayout.java`, `java/client/hud/SePips.java`
- Modify: `java/client/ClientSpiritState.java` (add `domeState` enum `HIDDEN, READY, BACKLASH, BURNOUT`, default `HIDDEN` — Projects 2/3 set it)
- Test: `test/client/hud/HudLayoutTest.java`, `test/client/hud/SePipsTest.java`

**Interfaces:**
- Produces:
  - `SePips.states(float current, float max) -> Pip[10]` with `enum Pip { FULL, HALF, EMPTY }`; each pip = 10% of max; half when the pip's 10% is ≥ half filled.
  - `HudLayout.compute(int screenW, int screenH, boolean airShown, int mountHeartRows, boolean hungerHidden) -> Layout(pipsX, pipsY, slotsX, slotsY, domeX, domeY)`. Pips right-aligned to `screenW/2 + 91`, in the row directly above the hunger bar (`screenH - 49`), moved up one row (10px) when `airShown`, and up by `10 * mountHeartRows` when riding (vanilla draws mount hearts where hunger is). Slots: three 22×22 slots right-aligned to `screenW/2 + 91`, 4px above the pips row. Dome icon: 2px left of the slots, vertically centred on them.
  - Rendering: pips with `drawGuiTexture` (zone variants when `zoneTicks > 0`; 1px bob on every other pip while reinforcing, like vanilla's low-hunger shake); slots with icons from `ClientDefinitions`; selected slot raised 2px using `ability_slot_selected`; cooldown overlay like vanilla item cooldowns (white 50% alpha rectangle shrinking from the top, height = slot × remaining/total); active toggle draws the animated `ability_toggle_frame_N` (N = age/4 % 4); dome icon per `domeState` (nothing when `HIDDEN`).
  - Visibility: nothing when F1 or spectator; slots and dome hidden while the player has no technique; pips always shown once SE is synced.

- [ ] **Step 1: Write tests:** `SePipsTest`: `fullBar` (1000/1000 → 10 FULL), `halfStep` (550/1000 → 5 FULL, 1 HALF, 4 EMPTY), `empty` (0 → 10 EMPTY). `HudLayoutTest`: `pipsAboveHunger` (480×270 → `pipsY == 270-49`); `airPushesUp` (`airShown` → `pipsY == 270-59`); `mountPushesUp` (2 rows → `pipsY == 270-69`); `nothingOverlapsAtSmallest` (320×240, air shown, 3 mount rows → slots, dome and pips rectangles don't intersect each other, stay on screen, and pips stay above `screenH-49`).
- [ ] **Step 2:** FAIL. **Step 3:** Implement. **Step 4:** `./gradlew test build` PASS.
- [ ] **Step 5:** Commit "feat: pixel-art HUD".

### Task 12: Gravity orb entity with blocky model

**Files:**
- Create: `java/entity/GravityOrbEntity.java`, `java/registry/ModEntities.java`, `java/ability/spatial/GravityMath.java`, `java/client/render/GravityOrbModel.java`, `java/client/render/GravityOrbRenderer.java`
- Delete: `java/technique/spatial/GravityOrbEffect.java` (or its moved copy)
- Modify: `java/ability/spatial/AttractBehavior.java`, `java/client/SpiritArtsClient.java`
- Test: `test/ability/spatial/GravityMathTest.java`

**Interfaces:**
- Produces:
  - `GravityMath.pull(Vec3d entityCenter, Vec3d entityVelocity, Vec3d orbCenter, double pullRadius) -> Vec3d` — the prototype's formula: strength `0.08 + 0.22 * (1 - d/r)`, velocity `v*0.7 + dir*strength`, capped at `min(1.2, d*0.5)`; returns `entityVelocity` unchanged when `d > r` or `d < 1e-3`.
  - `GravityOrbEntity extends Entity`: created by `AttractBehavior` with owner + `AttractParams`; server tick runs the prototype pull/crush/implode logic using `GravityMath`; `shouldSave()` false; discarded after `lifetimeTicks` or when the owner is gone. Entity type `spiritarts:gravity_orb`, 0.5×0.5, `SpawnGroup.MISC`, tracking range 64.
  - `GravityOrbModel`: an 8×8×8 core cube plus four 3×3×3 satellites at distance 7 (model units), UVs matching `entity/gravity_orb.png`; layer `spiritarts:gravity_orb#main`. Renderer spins satellites `age * 12°` about Y and bobs the core ±1px; full-bright light; uses the prototype's particles until Task 13 replaces them.

- [ ] **Step 1: Write tests:** `outsideRadiusUnchanged`; `pullsTowardCenter` (entity at +5x, orb at 0 → result x-velocity < 0); `capsNearCore` (d = 1 → |v| ≤ 0.5).
- [ ] **Step 2:** FAIL. **Step 3:** Implement. **Step 4:** `./gradlew test build` PASS.
- [ ] **Step 5:** Commit "feat: gravity orb entity with blocky model".

### Task 13: Pixel particles and ability VFX swap

**Files:**
- Modify: `java/client/particle/PixelParticle.java`, `java/client/particle/ModParticleFactories.java` (created in Task 8)
- Modify: `java/ability/spatial/RepulseBehavior.java`, `InfinityBarrierBehavior.java`, `java/entity/GravityOrbEntity.java`, `java/combat/SoulStrike.java`, `java/combat/Reinforcement.java`, `java/client/SpiritArtsClient.java`

**Interfaces:**
- Consumes: `ModParticles`, `ModSounds`, textures from Task 9.
- Produces: per-type `PixelParticle` settings (lifetime, gravity, scale, fade, animate-through-sprites for `RIPPLE` and `AWAKENING_GLYPH`). Swaps (behaviour and numbers unchanged):
  - Repulse: `CLOUD`/`END_ROD` rings → `RING_SHARD` rings + `PIXEL_SHARD` burst; sound `REPULSE_BLAST` (drop the vanilla sonic-boom particle).
  - Attract/orb: `REVERSE_PORTAL`/dust → `PIXEL_SHARD` streaming inward; implosion `PIXEL_SHARD` burst; sounds `ATTRACT_OPEN`/`ATTRACT_COLLAPSE`.
  - Infinity Barrier: `ENCHANT` shell → `BARRIER_LATTICE`; held projectiles → `STALLED`; blocked hit → `RIPPLE` (animated 4 frames); sounds `BARRIER_ON/OFF/BLOCK`.
  - Soul Strike: dust bolts → `PIXEL_SPARK_BLACK` + `PIXEL_SPARK_RED` along the same jagged paths; sound `SOUL_STRIKE`.
  - Reinforcement: soul-fire flames → `REINFORCE_MOTE`.

- [ ] **Step 1:** Implement factories and swaps.
- [ ] **Step 2:** `./gradlew build` PASS.
- [ ] **Step 3:** Commit "feat: pixel particles for every ability".

### Task 14: Integration pass and playtest

**Files:**
- Modify: `res/assets/spiritarts/lang/en_us.json` (final sweep), anything the playtest turns up.

- [ ] **Step 1:** Remove dead code (anything still referencing deleted classes or `SpiritConfig` balance constants); `./gradlew test build` PASS with no warnings.
- [ ] **Step 2:** `./gradlew runClient`, new creative world with cheats, then walk this checklist and fix what fails:
  - Picker opens on first join, can't be closed with Esc, player can't move/attack/take damage; Awaken plays the ceremony (spiral glyphs → burst, sounds), awards XP, shows the "Awakened" advancement toast, subtitle shows the technique name.
  - HUD: 10 SE pips above hunger, three ability slots with icons, selected one raised, cooldown sweep after using an ability, animated frame on Infinity Barrier; no text anywhere; pips move up underwater (air bubbles) and while riding a horse; at GUI scale 4 in a small window nothing overlaps.
  - `J` opens the viewer; Technique and Basics tabs; every tooltip shows the right numbers.
  - Each ability looks and sounds like its Task 13 description; the gravity orb is a spinning blocky model.
  - Edit `repulse.json` radius in the world's datapack, `/reload` with Infinity Barrier on: barrier stays on, tooltip shows the new radius.
  - `/spirit technique clear` reopens the picker; leaving and rejoining with the picker open reopens it.
- [ ] **Step 3:** Commit "chore: project 1 integration fixes".
