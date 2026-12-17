package dev.spiritarts.dome.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * @param intervalTicks   soul damage lands once per this many ticks inside
 * @param damage          soul damage per hit (ignores armour)
 * @param stepTicks       one max heart is lost per this many ticks inside
 * @param floor           max health never drops below this
 * @param restoreTicks    lost max health returns this long after the last soul hit
 */
public record SelfEmbodimentParams(int intervalTicks, float damage, int stepTicks, float floor, int restoreTicks) {
    public static final MapCodec<SelfEmbodimentParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 1200).optionalFieldOf("interval_ticks", 20).forGetter(SelfEmbodimentParams::intervalTicks),
            Codec.floatRange(0, 100).optionalFieldOf("damage", 2f).forGetter(SelfEmbodimentParams::damage),
            Codec.intRange(1, 1200).optionalFieldOf("step_ticks", 40).forGetter(SelfEmbodimentParams::stepTicks),
            Codec.floatRange(1, 1024).optionalFieldOf("floor", 6f).forGetter(SelfEmbodimentParams::floor),
            Codec.intRange(0, 72000).optionalFieldOf("restore_ticks", 1200).forGetter(SelfEmbodimentParams::restoreTicks)
    ).apply(i, SelfEmbodimentParams::new));
}
