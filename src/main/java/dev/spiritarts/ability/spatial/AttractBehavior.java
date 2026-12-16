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
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

/** Ability type {@code spiritarts:attract}: a gravity orb where you aim that drags entities in and crushes them. */
public class AttractBehavior implements AbilityBehavior<AttractParams> {
    /** Players mid-dash: no fall damage until this server tick. */
    private static final java.util.Map<java.util.UUID, Integer> SAFE_LANDING = new java.util.HashMap<>();

    @Override
    public float seCost(ServerPlayerEntity caster, ResolvedAbility<AttractParams> ability) {
        return caster.isSneaking() ? (float) ability.params().dashSeCost() : ability.definition().seCost();
    }

    @Override
    public float strainGain(ServerPlayerEntity caster, ResolvedAbility<AttractParams> ability) {
        return caster.isSneaking() ? (float) ability.params().dashStrain() : ability.definition().strain();
    }

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<AttractParams> ability) {
        AttractParams cfg = ability.params();
        if (caster.isSneaking()) return dash(caster, cfg);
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

    /** Sneak + Blue: pull yourself toward where you aim, up to the range. */
    private static boolean dash(ServerPlayerEntity caster, AttractParams cfg) {
        Vec3d eye = caster.getEyePos();
        Vec3d look = caster.getRotationVec(1f);
        HitResult hit = caster.raycast(cfg.range(), 0f, false);
        Vec3d point = hit.getType() == HitResult.Type.BLOCK ? hit.getPos() : eye.add(look.multiply(cfg.range()));
        Vec3d to = point.subtract(caster.getPos());
        double dist = to.length();
        if (dist < 1.5) return false;
        // Enough speed to cover the distance against drag, capped at dash_speed.
        double speed = Math.min(cfg.dashSpeed(), 0.25 + dist * 0.16);
        caster.setVelocity(to.normalize().multiply(speed).add(0, 0.25, 0));
        caster.velocityModified = true;
        caster.fallDistance = 0;
        SAFE_LANDING.put(caster.getUuid(), caster.getServer().getTicks() + 60);
        ServerWorld world = caster.getServerWorld();
        world.spawnParticles(net.minecraft.particle.ParticleTypes.REVERSE_PORTAL, point.x, point.y, point.z, 40, 0.4, 0.4, 0.4, 0.15);
        world.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.BLUE_DASH, SoundCategory.PLAYERS, 1f, 1f);
        return true;
    }

    /** Fabric ALLOW_DAMAGE: no fall damage right after a Blue dash. */
    public static boolean allowFall(net.minecraft.entity.LivingEntity victim, net.minecraft.entity.damage.DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayerEntity p) || !source.isOf(net.minecraft.entity.damage.DamageTypes.FALL)) return true;
        Integer until = SAFE_LANDING.get(p.getUuid());
        if (until == null) return true;
        if (p.getServer().getTicks() > until) { SAFE_LANDING.remove(p.getUuid()); return true; }
        SAFE_LANDING.remove(p.getUuid());
        return false;
    }
}
