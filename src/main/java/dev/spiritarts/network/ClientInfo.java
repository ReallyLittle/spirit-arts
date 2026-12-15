package dev.spiritarts.network;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Map;

/** Display-ready definition info the server sends to clients for screens, tooltips and the HUD. */
public final class ClientInfo {
    private ClientInfo() {}

    public record Ability(Identifier id, Identifier icon, float seCost, int cooldownTicks, float drainPerTick,
                          boolean toggle, Map<String, String> placeholders) {
        public static final Codec<Ability> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Ability::id),
                Identifier.CODEC.fieldOf("icon").forGetter(Ability::icon),
                Codec.FLOAT.fieldOf("se_cost").forGetter(Ability::seCost),
                Codec.INT.fieldOf("cooldown_ticks").forGetter(Ability::cooldownTicks),
                Codec.FLOAT.fieldOf("drain_per_tick").forGetter(Ability::drainPerTick),
                Codec.BOOL.fieldOf("toggle").forGetter(Ability::toggle),
                Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("placeholders").forGetter(Ability::placeholders)
        ).apply(i, Ability::new));
    }

    public record Technique(Identifier id, Identifier icon, List<Identifier> abilities, Identifier domeId) {
        public static final Codec<Technique> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Technique::id),
                Identifier.CODEC.fieldOf("icon").forGetter(Technique::icon),
                Identifier.CODEC.listOf().fieldOf("abilities").forGetter(Technique::abilities),
                Identifier.CODEC.fieldOf("dome").forGetter(Technique::domeId)
        ).apply(i, Technique::new));
    }

    public record Dome(Identifier id, Identifier icon, float seCostFraction) {
        public static final Codec<Dome> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Dome::id),
                Identifier.CODEC.fieldOf("icon").forGetter(Dome::icon),
                Codec.FLOAT.fieldOf("se_cost_fraction").forGetter(Dome::seCostFraction)
        ).apply(i, Dome::new));
    }
}
