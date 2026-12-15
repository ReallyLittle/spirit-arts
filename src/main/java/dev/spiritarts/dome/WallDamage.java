package dev.spiritarts.dome;

/** How much a hit from outside takes off a dome's wall. */
public final class WallDamage {
    public static final float PROJECTILE = 4f;

    private WallDamage() {}

    public static float amount(boolean projectile, float attackDamage) {
        return projectile ? PROJECTILE : Math.max(1f, attackDamage);
    }
}
