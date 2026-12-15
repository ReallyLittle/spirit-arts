package dev.spiritarts.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

/** A Reality Dome as written in {@code data/<ns>/spiritarts/dome/<id>.json}. Project 2 extends this. */
public record DomeDefinition(Identifier icon, float seCostFraction) {
    public static final Codec<DomeDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("icon").forGetter(DomeDefinition::icon),
            Codec.floatRange(0f, 10f).optionalFieldOf("se_cost_fraction", 0.8f).forGetter(DomeDefinition::seCostFraction)
    ).apply(i, DomeDefinition::new));
}
