package dev.spiritarts.combat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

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

    public static List<LivingEntity> livingAround(ServerPlayerEntity caster, Vec3d center, double radius) {
        double r2 = radius * radius;
        return caster.getServerWorld().getEntitiesByClass(LivingEntity.class, new Box(center, center).expand(radius),
                e -> isValidTarget(caster, e) && e.getBoundingBox().getCenter().squaredDistanceTo(center) <= r2);
    }
}
