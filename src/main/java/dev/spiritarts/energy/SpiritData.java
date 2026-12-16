package dev.spiritarts.energy;

import dev.spiritarts.ability.spatial.StrainRules;
import dev.spiritarts.adapt.AdaptationRules;

import org.jetbrains.annotations.Nullable;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.data.SpiritDefinitions;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.SpiritArts;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Per-player Spirit Energy state. Stored as a persistent, copy-on-death data attachment.
 * Fields in the "runtime-only" block are not written to disk.
 */
public final class SpiritData {
    /** Placeholder until a player is granted an Innate Technique. */
    public static final Identifier NO_TECHNIQUE = SpiritArts.id("none");

    public static final Codec<SpiritData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("current_se").forGetter(SpiritData::currentSe),
            Codec.FLOAT.fieldOf("max_se").forGetter(SpiritData::maxSe),
            Identifier.CODEC.optionalFieldOf("innate_technique_id", NO_TECHNIQUE).forGetter(SpiritData::techniqueId),
            Codec.INT.optionalFieldOf("selected_ability", 0).forGetter(SpiritData::selectedAbility),
            Codec.unboundedMap(Identifier.CODEC, Codec.INT).optionalFieldOf("cooldowns", Map.of())
                    .forGetter(d -> d.cooldowns),
            Codec.BOOL.optionalFieldOf("dome_unlocked", false).forGetter(SpiritData::domeUnlocked),
            Codec.INT.optionalFieldOf("burnout_ticks", 0).forGetter(SpiritData::burnoutTicks),
            Codec.FLOAT.optionalFieldOf("strain", 0f).forGetter(d -> d.strain.strain()),
            Codec.INT.optionalFieldOf("strained_ticks", 0).forGetter(d -> d.strain.strainedTicks()),
            AdaptationSave.CODEC.listOf().optionalFieldOf("adaptations", java.util.List.of()).forGetter(d -> AdaptationSave.of(d.wheel)),
            Codec.INT.optionalFieldOf("wheel_turns", 0).forGetter(d -> d.wheel.turns()),
            Codec.STRING.listOf().optionalFieldOf("wheel_mastered", java.util.List.of()).forGetter(d -> java.util.List.copyOf(d.wheel.mastered())),
            Codec.STRING.listOf().optionalFieldOf("hints_seen", java.util.List.of()).forGetter(d -> java.util.List.copyOf(d.hintsSeen)),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("goal_counts", Map.of()).forGetter(d -> Map.copyOf(d.goalCounts)),
            Codec.BOOL.optionalFieldOf("hammer_out", true).forGetter(SpiritData::hammerOut),
            dev.spiritarts.registry.ModComponents.Blood.CODEC.optionalFieldOf("stashed_pin").forGetter(d -> java.util.Optional.ofNullable(d.stashedPin))
    ).apply(i, (se, max, tech, sel, cds, dome, burn, strain, strained, adaptations, turns, mastered, hints, counts, hammer, pin) -> {
        SpiritData d = new SpiritData(se, max, tech, sel, cds, dome, burn);
        d.setStrain(new StrainRules.State(strain, 0, strained));
        for (AdaptationSave a : adaptations) d.wheel.restore(a.key(), a.notches(), a.locked());
        d.wheel.setTurns(turns);
        mastered.forEach(d.wheel::markMastered);
        d.hintsSeen.addAll(hints);
        d.goalCounts.putAll(counts);
        d.hammerOut = hammer;
        d.stashedPin = pin.orElse(null);
        return d;
    }));

    private float currentSe;
    private float maxSe;
    private Identifier techniqueId;
    private int selectedAbility;
    /** Remaining cooldown ticks, keyed by ability id. Persisted so relogging doesn't reset them. */
    private final Map<Identifier, Integer> cooldowns;
    private boolean domeUnlocked;
    /** Ticks left before the technique works again after a dome. Persisted, so relogging doesn't clear it. */
    private int burnoutTicks;
    /** Spatial Manipulation's Strain meter. Persisted, so relogging doesn't clear being Strained. */
    private StrainRules.State strain = new StrainRules.State(0f, 0, 0);
    /** Mahoraga's wheel: adaptations, persisted. */
    private final AdaptationRules.Wheel wheel = new AdaptationRules.Wheel();
    /** Learn by playing: hints already shown, and goal counters. Kept forever (copied on death). */
    private final java.util.Set<String> hintsSeen = new java.util.HashSet<>();
    private final Map<String, Integer> goalCounts = new java.util.HashMap<>();

    public java.util.Set<String> hintsSeen() { return hintsSeen; }

    /** Straw Doll: which of the two locked off-hand items is out (the hammer, or the doll). */
    private boolean hammerOut = true;
    /** Straw Doll: the doll's pinned link while the doll is stashed. */
    private dev.spiritarts.registry.ModComponents.Blood stashedPin;
    public boolean hammerOut() { return hammerOut; }
    public void setHammerOut(boolean v) { hammerOut = v; }
    public dev.spiritarts.registry.ModComponents.Blood stashedPin() { return stashedPin; }
    public void setStashedPin(dev.spiritarts.registry.ModComponents.Blood v) { stashedPin = v; }
    public Map<String, Integer> goalCounts() { return goalCounts; }

    /** A saved adaptation. */
    public record AdaptationSave(String key, int notches, boolean locked) {
        static final Codec<AdaptationSave> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("key").forGetter(AdaptationSave::key),
                Codec.INT.fieldOf("notches").forGetter(AdaptationSave::notches),
                Codec.BOOL.optionalFieldOf("locked", false).forGetter(AdaptationSave::locked)
        ).apply(i, AdaptationSave::new));

        static java.util.List<AdaptationSave> of(AdaptationRules.Wheel w) {
            java.util.List<AdaptationSave> out = new java.util.ArrayList<>();
            w.entries().forEach((k, e) -> out.add(new AdaptationSave(k, e.notches(), e.locked())));
            return out;
        }
    }

    // ---- runtime-only state ----
    private boolean reinforceRequested;
    private boolean reinforcementActive;
    private final Set<Identifier> activeToggles = new HashSet<>();
    /** The exact ability instance each running toggle was started with, so /reload can still shut it down. */
    private final Map<Identifier, ResolvedAbility<?>> liveToggles = new HashMap<>();

    public SpiritData(float currentSe, float maxSe, Identifier techniqueId, int selectedAbility,
                      Map<Identifier, Integer> cooldowns) {
        this(currentSe, maxSe, techniqueId, selectedAbility, cooldowns, false, 0);
    }

    public SpiritData(float currentSe, float maxSe, Identifier techniqueId, int selectedAbility,
                      Map<Identifier, Integer> cooldowns, boolean domeUnlocked, int burnoutTicks) {
        this.domeUnlocked = domeUnlocked;
        this.burnoutTicks = Math.max(0, burnoutTicks);
        this.maxSe = Math.max(1f, maxSe);
        this.currentSe = MathHelper.clamp(currentSe, 0f, this.maxSe);
        this.techniqueId = techniqueId;
        this.selectedAbility = selectedAbility;
        this.cooldowns = new HashMap<>(cooldowns);
    }

    public static SpiritData createDefault() {
        return new SpiritData(SpiritDefinitions.current().basics().energy().maxSe(), SpiritDefinitions.current().basics().energy().maxSe(), NO_TECHNIQUE, 0, Map.of());
    }

    public void rememberToggle(ResolvedAbility<?> ability) { liveToggles.put(ability.id(), ability); }
    public void forgetToggle(Identifier id) { liveToggles.remove(id); }
    @Nullable public ResolvedAbility<?> liveToggle(Identifier id) { return liveToggles.get(id); }

    public float currentSe() { return currentSe; }
    public float maxSe() { return maxSe; }
    public Identifier techniqueId() { return techniqueId; }
    public int selectedAbility() { return selectedAbility; }
    public boolean hasTechnique() { return !NO_TECHNIQUE.equals(techniqueId); }
    public float fraction() { return currentSe / maxSe; }

    public void setCurrentSe(float value) { this.currentSe = MathHelper.clamp(value, 0f, maxSe); }
    public void setMaxSe(float value) {
        this.maxSe = Math.max(1f, value);
        this.currentSe = Math.min(currentSe, maxSe);
    }
    /** Prefer TechniqueManager#setTechnique, which also shuts down running toggles. */
    public void setTechniqueId(Identifier id) {
        this.techniqueId = id;
        this.selectedAbility = 0;
    }
    public void setSelectedAbility(int index) { this.selectedAbility = index; }

    // ---- cooldowns ----
    public int cooldown(Identifier abilityId) { return cooldowns.getOrDefault(abilityId, 0); }
    public void setCooldown(Identifier abilityId, int ticks) {
        if (ticks <= 0) cooldowns.remove(abilityId);
        else cooldowns.put(abilityId, ticks);
    }
    public void clearCooldowns() { cooldowns.clear(); }
    /** Counts every cooldown down by one tick. */
    public void tickCooldowns() {
        cooldowns.replaceAll((id, t) -> t - 1);
        cooldowns.values().removeIf(t -> t <= 0);
    }

    // ---- toggles ----
    public boolean domeUnlocked() { return domeUnlocked; }
    public void setDomeUnlocked(boolean v) { this.domeUnlocked = v; }
    public int burnoutTicks() { return burnoutTicks; }
    public void setBurnoutTicks(int ticks) { this.burnoutTicks = Math.max(0, ticks); }
    public void tickBurnout() { if (burnoutTicks > 0) burnoutTicks--; }

    public AdaptationRules.Wheel wheel() { return wheel; }
    public StrainRules.State strain() { return strain; }
    public void setStrain(StrainRules.State s) { this.strain = s; }
    public boolean strained() { return StrainRules.strained(strain); }

    public boolean isToggleActive(Identifier abilityId) { return activeToggles.contains(abilityId); }
    public Set<Identifier> activeToggles() { return Collections.unmodifiableSet(activeToggles); }
    void setToggle(Identifier abilityId, boolean active) {
        if (active) activeToggles.add(abilityId);
        else activeToggles.remove(abilityId);
    }

    // ---- reinforcement ----
    public boolean reinforceRequested() { return reinforceRequested; }
    public void setReinforceRequested(boolean v) { this.reinforceRequested = v; }
    public boolean reinforcementActive() { return reinforcementActive; }
    void setReinforcementActive(boolean v) { this.reinforcementActive = v; }
}
