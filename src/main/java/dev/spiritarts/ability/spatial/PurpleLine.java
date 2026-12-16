package dev.spiritarts.ability.spatial;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** The blocks Hollow Purple erases: every block whose centre lies within {@code radius} of a line segment. */
public final class PurpleLine {
    private PurpleLine() {}

    public static List<BlockPos> cells(Vec3d from, Vec3d dir, double length, double radius, Predicate<BlockPos> protectedPos) {
        Vec3d d = dir.normalize();
        Vec3d to = from.add(d.multiply(length));
        int r = MathHelper.ceil(radius);
        Set<BlockPos> out = new LinkedHashSet<>();
        int steps = Math.max(1, MathHelper.ceil(length * 2));
        for (int i = 0; i <= steps; i++) {
            Vec3d c = from.add(d.multiply(length * i / steps));
            BlockPos base = BlockPos.ofFloored(c);
            for (BlockPos p : BlockPos.iterate(base.add(-r, -r, -r), base.add(r, r, r))) {
                if (out.contains(p)) continue;
                Vec3d centre = Vec3d.ofCenter(p);
                double t = MathHelper.clamp(centre.subtract(from).dotProduct(d), 0, length);
                if (from.add(d.multiply(t)).squaredDistanceTo(centre) <= radius * radius && !protectedPos.test(p)) {
                    out.add(p.toImmutable());
                }
            }
        }
        return new ArrayList<>(out);
    }
}
