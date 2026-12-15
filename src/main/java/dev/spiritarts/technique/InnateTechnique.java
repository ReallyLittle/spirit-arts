package dev.spiritarts.technique;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Base class for every Innate Technique: exactly three standard abilities (cycled with R,
 * used with V) plus one ultimate (G, gated behind {@link #ultimateThreshold()} SE).
 * Register new techniques with {@link TechniqueRegistry#register}.
 */
public abstract class InnateTechnique {
    public static final int ABILITY_COUNT = 3;

    private final Identifier id;
    private final List<Ability> abilities;

    protected InnateTechnique(Identifier id, Ability first, Ability second, Ability third) {
        this.id = id;
        this.abilities = List.of(first, second, third);
    }

    public final Identifier id() { return id; }
    public final List<Ability> abilities() { return abilities; }
    public final Ability ability(int index) { return abilities.get(Math.floorMod(index, ABILITY_COUNT)); }

    public Text name() {
        return Text.translatable("technique." + id.getNamespace() + "." + id.getPath());
    }

    /** Fraction of max SE required to cast the ultimate. */
    public float ultimateThreshold() { return 0.8f; }

    /**
     * Cast this technique's ultimate (its Reality Dome). Called only once the SE threshold is met.
     * The implementation is responsible for spending SE.
     *
     * @return true if it was cast
     */
    public abstract boolean activateUltimate(ServerPlayerEntity caster);
}
