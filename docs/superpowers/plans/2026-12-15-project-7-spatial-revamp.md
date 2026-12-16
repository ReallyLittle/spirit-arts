# Project 7 — Spatial Manipulation Revamp Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make Spatial Manipulation feel like the strongest technique (always-on canon Infinity, Blue, Red, Hollow Purple, a stronger Sensory Void), with Strain as its price.

**Architecture:** Rework in place. Pure rules (`StrainRules`, `InfinityRules`, `PurpleLine`) are unit-tested. Infinity becomes a passive field (`InfinityField`) ticked for every player whose technique is `spatial_manipulation`, replacing the `infinity_barrier` toggle. Strain lives in `SpiritData` (persisted and synced) and shows as a HUD bar. Red and Purple are real entities.

**Tech Stack:** Fabric 1.21.1 (Yarn), Java 21, Veil 4.5.2, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-15-spatial-revamp-design.md`

## Global Constraints
- Effects work like the show; no vanilla stand-ins for Infinity (no Slowness on attackers). No poses, hand signs or dances.
- Gojo is never named in game text. Ability names: Blue, Red, Hollow Purple; passives Six Eyes, Infinity.
- Every ability is explained in game with `{placeholders}` from data. Plain language. The HUD has no text.
- `./gradlew test build` passes; never `git add logs/` or `run/`.
- Branch `project-7-spatial-revamp` (off `project-6-straw-doll`).

## Review Focus
1. Infinity user vs. another Infinity user: neither can melee the other and each one's projectiles freeze at the other. Expected: a stalemate broken by Simple Domain, Purple or Strain. Covered by `InfinityRulesTest.blocksOnlyAttacks` Hollow Purple must get through Infinity: `Kind.ERASE` for Hollow Purple damage, never blocked; test `purpleGetsThrough`.
2. Projectiles frozen when the holder logs out, dies or changes technique: they must fall, never stay hanging forever. Test in Task 3 via `InfinityField.releaseAll(UUID)` called from disconnect, death and `setTechnique`.
3. Hollow Purple through a dome wall or claimed blocks: it never erases barrier blocks, bedrock or block entities, and damages the wall instead. Test: `PurpleLineTest.skipsProtectedBlocks` (a predicate is passed in).
4. Strain reaching 100 while a dome is open: the dome stays open (already paid) but abilities lock. Rule test `StrainRulesTest.strainedLocksAbilities`.
5. Creative players: no SE cost and no Strain gain.

---

### Task 1: Pure rules — Strain and Infinity
**Files:** Create `ability/spatial/StrainRules.java`, `ability/spatial/InfinityRules.java`; tests `StrainRulesTest`, `InfinityRulesTest` (under `src/test/java/dev/spiritarts/ability/spatial/`).

**Produces:**
- `StrainRules`: `MAX = 100`, `DECAY_PER_TICK = 0.1f` (2/s), `DECAY_DELAY = 60`, `STRAINED_TICKS = 300`, `RESET_TO = 40`; gains `BLUE = 10, BLUE_DASH = 6, RED = 10, PURPLE = 45, DOME = 60, INFINITY_STOP = 2`; `record State(float strain, int sinceGain, int strainedTicks)`; `State add(State s, float amount)` (at ≥ MAX → strain RESET_TO, strainedTicks STRAINED_TICKS); `State tick(State s)`; `boolean strained(State s)`.
- `InfinityRules`: `enum Kind {MELEE, PROJECTILE, SURE_HIT, ERASE, WORLD}`; `float stopCost(float damage) = 8 + 2 * damage`; `boolean blocks(Kind kind, boolean attackerInSimpleDomain, boolean strained, float se, float damage)`; `double slowFactor(double dist, double field, double shell)` (speed multiplier this tick; 0 at or inside the shell); `boolean holds(double distAfterMove, double shell)`.

- [ ] Tests:
  - `fillingStrainMakesYouStrained`: add(0→95)+10 → strained, strain 40, strainedTicks 300.
  - `decayWaitsThenDrains`: after a gain, 60 ticks with no change, then −0.1 per tick.
  - `strainedLocksAbilities`: strained true until 300 ticks have passed.
  - `purpleTwiceThenCrack`: 45+45 is not strained; a third adds → strained; domain 60 + purple 45 → strained.
  - `blocksOnlyAttacks`: WORLD, SURE_HIT and ERASE never blocked; MELEE/PROJECTILE blocked when se ≥ stopCost.
  - `simpleDomainGetsThrough`, `strainedGetsThrough`, `drySeGetsThrough` (se 10, damage 5 → cost 18 → not blocked).
  - `slowFactorZeroAtShell`, `slowFactorFallsTowardShell` (monotonic between field 5 and shell 1.1).
- [ ] Run, watch fail, implement, pass, commit `feat: Strain and Infinity rules`.

### Task 2: Strain state, HUD and locks
**Files:** Modify `energy/SpiritData.java` (fields `strain` float, `strainedTicks` int, `strainSince` int; codec optional `strain`, `strained_ticks`), `network/SyncSpiritPayload.java` + `energy/SpiritEnergy.sync` (+ `strain`, `strainedTicks`), `client/ClientSpiritState.java`, `client/SpiritHud.java` (+ `client/hud/StrainBar.java`), `technique/TechniqueManager.java`.
**Produces:** `ability/spatial/Strain.java`: `static void add(ServerPlayerEntity p, float amount)` (no-op in creative; on becoming strained: Slowness I for 300 ticks, `InfinityField.releaseAll`, crack sound, purple particles); `static boolean strained(SpiritData d)`; `static void tick(ServerPlayerEntity p, SpiritData d)`.
- [ ] `TechniqueManager.handleInput`: ACTIVATE and ULTIMATE are denied while strained. `tickPlayer` calls `Strain.tick`.
- [ ] Ability strain gains: new optional `strain` field (float, default 0) in `AbilityDefinition`; `AbilityBehavior` gets `default float seCost(ServerPlayerEntity c, ResolvedAbility<P> a)` and `default float strainGain(ServerPlayerEntity c, ResolvedAbility<P> a)` returning the definition values; `TechniqueManager.activate` uses both.
- [ ] HUD: a thin purple bar under the SE pips, drawn only when the technique is `spatial_manipulation` and strain > 0; it flashes deep red while strained. Pixels, no text.
- [ ] Test `SpiritDataCodecTest.strainRoundTrips` (add to an existing codec test if there is one). Build green, commit `feat: Strain meter`.

### Task 3: Infinity as a canon passive
**Files:** Create `ability/spatial/InfinityField.java` (from the physics of `InfinityBarrierBehavior`, which is deleted along with `InfinityBarrierParams` and `infinity_barrier.json`), `network/InfinityHoldersPayload.java`, `client/ClientInfinity.java`; modify `SpiritArts.java` (tick, ALLOW_DAMAGE, disconnect, death hooks), `PickerManager`/`TechniqueManager.setTechnique` (release on change).
**Produces:** `InfinityField.active(ServerPlayerEntity)` (technique is spatial, alive, SE > 0, not strained, not spectator); `tick(ServerPlayerEntity)`; `allowDamage(LivingEntity, DamageSource, float)`; `List<ProjectileEntity> frozen(UUID)` and `Vec3d originalVelocity(ProjectileEntity)`; `releaseAll(UUID)`.
- [ ] Field numbers are constants on `InfinityField`: field 5.0, shell 1.1.
- [ ] Projectiles (not owned by the holder) entering the field: remember their original velocity; each tick velocity × `InfinityRules.slowFactor`; gravity off; they hang just outside the shell. When the holder moves so they are outside field+1.5, or Infinity drops, gravity is restored and they fall (velocity (0,−0.05,0)). Persistent arrows keep their pickup state.
- [ ] Bodies (living entities other than the holder, and players): any velocity component toward the holder is removed when inside the field edge (scaled by slowFactor), and anything inside the shell is moved back onto the shell surface along the line from the holder. No status effects. Every 10 ticks the server sends `InfinityHoldersPayload(int[] entityIds)` to players within 48 blocks; `ClientInfinity` applies the same rule to the local player's velocity each client tick so there is no rubber-banding.
- [ ] `allowDamage`: classify (MELEE = mob/player attack, PROJECTILE = projectile tag, SURE_HIT = attacker is the owner of an active dome whose sure-hit reaches the victim (`DomeManager.sureHitReaches`), WORLD = everything else); attacker-in-Simple-Domain via `SimpleDomain.isRaised` for players. If blocked: pay `stopCost`, `Strain.add(INFINITY_STOP)`, spawn `ModParticles.RIPPLE` at the point between attacker and holder, play a dull thud (`BARRIER_BLOCK` pitch 0.6), cancel.
- [ ] Six Eyes: no code; lower costs in data (Task 4/5) and its text (Task 7).
- [ ] Test: `InfinityRulesTest` covers the rules; boot check that arrows hang (owner playtest). Commit `feat: Infinity is always on and freezes attacks in mid-air`.

### Task 4: Blue and Red
**Files:** Rename `ability/spatial/attract*` → keep `AttractBehavior`/`AttractParams` classes but register as `spiritarts:blue`; data `ability/spatial/blue.json`, `red.json` (delete `attract.json`, `repulse.json`). Create `entity/RedShotEntity.java`, `client/render/` renderer reusing `GravityOrbModel` tinted red. Modify `RepulseBehavior` → `RedBehavior` (+`RedParams`).
- [ ] blue.json: se 110, cd 200, strain 10; params range 16, default_distance 9, lifetime 70, pull_radius 11, crush_radius 2.5, crush_damage 3.5, implode_damage 10, dash_se_cost 60, dash_strain 6, dash_speed 2.4.
- [ ] Blue sneaking: no orb; the caster is launched toward the aimed point (≤ 16 blocks), fall damage cancelled for 40 ticks; `seCost`/`strainGain` overrides return the dash values when sneaking.
- [ ] red.json: se 90, cd 160, strain 10; params speed 2.2, range 24, damage 9, burst_radius 3, strength 3.5, block_radius 2, max_break_hardness 0.35, max_blocks 24.
- [ ] Red: `RedShotEntity` flies straight (no gravity) up to range, bursts on the first entity/block hit or at max range: damage in burst radius, knockback away from the burst point, breaks fragile blocks (existing Repulse block logic). On cast, every projectile in `InfinityField.frozen(caster)` is flung back: velocity = −originalVelocity (min speed 1.5), owner = caster, gravity restored, then `releaseAll`.
- [ ] Test `RedAimTest`: burst knockback direction is away from the burst point; flung-back velocity is the reverse of the original.
- [ ] Commit `feat: Blue and Red`.

### Task 5: Hollow Purple
**Files:** Create `ability/spatial/PurpleLine.java`, `PurpleBehavior.java`, `PurpleParams.java`, `entity/HollowPurpleEntity.java`, renderer (GravityOrbModel tinted purple, scale 3); data `hollow_purple.json`; test `PurpleLineTest`.
**Produces:** `PurpleLine.cells(Vec3d from, Vec3d dir, double length, double radius, Predicate<BlockPos> protectedPos) -> List<BlockPos>`.
- [ ] hollow_purple.json: se 300, cd 800, strain 45; params charge_ticks 30, length 48, radius 1.5, speed 1.6, damage 28.
- [ ] Charge: activation starts a 30-tick charge (movement-speed attribute modifier −60 %, blue and red particle orbs at the hands drawing together, rising sound). Any damage taken cancels it (hook as `Resonance.onDamaged`); cost and cooldown are already paid.
- [ ] Release: `HollowPurpleEntity` travels along the look vector at speed 1.6 for 48 blocks, no gravity, passes through everything; each tick erases blocks in `PurpleLine.cells` for its step (only if `abilitiesBreakBlocks`; protected = bedrock, hardness < 0, block entities, `DomeBarrierBlock` (→ `DomeManager.damageWall` instead)); damages each living entity within radius once (28, `indirectMagic`), not the caster; purple glow particles left behind fade.
- [ ] Tests: `PurpleLineTest.coversTheTubeOnly`, `skipsProtectedBlocks`, `lengthIsCapped`.
- [ ] Commit `feat: Hollow Purple`.

### Task 6: Stronger Sensory Void
**Files:** `dome/sensory_void.json`, `dome/sensory/SensoryVoid*.java`, `data/DomeDefinition.java` (optional `strain`, default 0), `dome/DomeCasting.java`.
- [ ] sensory_void.json: refinement 1.6, linger_max_ticks 400, linger_divisor 1.5 (make the divisor a float if it's an int), strain 60.
- [ ] `SensoryVoidBehavior.burnoutTicks` returns `base / 2`.
- [ ] `DomeCasting`: after the cost is paid, `Strain.add(player, dome.strain())`.
- [ ] Update the Linger test for the float divisor. Commit `feat: stronger Sensory Void`.

### Task 7: Technique data, text, art, sounds
- [ ] `technique/spatial_manipulation.json` abilities: `spatial/blue`, `spatial/red`, `spatial/hollow_purple`.
- [ ] Lang: names and descriptions for Blue, Red, Hollow Purple, and the technique description covering Six Eyes, Infinity (what gets through: Simple Domain, an enemy domain's sure-hit, running dry, being Strained, fire/falls/lava), and Strain. Remove the infinity_barrier, attract and repulse entries.
- [ ] `ArtGenerator`: icons `ability/blue`, `ability/red`, `ability/hollow_purple`. Run it; expect "0 bad".
- [ ] Sounds: vanilla sounds with pitch shifts registered as `ModSounds` events (`PURPLE_CHARGE`, `PURPLE_FIRE`, `RED_FIRE`, `INFINITY_THUD`, `STRAIN_CRACK`), so custom .ogg files can replace them later without code changes.
- [ ] `BundledTechniquesTest` still passes. Commit `feat: Spatial revamp text, art and sounds`.

### Task 8: Verify and record
- [ ] `./gradlew test build` green; test count noted.
- [ ] Boot check (`runClient`): no errors.
- [ ] One whole-branch review (self or one reviewer), fix Critical/Important.
- [ ] Vault: `Techniques/Spatial Manipulation.md` rewritten, Roadmap, Testing, Code Map. Refresh Prism if Minecraft is closed.
