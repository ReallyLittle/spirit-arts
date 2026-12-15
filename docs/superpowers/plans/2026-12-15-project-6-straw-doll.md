# Straw Doll Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Nobara's Straw Doll technique: Hammer Flick, the Resonance doll screen, Mass Resonance, and the locked off-hand doll.

**Architecture:** Pure rules (`ability/doll/DollRules`, `DollSections`) carry every number and decision and are unit-tested;
items, effects, a nail projectile and two payloads glue them to the game. The framework learns two things: a technique's
`ultimate` may name an ability instead of a dome, and techniques may list `drawbacks`.

**Tech Stack:** Fabric 1.21.1 (Yarn), Java 21, JUnit 5; no new libraries.

**Spec:** `docs/superpowers/specs/2026-12-15-straw-doll-design.md`

## Global Constraints
- Branch `project-6-straw-doll`, cut from `project-5-fever-jackpot`. Never merge without the owner's OK.
- `./gradlew test build` green before every commit; never `git add logs/` or `run/`.
- Every number the player reads comes from data (`{placeholders}`); vanilla-styled pixel art from `tools/art/ArtGenerator.java`.
- Server-authoritative: the client only sends the chosen body part.
- Update the vault note `Techniques/Straw Doll.md` (and `Tech/Code Map.md`) when done.

## Review Focus
1. Linked target offline / in another dimension / unloaded when Resonance is used → fails cleanly with a message, SE refunded, nail kept.
2. A forged or late `DollPickPayload` (no open pick, after the 4 s window, wrong player) → ignored.
3. Off-hand lock under creative mode, `/clear`, `/give`, shift-click, number-key swap and dying with keepInventory off → doll stays (or returns on respawn), never duplicates.
4. Caster takes damage or dies while choosing → pick cancelled, freeze removed.
5. Choosing another technique (`/spirit technique clear`) → doll removed from the off hand, lock lifted.

---

### Task 1: Rules
**Files:** Create `src/main/java/dev/spiritarts/ability/doll/DollRules.java`, `DollSections.java`; Test `src/test/java/dev/spiritarts/ability/doll/DollRulesTest.java`, `DollSectionsTest.java`
**Produces:**
- `enum BodyPart { HEAD, TORSO, ARM, LEG }`
- `record PartEffect(float damage, int blindTicks, int nauseaTicks, float seDrainFraction, int disarmTicks, int stunTicks)`
- `DollRules.effect(BodyPart) -> PartEffect`; `FRESH_TICKS = 3600`; `PICK_TICKS = 80`; `boolean fresh(long createdAt, long now)`; `Outcome check(boolean hasNail, boolean hasPiece, boolean fresh, boolean targetFound)` with `Outcome { OK, NO_NAIL, NO_PIECE, STALE, TARGET_GONE }`
- `DollSections.at(int x, int y) -> Optional<BodyPart>` over a 64×96 doll sprite (head y<22; arms y 22–40 and |x−32|>10; torso |x−32|≤10, y 22–58; legs y>58).
- [ ] Tests: `effect(HEAD)` = (6, 60, 100, 0, 0, 0); `TORSO` = (9, 0, 0, 0.25, 0, 0); `ARM` = (4, …, disarm 80); `LEG` = (4, …, stun 60); `fresh(0, 3599)` true, `fresh(0, 3600)` false; `check` returns the first failing reason in the enum's order; `DollSections.at(32, 10)` HEAD, `(5, 30)` ARM, `(32, 40)` TORSO, `(26, 80)` LEG, `(1, 90)` empty.
- [ ] Run, watch fail; implement; run green; commit `feat: Straw Doll rules`.

### Task 2: Framework — ultimate abilities and drawbacks
**Files:** Modify `data/TechniqueDefinition.java`, `data/ResolvedTechnique.java`, `data/SpiritDefinitions.java`, `technique/TechniqueManager.java` (`case ULTIMATE`), client dome row in `client/screen/`; Test `DefinitionCodecTest`, `BundledTechniquesTest`
**Produces:** `TechniqueDefinition` gains `List<Identifier> drawbacks` (optional, default empty). `ResolvedTechnique` gains `@Nullable ResolvedAbility<?> ultimateAbility`; `dome` becomes nullable. `ultimate` resolves to a dome first, else an ability; neither → skip with log. ULTIMATE input: dome → `DomeCasting.press`, else activate `ultimateAbility` through the normal ability path (Burnout blocks it like a dome).
- [ ] Tests: codec accepts and defaults `drawbacks`; a technique whose ultimate is an ability resolves with `dome == null`; `BundledTechniquesTest` accepts an ability ultimate.
- [ ] Every `.dome()` caller handles null (grep `\.dome()`); screen shows the ultimate ability's icon/text when no dome.
- [ ] Green; commit `feat: techniques can have an ultimate ability and drawbacks`.

