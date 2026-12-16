package dev.spiritarts.dome.sensory;

import dev.spiritarts.dome.ActiveDome;
import dev.spiritarts.dome.CloseReason;
import dev.spiritarts.dome.DomeBehavior;
import dev.spiritarts.dome.Linger;
import dev.spiritarts.dome.TrapRules;
import dev.spiritarts.registry.ModEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.world.ServerWorld;

import java.util.Map;
import java.util.UUID;

/**
 * Sensory Void: an endless flood of sensation. Everyone the sure-hit reaches is Overloaded — they can't move, act or
 * fight — and it lingers after the dome ends, one second for every three spent inside.
 */
public class SensoryVoidBehavior implements DomeBehavior<SensoryVoidParams> {
    /** The technique repairs itself (canon: reverse cursed technique on the burnt-out brain): half the usual burnout. */
    @Override
    public int burnoutTicks(dev.spiritarts.dome.CloseReason reason, int base) { return base / 2; }

    @Override
    public void applySureHit(ActiveDome dome, LivingEntity victim, SensoryVoidParams p) {
        // Refreshed every tick; 3 ticks so it never flickers off between refreshes.
        victim.addStatusEffect(new StatusEffectInstance(ModEffects.OVERLOADED, 3, 0, false, false, true));
    }

    @Override
    public boolean spares(ActiveDome dome, LivingEntity victim, SensoryVoidParams p) {
        Entity owner = ((ServerWorld) victim.getWorld()).getEntity(dome.owner());
        return owner != null && TrapRules.spared(victim.distanceTo(owner), p.spareRadius());
    }

    @Override
    public void onClose(ActiveDome dome, CloseReason reason, SensoryVoidParams p) {
        ServerWorld world = dome.serverWorld();
        if (world == null) return;
        for (Map.Entry<UUID, Integer> e : dome.exposures().entrySet()) {
            int linger = Linger.ticks(e.getValue(), p.lingerMaxTicks(), p.lingerDivisor());
            if (linger <= 0) continue;
            if (world.getEntity(e.getKey()) instanceof LivingEntity v && v.isAlive()) {
                v.addStatusEffect(new StatusEffectInstance(ModEffects.OVERLOADED, linger, 0, false, false, true));
            }
        }
    }
}
