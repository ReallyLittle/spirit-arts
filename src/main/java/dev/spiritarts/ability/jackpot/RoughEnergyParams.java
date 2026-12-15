package dev.spiritarts.ability.jackpot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record RoughEnergyParams(double attackBonus) {
    public static final MapCodec<RoughEnergyParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("attack_bonus", 3.0).forGetter(RoughEnergyParams::attackBonus)
    ).apply(i, RoughEnergyParams::new));

    public static Map<String, String> placeholders(RoughEnergyParams p) {
        return Map.of("attack", NumberText.of(p.attackBonus));
    }
}