### Task 3: Items, effects, off-hand lock
**Files:** Create `registry/ModItems.java` (`nail`, `straw_doll`, `blood_nail`), `registry/ModComponents.java` (`BLOOD`: `record Blood(UUID target, String name, long createdAt)`; `PINNED`: same record on the doll), effects `DisarmedEffect`, `StunnedEffect`, `CursedEffect` in `registry/`; `ability/doll/OffhandLock.java`; recipe `data/spiritarts/recipe/nail.json` (1 iron ingot → 8); mixin(s) for slot clicks/swap/drop as needed.
**Produces:** `OffhandLock.applies(ServerPlayerEntity)` (technique lists `spiritarts:offhand_doll`), `OffhandLock.enforce(player)` every tick: off hand holds exactly one Straw Doll (re-give if missing, push anything else to inventory or drop it). Blocks: swap-hands (F), drop (Q), moving the slot in any screen. Death: doll not dropped; re-given on respawn. Disarmed: cancel attack, block-break and item use (`AttackEntityCallback`, `AttackBlockCallback`, `UseItemCallback`). Stunned: movement −100%, jump −100% (like Overloaded). Cursed: cosmetic icon.
- [ ] Pure test `OffhandLockTest` on `OffhandLock.fix(ItemStack offhand) -> Action { KEEP, REPLACE, MOVE_OUT }` (doll → KEEP, empty → REPLACE, shield → MOVE_OUT, two dolls stacked → REPLACE).
- [ ] Blood nail tooltip shows name and time left; stale → renamed "Rusty Nail", does nothing.
- [ ] Green; commit `feat: Straw Doll items, effects and off-hand lock`.

### Task 4: Hammer Flick
**Files:** Create `entity/NailEntity.java` (extends `PersistentProjectileEntity`, registered in `ModEntities`), renderer in `client/render/`, `ability/doll/DollAbilities.java`; data `ability/doll/hammer_flick.json` (se_cost 30, cooldown_ticks 30, params `{damage 4.0, speed 2.5}`)
**Produces:** ability type `spiritarts:hammer_flick`: requires a Nail in the main hand (else returns false), consumes 1 (not in creative), fires `NailEntity`. On hitting a `LivingEntity`: damage, drop a `blood_nail` with `Blood(target uuid, display name, world time)` at the caster's feet, give the target `Cursed` for `FRESH_TICKS`. Hammer clang sound on throw.
- [ ] Green; commit `feat: Hammer Flick`.

### Task 5: Resonance and the doll screen
**Files:** `ability/doll/Resonance.java` (pending picks per caster), `network/OpenDollPayload` (S2C: target name, mass:boolean), `network/DollPickPayload` (C2S: part ordinal), `client/screen/DollScreen.java`; data `ability/doll/resonance.json` (se_cost 80, cooldown_ticks 240)
**Produces:**
- Pinning: using a fresh `blood_nail` writes `PINNED` onto the off-hand doll (replaces), consumes the item.
- `Resonance.start(caster, mass)`: `DollRules.check` (find target via server `getEntity` across worlds / player list) → on failure, action-bar message key `message.spiritarts.doll.<reason>`, return false. On OK: record pick (deadline = now + `PICK_TICKS`), apply Stunned to the caster for the window, send `OpenDollPayload`.
- `DollScreen`: dims the world, draws the doll sprite at 3× centred, highlights the hovered `DollSections` part, sends `DollPickPayload` on click; closes on Esc (= cancel) or when the window ends.
- Server on pick: validate pending + deadline + sender; apply `DollRules.effect(part)` to the target (magic damage, effects, SE drain via `SpiritEnergy`), consume 1 nail; particles + sound at both caster and target. Timeout/cancel/damage taken/death → drop pick, remove caster Stun, refund SE, no cooldown.
- Charge SE/cooldown only on a successful pick (behaviour returns true from `start`; refund path on cancel).
- [ ] Tests: `ResonancePickTest` on a pure `PendingPick` (accepts the owner before deadline; rejects other UUID, late pick, second pick).
- [ ] Green; commit `feat: Resonance doll screen`.

### Task 6: Mass Resonance, technique data, text, art
**Files:** data `ability/doll/mass_resonance.json` (se_cost 0, cooldown_ticks 0, params `{se_cost_fraction 0.8, backlash_pct_per_hp 4}`), `technique/straw_doll.json` (`abilities: [hammer_flick, resonance]`, `ultimate: spiritarts:doll/mass_resonance`, `drawbacks: [spiritarts:offhand_doll]`); lang; `ArtGenerator` (doll sprite 64×96, nail, blood nail, doll item, technique/ability icons, three effect icons); picker shows drawback line; awakening gives 32 nails.
**Produces:** Mass Resonance: collect every fresh `blood_nail` in the inventory whose target is found; none → fail message. One doll pick applies the part effect to all, consumes them; pays `DomeCost` with the fraction, then Burnout (`SpiritServerConfig` length), alert `alert.spiritarts.resonates` "Resonates".
- [ ] Lang: names, summaries, `.desc` with placeholders for every ability, drawback text "Your off hand always holds the Straw Doll: no shield, no totem.", effects, messages, alert.
- [ ] `BundledTechniquesTest` passes with straw_doll; run ArtGenerator ("0 bad").
- [ ] Green; commit `feat: Mass Resonance and the Straw Doll technique`.
- [ ] Update vault notes; boot `runClient` once to check no load errors; refresh the Prism instance (ask the owner to close Minecraft first).
