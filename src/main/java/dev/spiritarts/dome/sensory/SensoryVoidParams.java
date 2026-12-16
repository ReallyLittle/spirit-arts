package dev.spiritarts.dome.sensory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * @param spareRadius    anyone this close to the caster (touching them) is spared
 * @param lingerMaxTicks longest the paralysis lasts after the dome ends
 * @param lingerDivisor  ticks spent exposed per tick of lingering paralysis
 */
public record SensoryVoidParams(double spareRadius, int lingerMaxTicks, double lingerDivisor) {
    public static final MapCodec<SensoryVoidParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(0, 8).optionalFieldOf("spare_radius", 1.0).forGetter(SensoryVoidParams::spareRadius),
            Codec.intRange(0, 72000).optionalFieldOf("linger_max_ticks", 200).forGetter(SensoryVoidParams::lingerMaxTicks),
            Codec.doubleRange(1, 100).optionalFieldOf("linger_divisor", 3.0).forGetter(SensoryVoidParams::lingerDivisor)
    ).apply(i, SensoryVoidParams::new));
}
