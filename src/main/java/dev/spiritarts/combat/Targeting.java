package dev.spiritarts.combat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import dev.spiritarts.dome.DomeManager;

/**
 * Shared target selection for every technique, so friendly-fire rules live in one place.
 * The Reality Dome's guaranteed-hit rule (Step 3) hooks in here.
 */
public final class Targeting {
    private Targeting() {}

    public static boolean isValidTarget(ServerPlayerEntity caster, Entity entity) {
        if (!(entity instanceof LivingEntity living) || entity == caster || !living.isAlive()) return false;
        if (entity instanceof ArmorStandEntity) return false;
        if (entity instanceof PlayerEntity p && (p.isSpectator() || p.isCreative())) return false;
        if (caster.isTeammate(entity)) return false;
        return !(entity instanceof Tameable t && t.getOwner() == caster);
    }

    /** Everyone the caster's own dome has trapped and its sure-hit reaches; empty if no dome or it is clashing. */
    public static List<LivingEntity> sureHitTargets(ServerPlayerEntity caster) {
        var dome = DomeManager.activeOf(caster);
        if (dome.isEmpty()) return List.of();
        List<LivingEntity> out = new ArrayList<>();
        for (UUID id : dome.get().trapped()) {
            if (caster.getServerWorld().getEntity(id) instanceof LivingEntity e && isValidTarget(caster, e)
                    && DomeManager.sureHitReaches(dome.get(), e)) out.add(e);
        }
        return out;
    }

    /**
     * Picks the lock-on target: the closest candidate within 45° of where the caster looks, else the closest of all,
     * else -1.
     */
    public static int lockOn(Vec3d eye, Vec3d look, List<Vec3d> candidates) {
        Vec3d dir = look.normalize();
        double cos = Math.cos(Math.toRadians(45));
        int bestCone = -1, bestAny = -1;
        double coneDist = Double.MAX_VALUE, anyDist = Double.MAX_VALUE;
        for (int i = 0; i < candidates.size(); i++) {
            Vec3d to = candidates.get(i).subtract(eye);
            double d = to.length();
            if (d < anyDist) { anyDist = d; bestAny = i; }
            if (d > 1e-6 && to.multiply(1 / d).dotProduct(dir) >= cos && d < coneDist) { coneDist = d; bestCone = i; }
        }
        return bestCone >= 0 ? bestCone : bestAny;
    }

    public static List<LivingEntity> livingAround(ServerPlayerEntity caster, Vec3d center, double radius) {
        double r2 = radius * radius;
        return caster.getServerWorld().getEntitiesByClass(LivingEntity.class, new Box(center, center).expand(radius),
                e -> isValidTarget(caster, e) && e.getBoundingBox().getCenter().squaredDistanceTo(center) <= r2);
    }
}
