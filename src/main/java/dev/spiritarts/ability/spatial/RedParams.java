package dev.spiritarts.ability.spatial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record RedParams(double speed, double range, double damage, double burstRadius, double strength,
                        int blockRadius, double maxBreakHardness, int maxBlocks) {
    public static final MapCodec<RedParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("speed", 2.2).forGetter(RedParams::speed),
            Codec.DOUBLE.optionalFieldOf("range", 24.0).forGetter(RedParams::range),
            Codec.DOUBLE.optionalFieldOf("damage", 9.0).forGetter(RedParams::damage),
            Codec.DOUBLE.optionalFieldOf("burst_radius", 3.0).forGetter(RedParams::burstRadius),
            Codec.DOUBLE.optionalFieldOf("strength", 3.5).forGetter(RedParams::strength),
            Codec.INT.optionalFieldOf("block_radius", 2).forGetter(RedParams::blockRadius),
            Codec.DOUBLE.optionalFieldOf("max_break_hardness", 0.35).forGetter(RedParams::maxBreakHardness),
            Codec.INT.optionalFieldOf("max_blocks", 24).forGetter(RedParams::maxBlocks)
    ).apply(i, RedParams::new));

    public static Map<String, String> placeholders(RedParams p) {
        return Map.of("range", NumberText.of(p.range), "damage", NumberText.of(p.damage),
                "burst_radius", NumberText.of(p.burstRadius));
    }
}
