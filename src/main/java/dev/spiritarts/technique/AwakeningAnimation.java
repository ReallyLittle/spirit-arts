package dev.spiritarts.technique;

import net.minecraft.util.math.Vec3d;

/** Path of the awakening glyphs: a spiral that tightens and rises into the player's chest. */
public final class AwakeningAnimation {
    private AwakeningAnimation() {}

    public static final int DURATION_TICKS = 40;
    private static final double START_RADIUS = 2.5;
    private static final double END_RADIUS = 0.2;
    private static final double END_HEIGHT = 1.6;
    private static final double SPIN_PER_TICK = 0.35;

    /** Offset from the player's feet for glyph {@code index} of {@code count} at {@code tick} (0..39). */
    public static Vec3d glyphOffset(int tick, int index, int count) {
        double t = Math.min(1.0, Math.max(0.0, tick / (double) (DURATION_TICKS - 1)));
        double radius = START_RADIUS + (END_RADIUS - START_RADIUS) * t;
        double angle = Math.PI * 2 * index / count + SPIN_PER_TICK * tick;
        return new Vec3d(Math.cos(angle) * radius, END_HEIGHT * t, Math.sin(angle) * radius);
    }
}
