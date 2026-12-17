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
                                JsonObject params, float strain, String requiresOffhand, int fingers) {
    public static final Codec<AbilityDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("type").forGetter(AbilityDefinition::type),
            Codec.floatRange(0f, Float.MAX_VALUE).fieldOf("se_cost").forGetter(AbilityDefinition::seCost),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("cooldown_ticks").forGetter(AbilityDefinition::cooldownTicks),
            Codec.floatRange(0f, Float.MAX_VALUE).optionalFieldOf("drain_per_tick", 0f).forGetter(AbilityDefinition::drainPerTick),
            Identifier.CODEC.fieldOf("icon").forGetter(AbilityDefinition::icon),
            JsonCodecs.JSON_OBJECT.optionalFieldOf("params", new JsonObject()).forGetter(AbilityDefinition::params),
            Codec.floatRange(0f, Float.MAX_VALUE).optionalFieldOf("strain", 0f).forGetter(AbilityDefinition::strain),
            Codec.STRING.optionalFieldOf("requires_offhand", "").forGetter(AbilityDefinition::requiresOffhand),
            Codec.intRange(0, 20).optionalFieldOf("fingers", 0).forGetter(AbilityDefinition::fingers)
    ).apply(i, AbilityDefinition::new));

    /** Without Strain (most techniques). */
    public AbilityDefinition(Identifier type, float seCost, int cooldownTicks, float drainPerTick, Identifier icon, JsonObject params) {
        this(type, seCost, cooldownTicks, drainPerTick, icon, params, 0f, "", 0);
    }

    public boolean isToggle() {
        return drainPerTick > 0f;
    }
}
