package dev.spiritarts.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Numbers for the mechanics every player has (Spirit Energy, Reinforcement, Critical Soul Strike, In the Zone),
 * from {@code data/<ns>/spiritarts/basics.json}. Every field is optional; defaults are the prototype's values.
 */
public record BasicsDefinition(Energy energy, Reinforcement reinforcement, SoulStrike soulStrike,
                               SimpleDomain simpleDomain) {

    public record Energy(float maxSe, float baseRegenPerTick, float zoneRegenMultiplier) {
        public static final Energy DEFAULT = new Energy(1000f, 0.5f, 3.0f);
        public static final Codec<Energy> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("max_se", DEFAULT.maxSe).forGetter(Energy::maxSe),
                Codec.FLOAT.optionalFieldOf("base_regen_per_tick", DEFAULT.baseRegenPerTick).forGetter(Energy::baseRegenPerTick),
                Codec.FLOAT.optionalFieldOf("zone_regen_multiplier", DEFAULT.zoneRegenMultiplier).forGetter(Energy::zoneRegenMultiplier)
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

    public record SoulStrike(float windowTicks, float randomChance, float minCharge, float exponent,
                             float floorMultiplier, float seRestoreFraction, int zoneDurationTicks) {
        public static final SoulStrike DEFAULT = new SoulStrike(3.0f, 0.01f, 0.9f, 1.6f, 2.5f, 0.20f, 1200);
        public static final Codec<SoulStrike> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("window_ticks", DEFAULT.windowTicks).forGetter(SoulStrike::windowTicks),
                Codec.FLOAT.optionalFieldOf("random_chance", DEFAULT.randomChance).forGetter(SoulStrike::randomChance),
                Codec.FLOAT.optionalFieldOf("min_charge", DEFAULT.minCharge).forGetter(SoulStrike::minCharge),
                Codec.FLOAT.optionalFieldOf("exponent", DEFAULT.exponent).forGetter(SoulStrike::exponent),
                Codec.FLOAT.optionalFieldOf("floor_multiplier", DEFAULT.floorMultiplier).forGetter(SoulStrike::floorMultiplier),
                Codec.FLOAT.optionalFieldOf("se_restore_fraction", DEFAULT.seRestoreFraction).forGetter(SoulStrike::seRestoreFraction),
                Codec.INT.optionalFieldOf("zone_duration_ticks", DEFAULT.zoneDurationTicks).forGetter(SoulStrike::zoneDurationTicks)
        ).apply(i, SoulStrike::new));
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
            new BasicsDefinition(Energy.DEFAULT, Reinforcement.DEFAULT, SoulStrike.DEFAULT, SimpleDomain.DEFAULT);

    public static final Codec<BasicsDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Energy.CODEC.optionalFieldOf("energy", Energy.DEFAULT).forGetter(BasicsDefinition::energy),
            Reinforcement.CODEC.optionalFieldOf("reinforcement", Reinforcement.DEFAULT).forGetter(BasicsDefinition::reinforcement),
            SoulStrike.CODEC.optionalFieldOf("soul_strike", SoulStrike.DEFAULT).forGetter(BasicsDefinition::soulStrike),
            SimpleDomain.CODEC.optionalFieldOf("simple_domain", SimpleDomain.DEFAULT).forGetter(BasicsDefinition::simpleDomain)
    ).apply(i, BasicsDefinition::new));
}
