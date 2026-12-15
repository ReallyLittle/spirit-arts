package dev.spiritarts.dome;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** The block shape of a dome: a hollow hemisphere of the given radius plus a floor disk one block below its centre. */
public final class DomeShape {
    private DomeShape() {}

    /**
     * Offsets from the centre block for every barrier position, skipping those whose world Y ({@code centerY + y})
     * falls outside {@code [minY, maxY]}.
     */
    public static List<BlockPos> shell(int radius, int minY, int maxY, int centerY) {
        List<BlockPos> out = new ArrayList<>();
        double inner = radius - 0.5, outer = radius + 0.5;
        double in2 = inner * inner, out2 = outer * outer;
        for (int y = -1; y <= radius; y++) {
            int wy = centerY + y;
            if (wy < minY || wy > maxY) continue;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    double flat = x * x + z * z;
                    if (y == -1) {
                        if (flat < out2) out.add(new BlockPos(x, y, z));
                    } else {
                        double d = flat + y * y;
                        if (d >= in2 && d < out2) out.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return out;
    }

    /** Is {@code pos} inside the dome: no lower than one block below the centre, and closer than the radius. */
    public static boolean contains(Vec3d center, double radius, Vec3d pos) {
        if (pos.y < center.y - 1) return false;
        double dx = pos.x - center.x, dy = Math.max(0, pos.y - center.y), dz = pos.z - center.z;
        return dx * dx + dy * dy + dz * dz < radius * radius;
    }
}
