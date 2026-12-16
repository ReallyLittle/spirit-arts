package dev.spiritarts.ability.spatial;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;

/** Ability types used by the Spatial Manipulation technique. */
public final class SpatialAbilities {
    private SpatialAbilities() {}

    public static final AbilityType<AttractParams> BLUE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("blue"), AttractParams.CODEC, new AttractBehavior(), AttractParams::placeholders));
    public static final AbilityType<RedParams> RED = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("red"), RedParams.CODEC, new RedBehavior(), RedParams::placeholders));
    public static final AbilityType<PurpleParams> HOLLOW_PURPLE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("hollow_purple"), PurpleParams.CODEC, new PurpleBehavior(), PurpleParams::placeholders));

    /** Forces class loading (idempotent). */
    public static void init() {}
}
