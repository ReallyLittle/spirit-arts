package dev.spiritarts.data;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.SpiritArts;
import net.minecraft.util.Identifier;

/**
 * A Reality Dome as written in {@code data/<ns>/spiritarts/dome/<id>.json}. {@code type} picks the Java dome type that
 * gives the dome its sure-hit; {@code params} is decoded by that type.
 */
public record DomeDefinition(Identifier type, Identifier icon, float seCostFraction, float backlashPctPerHp, int radius,
                             int maxDurationTicks, int windupTicks, float wallHp, float refinement, JsonObject params) {
    public static final Identifier DEFAULT_TYPE = SpiritArts.id("sensory_void");

    public static final Codec<DomeDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.optionalFieldOf("type", DEFAULT_TYPE).forGetter(DomeDefinition::type),
            Identifier.CODEC.fieldOf("icon").forGetter(DomeDefinition::icon),
            Codec.floatRange(0f, 10f).optionalFieldOf("se_cost_fraction", 0.8f).forGetter(DomeDefinition::seCostFraction),
            Codec.floatRange(0.01f, 100f).optionalFieldOf("backlash_pct_per_hp", 4f).forGetter(DomeDefinition::backlashPctPerHp),
            Codec.intRange(2, 64).optionalFieldOf("radius", 18).forGetter(DomeDefinition::radius),
            Codec.intRange(1, 72000).optionalFieldOf("max_duration_ticks", 600).forGetter(DomeDefinition::maxDurationTicks),
            Codec.intRange(0, 200).optionalFieldOf("windup_ticks", 20).forGetter(DomeDefinition::windupTicks),
            Codec.floatRange(1f, 100000f).optionalFieldOf("wall_hp", 200f).forGetter(DomeDefinition::wallHp),
            Codec.floatRange(0.1f, 10f).optionalFieldOf("refinement", 1f).forGetter(DomeDefinition::refinement),
            JsonCodecs.JSON_OBJECT.optionalFieldOf("params", new JsonObject()).forGetter(DomeDefinition::params)
    ).apply(i, DomeDefinition::new));
}
