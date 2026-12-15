package dev.spiritarts.dome;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import dev.spiritarts.SpiritArts;
import dev.spiritarts.data.DomeDefinition;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Registry of dome types. Register during mod initialization. */
public final class DomeTypes {
    private static final Map<Identifier, DomeType<?>> TYPES = new HashMap<>();

    private DomeTypes() {}

    public static <P> DomeType<P> register(DomeType<P> type) {
        if (TYPES.putIfAbsent(type.id(), type) != null) throw new IllegalStateException("Duplicate dome type: " + type.id());
        return type;
    }

    @Nullable
    public static DomeType<?> get(Identifier id) { return TYPES.get(id); }

    /** Resolves a dome definition against its type, or null (logged) if the type is unknown or params are bad. */
    @Nullable
    public static ResolvedDome<?> resolve(Identifier domeId, DomeDefinition def) {
        DomeType<?> type = TYPES.get(def.type());
        if (type == null) {
            SpiritArts.LOGGER.error("Dome {} has unknown type {}", domeId, def.type());
            return null;
        }
        return withParams(domeId, def, type);
    }

    @Nullable
    private static <P> ResolvedDome<P> withParams(Identifier id, DomeDefinition def, DomeType<P> type) {
        DataResult<P> params = type.paramsCodec().codec().parse(JsonOps.INSTANCE, def.params());
        if (params.error().isPresent()) {
            SpiritArts.LOGGER.error("Dome {} has bad params: {}", id, params.error().get().message());
            return null;
        }
        return new ResolvedDome<>(id, def, type, params.getOrThrow());
    }
}
