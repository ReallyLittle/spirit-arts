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
}
