package dev.spiritarts;

/**
 * Compile-time constants. Balance numbers live in datapacks ({@code data/<ns>/spiritarts/basics.json} and ability
 * files); server-owner settings live in {@code config/spiritarts.json}.
 */
public final class SpiritConfig {
    private SpiritConfig() {}

    /** How often (ticks) the server pushes SE state to the owning client. */
    public static final int SYNC_INTERVAL_TICKS = 4;
    /** Random starting technique on first join. Removed with the technique picker. */
    public static final boolean AUTO_ASSIGN_TECHNIQUE = true;
}
