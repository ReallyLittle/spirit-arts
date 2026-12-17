package dev.spiritarts.dome;

import dev.spiritarts.data.DomeDefinition;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

/** A dome definition paired with its Java type and decoded params. A live dome keeps the one it was cast with. */
public record ResolvedDome<P>(Identifier id, DomeDefinition definition, DomeType<P> type, P params) {
    void applySureHit(ActiveDome d, LivingEntity v) { type.behavior().applySureHit(d, v, params); }
    void onOpen(ActiveDome d) { type.behavior().onOpen(d, params); }
    void tick(ActiveDome d) { type.behavior().tick(d, params); }
    void onClose(ActiveDome d, CloseReason r) { type.behavior().onClose(d, r, params); }
    boolean spares(ActiveDome d, LivingEntity v) { return type.behavior().spares(d, v, params); }
    boolean ownerAway(ActiveDome d) { return type.behavior().ownerAway(d, params); }
    boolean burnoutAfter(CloseReason r) { return type.behavior().burnoutAfter(r); }
    int burnoutTicks(CloseReason r, int base) { return type.behavior().burnoutTicks(r, base); }
}
