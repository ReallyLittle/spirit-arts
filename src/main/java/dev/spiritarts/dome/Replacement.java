package dev.spiritarts.dome;

/** What a dome does with the block already on a barrier position. */
public final class Replacement {
    /** PLACE: swap in a barrier block (and restore later). PROTECT: leave the block, but make it unbreakable. */
    public enum Action { PLACE, PROTECT }

    private Replacement() {}

    /**
     * Air, water, lava, plants, torches and anything else with nothing solid to stop an arrow are swapped for
     * barrier (and put back afterwards). Solid blocks, waterlogged or not, and anything holding items stay put.
     */
    public static Action decide(boolean isAir, boolean replaceable, boolean hasCollision, boolean hasBlockEntity) {
        if (hasBlockEntity) return Action.PROTECT;
        return isAir || replaceable || !hasCollision ? Action.PLACE : Action.PROTECT;
    }
}
