package dev.spiritarts.client;

import dev.spiritarts.network.FingerSyncPayload;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** The local player's finger count and Yuji's sense, as last synced. */
public final class ClientFingers {
    private ClientFingers() {}

    public static int count;
    @Nullable public static Vec3d sense;

    static void update(FingerSyncPayload p) {
        count = p.fingers();
        sense = p.sensed() ? new Vec3d(p.x(), p.y(), p.z()) : null;
    }
}
