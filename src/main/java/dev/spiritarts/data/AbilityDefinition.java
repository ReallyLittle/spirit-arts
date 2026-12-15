package dev.spiritarts.data;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

/**
 * One ability as written in {@code data/<ns>/spiritarts/ability/<id>.json}. {@code params} is decoded later by the
 * ability type's own params codec.
 */
public record AbilityDefinition(Identifier type, float seCost, int cooldownTicks, float drainPerTick, Identifier icon,
                                JsonObject params) {
    public static final Codec<AbilityDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("type").forGetter(AbilityDefinition::type),
            Codec.floatRange(0f, Float.MAX_VALUE).fieldOf("se_cost").forGetter(AbilityDefinition::seCost),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("cooldown_ticks").forGetter(AbilityDefinition::cooldownTicks),
            Codec.floatRange(0f, Float.MAX_VALUE).optionalFieldOf("drain_per_tick", 0f).forGetter(AbilityDefinition::drainPerTick),
            Identifier.CODEC.fieldOf("icon").forGetter(AbilityDefinition::icon),
            JsonCodecs.JSON_OBJECT.optionalFieldOf("params", new JsonObject()).forGetter(AbilityDefinition::params)
    ).apply(i, AbilityDefinition::new));

    public boolean isToggle() {
        return drainPerTick > 0f;
    }
}
