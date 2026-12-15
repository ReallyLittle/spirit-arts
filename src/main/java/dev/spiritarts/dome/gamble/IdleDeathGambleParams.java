package dev.spiritarts.dome.gamble;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record IdleDeathGambleParams(int spinIntervalTicks, int bonusGapTicks, float ballDamage, float doorDamage,
                                    int doorRootTicks) {
    public static final MapCodec<IdleDeathGambleParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.optionalFieldOf("spin_interval_ticks", 80).forGetter(IdleDeathGambleParams::spinIntervalTicks),
            Codec.INT.optionalFieldOf("bonus_gap_ticks", 40).forGetter(IdleDeathGambleParams::bonusGapTicks),
            Codec.FLOAT.optionalFieldOf("ball_damage", 3f).forGetter(IdleDeathGambleParams::ballDamage),
            Codec.FLOAT.optionalFieldOf("door_damage", 4f).forGetter(IdleDeathGambleParams::doorDamage),
            Codec.INT.optionalFieldOf("door_root_ticks", 30).forGetter(IdleDeathGambleParams::doorRootTicks)
    ).apply(i, IdleDeathGambleParams::new));
}
