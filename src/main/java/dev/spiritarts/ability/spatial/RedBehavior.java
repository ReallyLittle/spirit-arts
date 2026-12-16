package dev.spiritarts.ability.spatial;

import dev.spiritarts.ability.AbilityBehavior;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.entity.RedShotEntity;
import dev.spiritarts.registry.ModSounds;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

/** Ability type {@code spiritarts:red}: an aimed repulsion shot; also flings everything Infinity froze back at its shooter. */
public class RedBehavior implements AbilityBehavior<RedParams> {
    private static final double FLING_MIN_SPEED = 1.5;

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<RedParams> ability) {
        RedParams cfg = ability.params();
        Vec3d eye = caster.getEyePos();
        Vec3d look = caster.getRotationVec(1f);
        // Inside your own dome it can't miss: aim at the locked-on target.
        List<LivingEntity> sureHit = Targeting.sureHitTargets(caster);
        int lock = Targeting.lockOn(eye, look, sureHit.stream().map(e -> e.getBoundingBox().getCenter()).toList());
        Vec3d dir = lock >= 0 ? sureHit.get(lock).getBoundingBox().getCenter().subtract(eye) : look;
        RedShotEntity.spawn(caster, eye.add(look.multiply(0.8)), dir, cfg);

        for (Map.Entry<ProjectileEntity, Vec3d> e : InfinityField.frozen(caster).entrySet()) {
            ProjectileEntity p = e.getKey();
            InfinityField.forget(caster, p);
            p.setOwner(caster);
            p.setVelocity(RedRules.flingBack(e.getValue(), FLING_MIN_SPEED));
            p.velocityModified = true;
            dev.spiritarts.progression.Guide.goal(caster, "return_to_sender");
        }
        caster.getServerWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.RED_FIRE,
                SoundCategory.PLAYERS, 1.2f, 1f);
        return true;
    }
}
