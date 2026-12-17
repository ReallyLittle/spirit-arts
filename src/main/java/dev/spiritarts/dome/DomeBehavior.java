package dev.spiritarts.dome;

import net.minecraft.entity.LivingEntity;

/** What a dome type does. The manager handles the barrier, trapping, clashes and Burnout; this adds the sure-hit. */
@FunctionalInterface
public interface DomeBehavior<P> {
    /** Called every tick for each trapped entity the sure-hit reaches. */
    void applySureHit(ActiveDome dome, LivingEntity victim, P params);

    default void onOpen(ActiveDome dome, P params) {}

    default void tick(ActiveDome dome, P params) {}

    /** Called once when the dome ends, while victims can still be looked up. */
    default void onClose(ActiveDome dome, CloseReason reason, P params) {}

    /** Victims this type's sure-hit leaves alone (e.g. anyone touching the caster). */
    default boolean spares(ActiveDome dome, LivingEntity victim, P params) { return false; }

    /** The caster (and their victim) are somewhere else while the dome runs, e.g. a standoff arena. */
    default boolean ownerAway(ActiveDome dome, P params) { return false; }

    default boolean burnoutAfter(CloseReason reason) { return reason.startsBurnout(); }

    /** How long Burnout lasts after this dome closes. */
    default int burnoutTicks(CloseReason reason, int base) { return base; }
}
