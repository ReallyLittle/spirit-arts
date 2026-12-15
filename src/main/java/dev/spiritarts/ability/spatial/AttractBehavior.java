package dev.spiritarts.ability.spatial;

import dev.spiritarts.effect.WorldEffectManager;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.ability.AbilityBehavior;
import dev.spiritarts.ability.ResolvedAbility;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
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
        if (hit.getType() == HitResult.Type.BLOCK) {
            // Sit just in front of the surface we hit.
            point = ((BlockHitResult) hit).getPos().subtract(look.multiply(1.2));
        } else {
            point = eye.add(look.multiply(cfg.defaultDistance()));
        }
        WorldEffectManager.add(caster.getServerWorld(), new GravityOrbEffect(caster, point, cfg));
        caster.getServerWorld().playSound(null, point.x, point.y, point.z, SoundEvents.BLOCK_BEACON_ACTIVATE,
                SoundCategory.PLAYERS, 1.2f, 0.5f);
        return true;
    }
}
