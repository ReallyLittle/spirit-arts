package dev.spiritarts.effect;

import net.minecraft.server.world.ServerWorld;

/** A short-lived, server-side ability effect that ticks in a world (gravity orbs, shockwaves...). */
public interface WorldEffect {
    /** @return false when finished; the effect is then removed. */
    boolean tick(ServerWorld world);

    /** Called if the effect is dropped early (server stopping). */
    default void discard(ServerWorld world) {}
}
