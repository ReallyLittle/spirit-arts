package dev.spiritarts.energy;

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
            Codec.BOOL.optionalFieldOf("technique_rolled", false).forGetter(SpiritData::techniqueRolled)
    ).apply(i, SpiritData::new));

    private float currentSe;
    private float maxSe;
    private Identifier techniqueId;
    private int selectedAbility;
    /** Remaining cooldown ticks, keyed by ability id. Persisted so relogging doesn't reset them. */
    private final Map<Identifier, Integer> cooldowns;
    /** Whether the player has already been given (or opted out of) a starting technique. */
    private boolean techniqueRolled;

    // ---- runtime-only state ----
    private boolean reinforceRequested;
    private boolean reinforcementActive;
    private final Set<Identifier> activeToggles = new HashSet<>();

    public SpiritData(float currentSe, float maxSe, Identifier techniqueId, int selectedAbility,
                      Map<Identifier, Integer> cooldowns, boolean techniqueRolled) {
        this.maxSe = Math.max(1f, maxSe);
        this.currentSe = MathHelper.clamp(currentSe, 0f, this.maxSe);
        this.techniqueId = techniqueId;
        this.selectedAbility = selectedAbility;
        this.cooldowns = new HashMap<>(cooldowns);
        this.techniqueRolled = techniqueRolled;
    }

    public static SpiritData createDefault() {
        return new SpiritData(SpiritDefinitions.current().basics().energy().maxSe(), SpiritDefinitions.current().basics().energy().maxSe(), NO_TECHNIQUE, 0, Map.of(), false);
    }

    public float currentSe() { return currentSe; }
    public float maxSe() { return maxSe; }
    public Identifier techniqueId() { return techniqueId; }
    public int selectedAbility() { return selectedAbility; }
    public boolean hasTechnique() { return !NO_TECHNIQUE.equals(techniqueId); }
    public float fraction() { return currentSe / maxSe; }
    public boolean techniqueRolled() { return techniqueRolled; }

    public void setCurrentSe(float value) { this.currentSe = MathHelper.clamp(value, 0f, maxSe); }
    public void setMaxSe(float value) {
        this.maxSe = Math.max(1f, value);
        this.currentSe = Math.min(currentSe, maxSe);
    }
    /** Prefer TechniqueManager#setTechnique, which also shuts down running toggles. */
    public void setTechniqueId(Identifier id) {
        this.techniqueId = id;
        this.selectedAbility = 0;
        this.techniqueRolled = true;
    }
    public void setSelectedAbility(int index) { this.selectedAbility = index; }
    public void markTechniqueRolled() { this.techniqueRolled = true; }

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
