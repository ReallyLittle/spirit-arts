package dev.spiritarts;

/**
 * Central tuning values. Everything balance-related lives here so techniques and domes
 * added later can read shared numbers instead of hardcoding their own.
 */
public final class SpiritConfig {
    private SpiritConfig() {}

    // --- Spirit Energy pool ---
    public static final float DEFAULT_MAX_SE = 1000f;
    /** SE regenerated per tick while not channeling (10 SE/s at 20 TPS). */
    public static final float BASE_REGEN_PER_TICK = 0.5f;
    /** Regen multiplier while "In the Zone". */
    public static final float ZONE_REGEN_MULTIPLIER = 3.0f;
    /** How often (ticks) the server pushes SE state to the owning client. */
    public static final int SYNC_INTERVAL_TICKS = 4;

    // --- Physical Reinforcement (hold C) ---
    /** SE drained per tick while reinforcing (30 SE/s). */
    public static final float REINFORCE_DRAIN_PER_TICK = 1.5f;
    /** +35% total melee damage. */
    public static final double REINFORCE_ATTACK_BONUS = 0.35;
    /** +50% base jump strength. */
    public static final double REINFORCE_JUMP_BONUS = 0.5;
    /** Extra blocks of safe fall so boosted jumps don't hurt. */
    public static final double REINFORCE_SAFE_FALL_BONUS = 4.0;
    /** Fraction of incoming damage absorbed while reinforced. */
    public static final float REINFORCE_DAMAGE_REDUCTION = 0.30f;

    // --- Critical Soul Strike ---
    /** Timing window after the attack cooldown fully recharges: 3 ticks = 0.15 s. */
    public static final float SOUL_STRIKE_WINDOW_TICKS = 3.0f;
    /** Chance for a Soul Strike on any (near) fully charged hit. */
    public static final float SOUL_STRIKE_RANDOM_CHANCE = 0.01f;
    /** Minimum attack charge required for the random roll. */
    public static final float SOUL_STRIKE_MIN_CHARGE = 0.9f;
    /** Damage becomes max(damage * FLOOR_MULT, damage ^ EXPONENT). */
    public static final float SOUL_STRIKE_EXPONENT = 1.6f;
    public static final float SOUL_STRIKE_FLOOR_MULT = 2.5f;
    /** Fraction of max SE restored on a Soul Strike. */
    public static final float SOUL_STRIKE_SE_RESTORE = 0.20f;
    /** "In the Zone" duration: 60 s. */
    public static final int ZONE_DURATION_TICKS = 20 * 60;

    // --- Innate Techniques ---
    /** Give each player a random registered technique the first time they join. */
    public static final boolean AUTO_ASSIGN_TECHNIQUE = true;
    /** Lets abilities like Repulse break weak blocks (still respects spawn protection / adventure mode). */
    public static final boolean ABILITIES_BREAK_BLOCKS = true;
}
