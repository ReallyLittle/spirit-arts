package dev.spiritarts.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

import java.util.List;

/** A technique as written in {@code data/<ns>/spiritarts/technique/<id>.json}: 1 to 3 abilities and a dome. */
public record TechniqueDefinition(List<Identifier> abilities, Identifier ultimate, Identifier icon) {
    /** The most abilities a technique can have (the HUD has this many slots). */
    public static final int ABILITY_COUNT = 3;

    private static final Codec<List<Identifier>> ABILITY_LIST = Identifier.CODEC.listOf().validate(list ->
            !list.isEmpty() && list.size() <= ABILITY_COUNT ? DataResult.success(list)
                    : DataResult.error(() -> "A technique needs 1 to " + ABILITY_COUNT + " abilities, got " + list.size()));

    public static final Codec<TechniqueDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            ABILITY_LIST.fieldOf("abilities").forGetter(TechniqueDefinition::abilities),
            Identifier.CODEC.fieldOf("ultimate").forGetter(TechniqueDefinition::ultimate),
            Identifier.CODEC.fieldOf("icon").forGetter(TechniqueDefinition::icon)
    ).apply(i, TechniqueDefinition::new));
}
