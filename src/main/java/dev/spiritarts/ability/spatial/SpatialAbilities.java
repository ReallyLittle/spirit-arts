package dev.spiritarts.ability.spatial;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;

/** Ability types used by the Spatial Manipulation technique. */
public final class SpatialAbilities {
    private SpatialAbilities() {}

    public static final AbilityType<RepulseParams> REPULSE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("repulse"), RepulseParams.CODEC, new RepulseBehavior(), RepulseParams::placeholders));
    public static final AbilityType<AttractParams> ATTRACT = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("attract"), AttractParams.CODEC, new AttractBehavior(), AttractParams::placeholders));
    public static final AbilityType<InfinityBarrierParams> INFINITY_BARRIER = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("infinity_barrier"), InfinityBarrierParams.CODEC, new InfinityBarrierBehavior(),
            InfinityBarrierParams::placeholders));

    /** Forces class loading (idempotent). */
    public static void init() {}
}
