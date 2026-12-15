package dev.spiritarts.dome;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** The block shape of a dome: a hollow sphere of the given radius around its centre, above and below ground. */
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
        for (int y = -radius; y <= radius; y++) {
            int wy = centerY + y;
            if (wy < minY || wy > maxY) continue;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    double d = x * x + y * y + z * z;
                    if (d >= in2 && d < out2) out.add(new BlockPos(x, y, z));
                }
            }
        }
        return out;
    }

    /** Is {@code pos} inside the sphere. */
    public static boolean contains(Vec3d center, double radius, Vec3d pos) {
        return center.squaredDistanceTo(pos) < radius * radius;
    }
}
