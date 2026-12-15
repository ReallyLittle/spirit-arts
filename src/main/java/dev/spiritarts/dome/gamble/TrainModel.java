package dev.spiritarts.dome.gamble;

import java.util.List;

/**
 * A commuter train car built from blocks, for display entities. Local frame: the nose is at z = 0 and the car runs
 * back to z = -7; x is across (-1.3..1.3), y up from the rails. Hakari's "Private Pure Love Train": white with a pink
 * stripe, steel shutter doors, glowing headlights.
 */
public final class TrainModel {
    /** One block, stretched to size (sx, sy, sz) with its corner at (ox, oy, oz). */
    public record Part(String block, float sx, float sy, float sz, float ox, float oy, float oz, boolean glow) {}

    public static final List<Part> CAR = List.of(
            new Part("minecraft:black_concrete", 2.2f, 0.35f, 6.6f, -1.1f, 0f, -6.8f, false),
            new Part("minecraft:white_concrete", 2.6f, 2.3f, 7.0f, -1.3f, 0.35f, -7.0f, false),
            new Part("minecraft:light_gray_concrete", 2.4f, 0.25f, 6.8f, -1.2f, 2.65f, -6.9f, false),
            new Part("minecraft:pink_concrete", 2.64f, 0.3f, 7.02f, -1.32f, 0.8f, -7.01f, false),
            new Part("minecraft:light_blue_stained_glass", 2.66f, 0.75f, 5.0f, -1.33f, 1.45f, -6.2f, false),
            new Part("minecraft:iron_block", 2.68f, 1.9f, 1.1f, -1.34f, 0.45f, -4.1f, false),
            new Part("minecraft:black_concrete", 2.0f, 0.8f, 0.06f, -1.0f, 1.5f, 0f, false),
            new Part("minecraft:gray_concrete", 2.6f, 0.35f, 0.08f, -1.3f, 0.35f, 0f, false),
            new Part("minecraft:sea_lantern", 0.4f, 0.25f, 0.08f, -1.05f, 0.8f, 0.01f, true),
            new Part("minecraft:sea_lantern", 0.4f, 0.25f, 0.08f, 0.65f, 0.8f, 0.01f, true));

    private TrainModel() {}
}
