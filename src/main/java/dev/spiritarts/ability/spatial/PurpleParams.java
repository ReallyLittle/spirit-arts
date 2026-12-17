package dev.spiritarts.ability.spatial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record PurpleParams(int chargeTicks, double length, double radius, double speed, double damage, double seFraction) {
    public static final MapCodec<PurpleParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.optionalFieldOf("charge_ticks", 30).forGetter(PurpleParams::chargeTicks),
            Codec.DOUBLE.optionalFieldOf("length", 48.0).forGetter(PurpleParams::length),
            Codec.DOUBLE.optionalFieldOf("radius", 1.5).forGetter(PurpleParams::radius),
            Codec.DOUBLE.optionalFieldOf("speed", 1.6).forGetter(PurpleParams::speed),
            Codec.DOUBLE.optionalFieldOf("damage", 28.0).forGetter(PurpleParams::damage),
            Codec.doubleRange(0, 1).optionalFieldOf("se_fraction", 0.0).forGetter(PurpleParams::seFraction)
    ).apply(i, PurpleParams::new));

    public static Map<String, String> placeholders(PurpleParams p) {
        return Map.of("charge", NumberText.of(p.chargeTicks / 20.0), "length", NumberText.of(p.length),
                "width", NumberText.of(p.radius * 2), "damage", NumberText.of(p.damage),
                "se_percent", NumberText.of(p.seFraction * 100));
    }
}
