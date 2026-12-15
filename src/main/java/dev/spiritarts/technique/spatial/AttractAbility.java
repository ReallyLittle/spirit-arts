package dev.spiritarts.technique.spatial;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.effect.WorldEffectManager;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.technique.Ability;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

/** Ability 2: a gravity orb where you aim that drags entities in and crushes them. */
public class AttractAbility extends Ability {
    public static final double RANGE = 16.0;
    public static final double DEFAULT_DISTANCE = 9.0;

    public AttractAbility() {
        super(SpiritArts.id("spatial/attract"), 180f, 20 * 12);
    }

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data) {
        Vec3d eye = caster.getEyePos();
        Vec3d look = caster.getRotationVec(1f);
        Vec3d point;
        HitResult hit = caster.raycast(RANGE, 0f, false);
        if (hit.getType() == HitResult.Type.BLOCK) {
            // Sit just in front of the surface we hit.
            point = ((BlockHitResult) hit).getPos().subtract(look.multiply(1.2));
        } else {
            point = eye.add(look.multiply(DEFAULT_DISTANCE));
        }
        WorldEffectManager.add(caster.getServerWorld(), new GravityOrbEffect(caster, point));
        caster.getServerWorld().playSound(null, point.x, point.y, point.z, SoundEvents.BLOCK_BEACON_ACTIVATE,
                SoundCategory.PLAYERS, 1.2f, 0.5f);
        return true;
    }
}
