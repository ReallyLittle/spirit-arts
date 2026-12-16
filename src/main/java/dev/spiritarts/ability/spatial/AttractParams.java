package dev.spiritarts.ability.spatial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record AttractParams(double range, double defaultDistance, int lifetimeTicks, double pullRadius,
                            double crushRadius, double crushDamage, double implodeDamage,
                            double dashSeCost, double dashStrain, double dashSpeed) {
    public static final MapCodec<AttractParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("range", 16.0).forGetter(AttractParams::range),
            Codec.DOUBLE.optionalFieldOf("default_distance", 9.0).forGetter(AttractParams::defaultDistance),
            Codec.INT.optionalFieldOf("lifetime_ticks", 70).forGetter(AttractParams::lifetimeTicks),
            Codec.DOUBLE.optionalFieldOf("pull_radius", 9.0).forGetter(AttractParams::pullRadius),
            Codec.DOUBLE.optionalFieldOf("crush_radius", 2.0).forGetter(AttractParams::crushRadius),
            Codec.DOUBLE.optionalFieldOf("crush_damage", 2.5).forGetter(AttractParams::crushDamage),
            Codec.DOUBLE.optionalFieldOf("implode_damage", 7.0).forGetter(AttractParams::implodeDamage),
            Codec.DOUBLE.optionalFieldOf("dash_se_cost", 60.0).forGetter(AttractParams::dashSeCost),
            Codec.DOUBLE.optionalFieldOf("dash_strain", 6.0).forGetter(AttractParams::dashStrain),
            Codec.DOUBLE.optionalFieldOf("dash_speed", 2.4).forGetter(AttractParams::dashSpeed)
    ).apply(i, AttractParams::new));

    public static Map<String, String> placeholders(AttractParams p) {
        return Map.of("range", NumberText.of(p.range), "pull_radius", NumberText.of(p.pullRadius),
                "crush_damage", NumberText.of(p.crushDamage), "implode_damage", NumberText.of(p.implodeDamage),
                "duration", NumberText.of(p.lifetimeTicks / 20.0), "dash_se", NumberText.of(p.dashSeCost));
    }
}
