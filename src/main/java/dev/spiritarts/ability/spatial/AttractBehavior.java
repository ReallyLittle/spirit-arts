package dev.spiritarts.ability.spatial;

import dev.spiritarts.combat.Targeting;
import java.util.List;
import net.minecraft.entity.LivingEntity;

import dev.spiritarts.registry.ModSounds;
import dev.spiritarts.entity.GravityOrbEntity;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.ability.AbilityBehavior;
import dev.spiritarts.ability.ResolvedAbility;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

/** Ability type {@code spiritarts:attract}: a gravity orb where you aim that drags entities in and crushes them. */
public class AttractBehavior implements AbilityBehavior<AttractParams> {
    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<AttractParams> ability) {
        AttractParams cfg = ability.params();
        Vec3d eye = caster.getEyePos();
        Vec3d look = caster.getRotationVec(1f);
        Vec3d point;
        HitResult hit = caster.raycast(cfg.range(), 0f, false);
        // Inside your own dome the orb locks onto a trapped target instead of where you aim.
        List<LivingEntity> sureHit = Targeting.sureHitTargets(caster);
        int lock = Targeting.lockOn(eye, look, sureHit.stream().map(e -> e.getBoundingBox().getCenter()).toList());
        if (lock >= 0) {
            point = sureHit.get(lock).getBoundingBox().getCenter();
        } else if (hit.getType() == HitResult.Type.BLOCK) {
            // Sit just in front of the surface we hit.
            point = ((BlockHitResult) hit).getPos().subtract(look.multiply(1.2));
        } else {
            point = eye.add(look.multiply(cfg.defaultDistance()));
        }
        GravityOrbEntity.spawn(caster, point, cfg);
        caster.getServerWorld().playSound(null, point.x, point.y, point.z, ModSounds.ATTRACT_OPEN,
                SoundCategory.PLAYERS, 1.2f, 1f);
        return true;
    }
}
