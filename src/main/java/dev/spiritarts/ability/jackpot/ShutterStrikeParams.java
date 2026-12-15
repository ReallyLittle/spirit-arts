package dev.spiritarts.ability.jackpot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record ShutterStrikeParams(double range, float damage, int rootTicks) {
    public static final MapCodec<ShutterStrikeParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("range", 7.0).forGetter(ShutterStrikeParams::range),
            Codec.FLOAT.optionalFieldOf("damage", 7f).forGetter(ShutterStrikeParams::damage),
            Codec.INT.optionalFieldOf("root_ticks", 30).forGetter(ShutterStrikeParams::rootTicks)
    ).apply(i, ShutterStrikeParams::new));

    public static Map<String, String> placeholders(ShutterStrikeParams p) {
        return Map.of("range", NumberText.of(p.range), "damage", NumberText.of(p.damage),
                "root", NumberText.of(p.rootTicks / 20.0));
    }
}
