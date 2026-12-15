package dev.spiritarts.ability.spatial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record RepulseParams(double radius, double damage, double strength, int blockRadius, double maxBreakHardness,
                            int maxBlocks) {
    public static final MapCodec<RepulseParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("radius", 7.0).forGetter(RepulseParams::radius),
            Codec.DOUBLE.optionalFieldOf("damage", 5.0).forGetter(RepulseParams::damage),
            Codec.DOUBLE.optionalFieldOf("strength", 2.2).forGetter(RepulseParams::strength),
            Codec.INT.optionalFieldOf("block_radius", 4).forGetter(RepulseParams::blockRadius),
            Codec.DOUBLE.optionalFieldOf("max_break_hardness", 0.35).forGetter(RepulseParams::maxBreakHardness),
            Codec.INT.optionalFieldOf("max_blocks", 48).forGetter(RepulseParams::maxBlocks)
    ).apply(i, RepulseParams::new));

    public static Map<String, String> placeholders(RepulseParams p) {
        return Map.of("radius", NumberText.of(p.radius), "damage", NumberText.of(p.damage),
                "block_radius", NumberText.of(p.blockRadius));
    }
}
