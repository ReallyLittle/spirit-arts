package dev.spiritarts.ability.jackpot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

/**
 * @param distance      how far the train carries Hakari
 * @param damage        to everyone it clips
 * @param windowTicks   how long he can snap back afterwards
 * @param cooldownTicks charged when the ride is over (the ability's own cooldown is 0 so the snap-back press works)
 * @param luckyChance   chance the cooldown is skipped
 */
public record ExpressLineParams(double distance, float damage, int windowTicks, int cooldownTicks, double luckyChance) {
    public static final MapCodec<ExpressLineParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(2, 32).optionalFieldOf("distance", 12.0).forGetter(ExpressLineParams::distance),
            Codec.floatRange(0, 100).optionalFieldOf("damage", 5f).forGetter(ExpressLineParams::damage),
            Codec.intRange(0, 400).optionalFieldOf("window_ticks", 60).forGetter(ExpressLineParams::windowTicks),
            Codec.intRange(0, 2400).optionalFieldOf("cooldown_ticks", 120).forGetter(ExpressLineParams::cooldownTicks),
            Codec.doubleRange(0, 1).optionalFieldOf("lucky_chance", 0.25).forGetter(ExpressLineParams::luckyChance)
    ).apply(i, ExpressLineParams::new));

    public static Map<String, String> placeholders(ExpressLineParams p) {
        return Map.of("distance", NumberText.of(p.distance), "damage", NumberText.of(p.damage),
                "window", NumberText.of(p.windowTicks / 20.0), "cooldown", NumberText.of(p.cooldownTicks / 20.0),
                "lucky", NumberText.of(p.luckyChance * 100));
    }
}
