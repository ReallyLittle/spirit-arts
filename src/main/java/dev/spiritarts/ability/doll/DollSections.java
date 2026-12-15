package dev.spiritarts.ability.doll;

import dev.spiritarts.ability.doll.DollRules.BodyPart;

import java.util.Optional;

/** Which part of the 64×96 doll sprite a point is on. */
public final class DollSections {
    public static final int WIDTH = 64, HEIGHT = 96;

    private DollSections() {}

    public static Optional<BodyPart> at(int x, int y) {
        if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT) return Optional.empty();
        int dx = Math.abs(x - WIDTH / 2);
        if (y < 22) return dx <= 10 ? Optional.of(BodyPart.HEAD) : Optional.empty();
        if (y <= 40 && dx > 10) return Optional.of(BodyPart.ARM);
        if (y <= 58) return dx <= 10 ? Optional.of(BodyPart.TORSO) : Optional.empty();
        return dx <= 14 ? Optional.of(BodyPart.LEG) : Optional.empty();
    }

    /** Sprite-space rectangles {x0, y0, x1, y1} (end exclusive) covering a part, for highlighting it. */
    public static int[][] rects(BodyPart part) {
        return switch (part) {
            case HEAD -> new int[][]{{22, 0, 43, 22}};
            case ARM -> new int[][]{{0, 22, 22, 41}, {43, 22, 64, 41}};
            case TORSO -> new int[][]{{22, 22, 43, 59}};
            case LEG -> new int[][]{{18, 59, 47, 96}};
        };
    }

    /** How far off the doll (sprite pixels) a click still counts. */
    public static final int REACH = 6;

    /** The part closest to a point: anywhere on (or right beside) the doll counts. */
    public static Optional<BodyPart> nearest(double x, double y) {
        BodyPart best = null;
        double bestD = REACH;
        for (BodyPart part : BodyPart.values()) {
            for (int[] r : rects(part)) {
                double dx = Math.max(Math.max(r[0] - x, 0), x - r[2]);
                double dy = Math.max(Math.max(r[1] - y, 0), y - r[3]);
                double d = Math.hypot(dx, dy);
                if (d < bestD) { bestD = d; best = part; }
            }
        }
        return Optional.ofNullable(best);
    }
}
