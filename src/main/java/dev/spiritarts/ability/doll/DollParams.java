package dev.spiritarts.ability.doll;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;
import dev.spiritarts.data.UltimateCost;

import java.util.HashMap;
import java.util.Map;

/** Params for Straw Doll's abilities. */
public final class DollParams {
    private DollParams() {}

    public record HammerFlick(float damage, float speed) {
        public static final MapCodec<HammerFlick> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.optionalFieldOf("damage", 4f).forGetter(HammerFlick::damage),
                Codec.FLOAT.optionalFieldOf("speed", 2.5f).forGetter(HammerFlick::speed)
        ).apply(i, HammerFlick::new));

        public static Map<String, String> placeholders(HammerFlick p) {
            return Map.of("damage", NumberText.of(p.damage), "fresh", NumberText.of(DollRules.FRESH_TICKS / 1200.0));
        }
    }

    /** A fan of nails hammered out at once: damage only, no blood. */
    public record NailBurst(int nails, float damage, float speed, float spreadDegrees) {
        public static final MapCodec<NailBurst> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("nails", 5).forGetter(NailBurst::nails),
                Codec.FLOAT.optionalFieldOf("damage", 3f).forGetter(NailBurst::damage),
                Codec.FLOAT.optionalFieldOf("speed", 2.2f).forGetter(NailBurst::speed),
                Codec.FLOAT.optionalFieldOf("spread_degrees", 30f).forGetter(NailBurst::spreadDegrees)
        ).apply(i, NailBurst::new));

        public static Map<String, String> placeholders(NailBurst p) {
            return Map.of("nails", NumberText.of(p.nails), "damage", NumberText.of(p.damage));
        }
    }

    public record Resonance() {
        public static final MapCodec<Resonance> CODEC = MapCodec.unit(new Resonance());
    }

    public record MassResonance(float seCostFraction, float backlashPctPerHp) implements UltimateCost {
        public static final MapCodec<MassResonance> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.optionalFieldOf("se_cost_fraction", 0.8f).forGetter(MassResonance::seCostFraction),
                Codec.FLOAT.optionalFieldOf("backlash_pct_per_hp", 4f).forGetter(MassResonance::backlashPctPerHp)
        ).apply(i, MassResonance::new));

        public static Map<String, String> placeholders(MassResonance p) {
            Map<String, String> m = new HashMap<>(parts());
            m.put("percent", NumberText.of(p.seCostFraction * 100));
            m.put("backlash", NumberText.of(p.backlashPctPerHp));
            return m;
        }
    }

    /** The body-part numbers every Resonance description shows. */
    public static Map<String, String> parts() {
        Map<String, String> m = new HashMap<>();
        var head = DollRules.effect(DollRules.BodyPart.HEAD);
        var torso = DollRules.effect(DollRules.BodyPart.TORSO);
        var arm = DollRules.effect(DollRules.BodyPart.ARM);
        var leg = DollRules.effect(DollRules.BodyPart.LEG);
        m.put("head", NumberText.of(head.damage()));
        m.put("blind", NumberText.of(head.blindTicks() / 20.0));
        m.put("nausea", NumberText.of(head.nauseaTicks() / 20.0));
        m.put("torso", NumberText.of(torso.damage()));
        m.put("drain", NumberText.of(torso.seDrainFraction() * 100));
        m.put("arm", NumberText.of(arm.damage()));
        m.put("disarm", NumberText.of(arm.disarmTicks() / 20.0));
        m.put("leg", NumberText.of(leg.damage()));
        m.put("stun", NumberText.of(leg.stunTicks() / 20.0));
        m.put("window", NumberText.of(DollRules.PICK_TICKS / 20.0));
        return m;
    }
}
