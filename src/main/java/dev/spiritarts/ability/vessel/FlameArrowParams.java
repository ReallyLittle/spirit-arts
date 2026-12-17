package dev.spiritarts.ability.vessel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record FlameArrowParams(int chargeTicks, double speed, double range, float damage, float power) {
    public static final MapCodec<FlameArrowParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(0, 200).optionalFieldOf("charge_ticks", 20).forGetter(FlameArrowParams::chargeTicks),
            Codec.doubleRange(0.5, 6).optionalFieldOf("speed", 2.2).forGetter(FlameArrowParams::speed),
            Codec.doubleRange(4, 160).optionalFieldOf("range", 64.0).forGetter(FlameArrowParams::range),
            Codec.floatRange(0, 200).optionalFieldOf("damage", 14f).forGetter(FlameArrowParams::damage),
            Codec.floatRange(0, 8).optionalFieldOf("power", 3f).forGetter(FlameArrowParams::power)
    ).apply(i, FlameArrowParams::new));

    public static Map<String, String> placeholders(FlameArrowParams p) {
        return Map.of("charge", NumberText.of(p.chargeTicks / 20.0), "range", NumberText.of(p.range),
                "damage", NumberText.of(p.damage));
    }
}
