package dev.spiritarts.ability.vessel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

/** Dismantle (ranged) and, while sneaking, Cleave (close). */
public record SliceParams(double range, float damage, float maxHardness, int maxBlocks,
                          int cleaveFingers, double cleaveRange, float cleaveBase, float cleaveFraction, float cleaveCap) {
    public static final MapCodec<SliceParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(2, 64).optionalFieldOf("range", 24.0).forGetter(SliceParams::range),
            Codec.floatRange(0, 200).optionalFieldOf("damage", 8f).forGetter(SliceParams::damage),
            Codec.floatRange(0, 100).optionalFieldOf("max_hardness", 3f).forGetter(SliceParams::maxHardness),
            Codec.intRange(0, 256).optionalFieldOf("max_blocks", 12).forGetter(SliceParams::maxBlocks),
            Codec.intRange(0, 20).optionalFieldOf("cleave_fingers", 8).forGetter(SliceParams::cleaveFingers),
            Codec.doubleRange(1, 8).optionalFieldOf("cleave_range", 3.5).forGetter(SliceParams::cleaveRange),
            Codec.floatRange(0, 200).optionalFieldOf("cleave_base", 6f).forGetter(SliceParams::cleaveBase),
            Codec.floatRange(0, 1).optionalFieldOf("cleave_fraction", 0.25f).forGetter(SliceParams::cleaveFraction),
            Codec.floatRange(0, 500).optionalFieldOf("cleave_cap", 30f).forGetter(SliceParams::cleaveCap)
    ).apply(i, SliceParams::new));

    public static Map<String, String> placeholders(SliceParams p) {
        return Map.of("range", NumberText.of(p.range), "damage", NumberText.of(p.damage), "cleave_fingers", NumberText.of(p.cleaveFingers),
                "cleave_range", NumberText.of(p.cleaveRange), "cleave_base", NumberText.of(p.cleaveBase),
                "cleave_percent", NumberText.of(p.cleaveFraction * 100), "cleave_cap", NumberText.of(p.cleaveCap));
    }
}
