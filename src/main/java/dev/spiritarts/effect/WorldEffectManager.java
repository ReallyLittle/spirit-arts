package dev.spiritarts.effect;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class WorldEffectManager {
    private WorldEffectManager() {}

    private static final Map<ServerWorld, List<WorldEffect>> EFFECTS = new IdentityHashMap<>();

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(WorldEffectManager::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            EFFECTS.forEach((world, list) -> list.forEach(e -> e.discard(world)));
            EFFECTS.clear();
        });
    }

    public static void add(ServerWorld world, WorldEffect effect) {
        EFFECTS.computeIfAbsent(world, w -> new ArrayList<>()).add(effect);
    }

    private static void tick(ServerWorld world) {
        List<WorldEffect> list = EFFECTS.get(world);
        if (list == null || list.isEmpty()) return;
        // Copy so effects may spawn other effects while ticking.
        for (WorldEffect effect : new ArrayList<>(list)) {
            if (!effect.tick(world)) list.remove(effect);
        }
    }
}
