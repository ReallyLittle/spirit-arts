package dev.spiritarts.ability.vessel;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.energy.SpiritAttachments;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.network.FingerSyncPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;

/** A player's eaten fingers (permanent) and the client sync, which also carries Yuji's sense. */
public final class Fingers {
    private Fingers() {}

    public static final Identifier TECHNIQUE = SpiritArts.id("vessel");

    public static boolean isVessel(ServerPlayerEntity p) { return TECHNIQUE.equals(SpiritEnergy.get(p).techniqueId()); }

    @SuppressWarnings("UnstableApiUsage")
    public static int get(ServerPlayerEntity p) { return p.getAttachedOrElse(SpiritAttachments.FINGERS, 0); }

    @SuppressWarnings("UnstableApiUsage")
    public static void set(ServerPlayerEntity p, int n) {
        p.setAttached(SpiritAttachments.FINGERS, Math.max(0, Math.min(VesselRules.MAX_FINGERS, n)));
        sync(p);
    }

    public static void sync(ServerPlayerEntity p) {
        if (!ServerPlayNetworking.canSend(p, FingerSyncPayload.ID)) return;
        Optional<Vec3d> s = isVessel(p) ? FingerTracker.nearest(p) : Optional.empty();
        Vec3d v = s.orElse(Vec3d.ZERO);
        ServerPlayNetworking.send(p, new FingerSyncPayload(get(p), s.isPresent(), v.x, v.y, v.z));
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) return;
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                if (!isVessel(p)) continue;
                sync(p);
                dev.spiritarts.progression.Guide.hint(p, "vessel_start");
            }
        });
    }
}
