package dev.spiritarts.dome;

/** Who a dome can trap, and who its sure-hit spares. */
public final class TrapRules {
    private TrapRules() {}

    public static boolean canTrap(boolean isPlayer, boolean creativeOrSpectator, boolean pvpEnabled, boolean isEnderDragon) {
        if (isEnderDragon) return false;
        if (isPlayer) return !creativeOrSpectator && pvpEnabled;
        return true;
    }

    /** Anyone touching the caster is spared the sure-hit, as in the show. */
    public static boolean spared(double distanceToCaster, double spareRadius) {
        return distanceToCaster <= spareRadius;
    }
}
