package dev.spiritarts.ability.doll;

import dev.spiritarts.ability.doll.DollRules.BodyPart;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Optional;

/**
 * The 3D Straw Doll's solid parts, in model units (0-16), matching {@code tools/art/doll_model.py}. Used to find
 * where a nail driven along a ray lands, and which body part that is.
 */
public final class DollHitBoxes {
    public record Part(Box box, BodyPart part) {}
    public record Hit(Vec3d point, BodyPart part) {}

    private static Part p(double x0, double y0, double z0, double x1, double y1, double z1, BodyPart part) {
        return new Part(new Box(x0, y0, z0, x1, y1, z1), part);
    }

    public static final List<Part> PARTS = List.of(
            p(6, 11, 6, 10, 15, 10, BodyPart.HEAD),
            p(7.3, 15, 7.3, 8.7, 15.6, 8.7, BodyPart.HEAD),
            p(6, 5.5, 6.5, 10, 11, 9.5, BodyPart.TORSO),
            p(5.8, 10.2, 6.3, 10.2, 11, 9.7, BodyPart.TORSO),
            p(5.8, 6.2, 6.3, 10.2, 7, 9.7, BodyPart.TORSO),
            p(1.5, 8.5, 7, 6, 10, 8.5, BodyPart.ARM),
            p(10, 8.5, 7, 14.5, 10, 8.5, BodyPart.ARM),
            p(2.6, 8.3, 6.8, 3.4, 10.2, 8.7, BodyPart.ARM),
            p(12.6, 8.3, 6.8, 13.4, 10.2, 8.7, BodyPart.ARM),
            p(1, 8.9, 7.5, 1.5, 9.6, 8, BodyPart.ARM),
            p(14.5, 8.9, 7.5, 15, 9.6, 8, BodyPart.ARM),
            p(6.2, 0.5, 7, 7.8, 5.5, 8.5, BodyPart.LEG),
            p(8.2, 0.5, 7, 9.8, 5.5, 8.5, BodyPart.LEG),
            p(6, 1.6, 6.8, 8, 2.4, 8.7, BodyPart.LEG),
            p(8, 1.6, 6.8, 10, 2.4, 8.7, BodyPart.LEG));

    private DollHitBoxes() {}

    /** The first part a ray from {@code origin} along {@code dir} touches, or empty if it misses the doll. */
    public static Optional<Hit> raycast(Vec3d origin, Vec3d dir) {
        Vec3d end = origin.add(dir.normalize().multiply(200));
        Hit best = null;
        double bestD = Double.MAX_VALUE;
        for (Part part : PARTS) {
            Optional<Vec3d> at = part.box().raycast(origin, end);
            if (at.isPresent() && at.get().squaredDistanceTo(origin) < bestD) {
                bestD = at.get().squaredDistanceTo(origin);
                best = new Hit(at.get(), part.part());
            }
        }
        return Optional.ofNullable(best);
    }
}
