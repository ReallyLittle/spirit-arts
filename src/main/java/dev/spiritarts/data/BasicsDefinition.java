package dev.spiritarts.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Numbers for the mechanics every player has (Spirit Energy, Reinforcement, Black Flash, In the Zone),
 * from {@code data/<ns>/spiritarts/basics.json}. Every field is optional; defaults are the prototype's values.
 */
public record BasicsDefinition(Energy energy, Reinforcement reinforcement, BlackFlash blackFlash,
                               SimpleDomain simpleDomain) {

    public record Energy(float maxSe, float baseRegenPerTick) {
        public static final Energy DEFAULT = new Energy(1000f, 0.5f);
        public static final Codec<Energy> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("max_se", DEFAULT.maxSe).forGetter(Energy::maxSe),
                Codec.FLOAT.optionalFieldOf("base_regen_per_tick", DEFAULT.baseRegenPerTick).forGetter(Energy::baseRegenPerTick)
        ).apply(i, Energy::new));
    }

    public record Reinforcement(float drainPerTick, double attackBonus, double jumpBonus, double safeFallBonus,
                                float damageReduction) {
        public static final Reinforcement DEFAULT = new Reinforcement(1.5f, 0.35, 0.5, 4.0, 0.30f);
        public static final Codec<Reinforcement> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("drain_per_tick", DEFAULT.drainPerTick).forGetter(Reinforcement::drainPerTick),
                Codec.DOUBLE.optionalFieldOf("attack_bonus", DEFAULT.attackBonus).forGetter(Reinforcement::attackBonus),
                Codec.DOUBLE.optionalFieldOf("jump_bonus", DEFAULT.jumpBonus).forGetter(Reinforcement::jumpBonus),
                Codec.DOUBLE.optionalFieldOf("safe_fall_bonus", DEFAULT.safeFallBonus).forGetter(Reinforcement::safeFallBonus),
                Codec.FLOAT.optionalFieldOf("damage_reduction", DEFAULT.damageReduction).forGetter(Reinforcement::damageReduction)
        ).apply(i, Reinforcement::new));
    }

    /** Black Flash: timing window after the swing recharges, widened by each one in a row while In the Zone. */
    public record BlackFlash(float baseWindowTicks, float windowPerChain, int chainCap, float exponent,
                             float floorMultiplier, float seRestoreFraction, int zoneDurationTicks,
                             int focusHits, int focusDrainTicks, int primedTicks) {
        public static final BlackFlash DEFAULT = new BlackFlash(5.0f, 2.0f, 4, 1.6f, 2.5f, 0.20f, 200, 4, 100, 160);
        public static final Codec<BlackFlash> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("base_window_ticks", DEFAULT.baseWindowTicks).forGetter(BlackFlash::baseWindowTicks),
                Codec.FLOAT.optionalFieldOf("window_per_chain", DEFAULT.windowPerChain).forGetter(BlackFlash::windowPerChain),
                Codec.INT.optionalFieldOf("chain_cap", DEFAULT.chainCap).forGetter(BlackFlash::chainCap),
                Codec.FLOAT.optionalFieldOf("exponent", DEFAULT.exponent).forGetter(BlackFlash::exponent),
                Codec.FLOAT.optionalFieldOf("floor_multiplier", DEFAULT.floorMultiplier).forGetter(BlackFlash::floorMultiplier),
                Codec.FLOAT.optionalFieldOf("se_restore_fraction", DEFAULT.seRestoreFraction).forGetter(BlackFlash::seRestoreFraction),
                Codec.INT.optionalFieldOf("zone_duration_ticks", DEFAULT.zoneDurationTicks).forGetter(BlackFlash::zoneDurationTicks),
                Codec.INT.optionalFieldOf("focus_hits", DEFAULT.focusHits).forGetter(BlackFlash::focusHits),
                Codec.INT.optionalFieldOf("focus_drain_ticks", DEFAULT.focusDrainTicks).forGetter(BlackFlash::focusDrainTicks),
                Codec.INT.optionalFieldOf("primed_ticks", DEFAULT.primedTicks).forGetter(BlackFlash::primedTicks)
        ).apply(i, BlackFlash::new));
    }

    /** The counter to a dome's sure-hit: a small circle that holds while you stand still. */
    public record SimpleDomain(float radius, float drainPerTick, int holdTicks) {
        public static final SimpleDomain DEFAULT = new SimpleDomain(2.5f, 0.4f, 120);
        public static final Codec<SimpleDomain> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("radius", DEFAULT.radius).forGetter(SimpleDomain::radius),
                Codec.FLOAT.optionalFieldOf("drain_per_tick", DEFAULT.drainPerTick).forGetter(SimpleDomain::drainPerTick),
                Codec.INT.optionalFieldOf("hold_ticks", DEFAULT.holdTicks).forGetter(SimpleDomain::holdTicks)
        ).apply(i, SimpleDomain::new));
    }

    public static final BasicsDefinition DEFAULT =
            new BasicsDefinition(Energy.DEFAULT, Reinforcement.DEFAULT, BlackFlash.DEFAULT, SimpleDomain.DEFAULT);

    public static final Codec<BasicsDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Energy.CODEC.optionalFieldOf("energy", Energy.DEFAULT).forGetter(BasicsDefinition::energy),
            Reinforcement.CODEC.optionalFieldOf("reinforcement", Reinforcement.DEFAULT).forGetter(BasicsDefinition::reinforcement),
            BlackFlash.CODEC.optionalFieldOf("black_flash", BlackFlash.DEFAULT).forGetter(BasicsDefinition::blackFlash),
            SimpleDomain.CODEC.optionalFieldOf("simple_domain", SimpleDomain.DEFAULT).forGetter(BasicsDefinition::simpleDomain)
    ).apply(i, BasicsDefinition::new));
}
