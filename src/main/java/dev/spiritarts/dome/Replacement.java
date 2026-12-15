package dev.spiritarts.dome;

/** What a dome does with the block already on a barrier position. */
public final class Replacement {
    /** PLACE: swap in a barrier block (and restore later). PROTECT: leave the block, but make it unbreakable. */
    public enum Action { PLACE, PROTECT }

    private Replacement() {}

    public static Action decide(boolean isAir, boolean replaceable, boolean isFluidSource, boolean hasBlockEntity) {
        if (hasBlockEntity) return Action.PROTECT;
        return isAir || replaceable || isFluidSource ? Action.PLACE : Action.PROTECT;
    }
}
