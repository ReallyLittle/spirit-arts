package dev.spiritarts.ability.spatial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record InfinityBarrierParams(double fieldRadius, double coreRadius, double mobRadius, float blockHitCost) {
    public static final MapCodec<InfinityBarrierParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("field_radius", 5.0).forGetter(InfinityBarrierParams::fieldRadius),
            Codec.DOUBLE.optionalFieldOf("core_radius", 1.1).forGetter(InfinityBarrierParams::coreRadius),
            Codec.DOUBLE.optionalFieldOf("mob_radius", 3.5).forGetter(InfinityBarrierParams::mobRadius),
            Codec.FLOAT.optionalFieldOf("block_hit_cost", 25f).forGetter(InfinityBarrierParams::blockHitCost)
    ).apply(i, InfinityBarrierParams::new));

    public static Map<String, String> placeholders(InfinityBarrierParams p) {
        return Map.of("field_radius", NumberText.of(p.fieldRadius), "block_cost", NumberText.of(p.blockHitCost));
    }
}
