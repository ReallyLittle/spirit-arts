package dev.spiritarts.ability.vessel;

import dev.spiritarts.entity.FingerBearerEntity;
import dev.spiritarts.registry.ModItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Keeps track of loaded fingers (lying on the ground) and Finger Bearers for Yuji's sense, and returns a finger to the
 * world's pool when one is destroyed: burnt, despawned, fallen into the void, or a bearer removed without dying.
 */
public final class FingerTracker {
    private FingerTracker() {}

    private static final Set<Entity> LOADED = new HashSet<>();

    public static boolean holdsFinger(Entity e) {
        return e instanceof FingerBearerEntity || (e instanceof ItemEntity i && i.getStack().isOf(ModItems.CURSED_FINGER));
    }

    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((e, w) -> { if (holdsFinger(e)) LOADED.add(e); });
        ServerEntityEvents.ENTITY_UNLOAD.register((e, w) -> {
            if (!LOADED.remove(e)) return;
            Entity.RemovalReason why = e.getRemovalReason();
            if (why == null || !why.shouldDestroy()) return; // unloaded with its chunk: still exists
            boolean destroyed = switch (e) {
                case ItemEntity i -> !i.getStack().isEmpty();                  // picked up leaves it empty
                case FingerBearerEntity b -> why == Entity.RemovalReason.DISCARDED; // died: it dropped its finger
                default -> false;
            };
            if (destroyed) FingerLedger.get(w.getServer()).lost();
        });
    }

    public static Optional<Vec3d> nearest(ServerPlayerEntity p) {
        return LOADED.stream().filter(e -> e.getWorld() == p.getWorld() && !e.isRemoved())
                .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(p))).map(Entity::getPos);
    }
}
