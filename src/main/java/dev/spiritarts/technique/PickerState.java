package dev.spiritarts.technique;

import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who is choosing a technique, and where they are held while they do. */
public final class PickerState {
    private final Map<UUID, Vec3d> anchors = new HashMap<>();

    public void open(UUID player, Vec3d anchor) { anchors.put(player, anchor); }
    public void clear(UUID player) { anchors.remove(player); }
    public boolean isPicking(UUID player) { return anchors.containsKey(player); }
    @Nullable public Vec3d anchor(UUID player) { return anchors.get(player); }
}
