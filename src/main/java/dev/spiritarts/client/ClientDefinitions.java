package dev.spiritarts.client;

import dev.spiritarts.data.BasicsDefinition;
import dev.spiritarts.network.ClientInfo;
import dev.spiritarts.network.DefinitionsSyncPayload;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Client copy of the server's definitions, received on join and after every /reload. */
public final class ClientDefinitions {
    private ClientDefinitions() {}

    private static Map<Identifier, ClientInfo.Technique> techniques = Map.of();
    private static Map<Identifier, ClientInfo.Ability> abilities = Map.of();
    private static Map<Identifier, ClientInfo.Dome> domes = Map.of();
    private static BasicsDefinition basics = BasicsDefinition.DEFAULT;

    static void apply(DefinitionsSyncPayload p) {
        techniques = index(p.techniques(), ClientInfo.Technique::id);
        abilities = index(p.abilities(), ClientInfo.Ability::id);
        domes = index(p.domes(), ClientInfo.Dome::id);
        basics = p.basics();
    }

    static void reset() {
        techniques = Map.of();
        abilities = Map.of();
        domes = Map.of();
        basics = BasicsDefinition.DEFAULT;
    }

    @Nullable public static ClientInfo.Technique technique(Identifier id) { return techniques.get(id); }
    @Nullable public static ClientInfo.Ability ability(Identifier id) { return abilities.get(id); }
    @Nullable public static ClientInfo.Dome dome(Identifier id) { return domes.get(id); }
    public static List<ClientInfo.Technique> techniques() { return List.copyOf(techniques.values()); }
    public static BasicsDefinition basics() { return basics; }

    private static <T> Map<Identifier, T> index(List<T> list, java.util.function.Function<T, Identifier> key) {
        Map<Identifier, T> map = new LinkedHashMap<>();
        for (T t : list) map.put(key.apply(t), t);
        return map;
    }
}
