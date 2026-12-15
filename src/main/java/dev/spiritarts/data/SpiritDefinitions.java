package dev.spiritarts.data;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;
import dev.spiritarts.ability.ResolvedAbility;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Immutable snapshot of every technique, ability, dome and the basics, built from datapacks. Replaced wholesale on
 * {@code /reload}; ids stay stable so per-player state keyed by ability id survives a reload.
 */
public final class SpiritDefinitions {
    public static final SpiritDefinitions EMPTY =
            new SpiritDefinitions(Map.of(), Map.of(), Map.of(), BasicsDefinition.DEFAULT);

    private static volatile SpiritDefinitions current = EMPTY;

    private final Map<Identifier, ResolvedAbility<?>> abilities;
    private final Map<Identifier, ResolvedTechnique> techniques;
    private final Map<Identifier, DomeDefinition> domes;
    private final BasicsDefinition basics;

    private SpiritDefinitions(Map<Identifier, ResolvedAbility<?>> abilities, Map<Identifier, ResolvedTechnique> techniques,
                              Map<Identifier, DomeDefinition> domes, BasicsDefinition basics) {
        this.abilities = Collections.unmodifiableMap(abilities);
        this.techniques = Collections.unmodifiableMap(techniques);
        this.domes = Collections.unmodifiableMap(domes);
        this.basics = basics;
    }

    public static SpiritDefinitions current() { return current; }
    public static void set(SpiritDefinitions definitions) { current = definitions; }

    @Nullable public ResolvedTechnique technique(Identifier id) { return techniques.get(id); }
    @Nullable public ResolvedAbility<?> ability(Identifier id) { return abilities.get(id); }
    @Nullable public DomeDefinition dome(Identifier id) { return domes.get(id); }
    public Collection<ResolvedTechnique> techniques() { return techniques.values(); }
    public Collection<ResolvedAbility<?>> abilities() { return abilities.values(); }
    public Map<Identifier, DomeDefinition> domes() { return domes; }
    public BasicsDefinition basics() { return basics; }

    /**
     * Builds a snapshot from raw JSON keyed by file id. Every file that fails to decode or references something
     * missing is skipped with exactly one line sent to {@code errorLog}.
     */
    public static SpiritDefinitions build(Map<Identifier, JsonElement> abilityJson, Map<Identifier, JsonElement> techniqueJson,
                                          Map<Identifier, JsonElement> domeJson, @Nullable JsonElement basicsJson,
                                          Consumer<String> errorLog) {
        BasicsDefinition basics = BasicsDefinition.DEFAULT;
        if (basicsJson != null) {
            DataResult<BasicsDefinition> r = BasicsDefinition.CODEC.parse(JsonOps.INSTANCE, basicsJson);
            if (r.error().isPresent()) {
                errorLog.accept("Using default basics; basics.json is invalid: " + r.error().get().message());
            } else {
                basics = r.getOrThrow();
            }
        }

        Map<Identifier, ResolvedAbility<?>> abilities = new TreeMap<>();
        for (Map.Entry<Identifier, JsonElement> e : new TreeMap<>(abilityJson).entrySet()) {
            ResolvedAbility<?> resolved = resolveAbility(e.getKey(), e.getValue(), errorLog);
            if (resolved != null) abilities.put(e.getKey(), resolved);
        }

        Map<Identifier, DomeDefinition> domes = new TreeMap<>();
        for (Map.Entry<Identifier, JsonElement> e : new TreeMap<>(domeJson).entrySet()) {
            DomeDefinition dome = decode(DomeDefinition.CODEC, "dome", e.getKey(), e.getValue(), errorLog);
            if (dome != null) domes.put(e.getKey(), dome);
        }

        Map<Identifier, ResolvedTechnique> techniques = new TreeMap<>();
        for (Map.Entry<Identifier, JsonElement> e : new TreeMap<>(techniqueJson).entrySet()) {
            Identifier id = e.getKey();
            TechniqueDefinition def = decode(TechniqueDefinition.CODEC, "technique", id, e.getValue(), errorLog);
            if (def == null) continue;
            List<ResolvedAbility<?>> list = new ArrayList<>();
            Identifier missing = null;
            for (Identifier abilityId : def.abilities()) {
                ResolvedAbility<?> a = abilities.get(abilityId);
                if (a == null) { missing = abilityId; break; }
                list.add(a);
            }
            if (missing != null) {
                errorLog.accept(skip("technique", id, "unknown or invalid ability " + missing));
                continue;
            }
            DomeDefinition dome = domes.get(def.ultimate());
            ResolvedAbility<?> ultimateAbility = dome == null ? abilities.get(def.ultimate()) : null;
            if (dome == null && ultimateAbility == null) {
                errorLog.accept(skip("technique", id, "unknown or invalid ultimate " + def.ultimate()));
                continue;
            }
            techniques.put(id, new ResolvedTechnique(id, def, List.copyOf(list), def.ultimate(), dome, ultimateAbility));
        }
        return new SpiritDefinitions(abilities, techniques, domes, basics);
    }

    @Nullable
    private static ResolvedAbility<?> resolveAbility(Identifier id, JsonElement json, Consumer<String> errorLog) {
        AbilityDefinition def = decode(AbilityDefinition.CODEC, "ability", id, json, errorLog);
        if (def == null) return null;
        AbilityType<?> type = AbilityTypes.get(def.type());
        if (type == null) {
            errorLog.accept(skip("ability", id, "unknown ability type " + def.type()));
            return null;
        }
        return withParams(id, def, type, errorLog);
    }

    @Nullable
    private static <P> ResolvedAbility<P> withParams(Identifier id, AbilityDefinition def, AbilityType<P> type,
                                                     Consumer<String> errorLog) {
        DataResult<P> params = type.paramsCodec().codec().parse(JsonOps.INSTANCE, def.params());
        if (params.error().isPresent()) {
            errorLog.accept(skip("ability", id, "bad params: " + params.error().get().message()));
            return null;
        }
        if (def.isToggle() != type.isToggle()) {
            errorLog.accept(skip("ability", id, type.isToggle()
                    ? "toggle type " + type.id() + " needs drain_per_tick > 0"
                    : "type " + type.id() + " is not a toggle; remove drain_per_tick"));
            return null;
        }
        return new ResolvedAbility<>(id, def, type, params.getOrThrow());
    }

    @Nullable
    private static <T> T decode(Codec<T> codec, String kind, Identifier id, JsonElement json, Consumer<String> errorLog) {
        DataResult<T> r = codec.parse(JsonOps.INSTANCE, json);
        if (r.error().isPresent()) {
            errorLog.accept(skip(kind, id, r.error().get().message()));
            return null;
        }
        return r.getOrThrow();
    }

    private static String skip(String kind, Identifier id, String reason) {
        return "Skipping " + kind + " " + id + ": " + reason;
    }
}
