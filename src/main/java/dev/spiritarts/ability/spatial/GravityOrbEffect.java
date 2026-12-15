package dev.spiritarts.ability.spatial;

import dev.spiritarts.combat.Targeting;
import dev.spiritarts.effect.WorldEffect;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** The orb spawned by Attract: pulls for a few seconds, crushes anything at its core, then implodes. */
public class GravityOrbEffect implements WorldEffect {

    private static final DustParticleEffect VOID = new DustParticleEffect(new Vector3f(0.12f, 0.0f, 0.22f), 1.4f);

    private final ServerPlayerEntity caster;
    private final Vec3d center;
    private final AttractParams p;
    private int age;

    public GravityOrbEffect(ServerPlayerEntity caster, Vec3d center, AttractParams params) {
        this.caster = caster;
        this.center = center;
        this.p = params;
    }

    @Override
    public boolean tick(ServerWorld world) {
        if (caster.isRemoved() || caster.getServerWorld() != world) return false;
        age++;

        Box area = new Box(center, center).expand(p.pullRadius());
        for (Entity e : world.getOtherEntities(caster, area, this::pullable)) {
            Vec3d toCenter = center.subtract(e.getBoundingBox().getCenter());
            double d = toCenter.length();
            if (d > p.pullRadius() || d < 1e-3) continue;
            double strength = 0.08 + 0.22 * (1.0 - d / p.pullRadius());
            Vec3d v = e.getVelocity().multiply(0.7).add(toCenter.normalize().multiply(strength));
            double max = Math.min(1.2, d * 0.5); // don't overshoot the core
            if (v.length() > max) v = v.normalize().multiply(max);
            e.setVelocity(v);
            e.velocityModified = true;
            e.fallDistance = 0f;

            if (e instanceof LivingEntity living && d <= p.crushRadius() && age % 10 == 0) {
                living.damage(caster.getDamageSources().indirectMagic(caster, caster), (float) p.crushDamage());
            }
        }

        spawnParticles(world);
        if (age % 20 == 0) {
            world.playSound(null, center.x, center.y, center.z, SoundEvents.BLOCK_PORTAL_AMBIENT,
                    SoundCategory.PLAYERS, 0.6f, 0.5f);
        }

        if (age >= p.lifetimeTicks()) {
            implode(world);
            return false;
        }
        return true;
    }

    private boolean pullable(Entity e) {
        return e instanceof ItemEntity || Targeting.isValidTarget(caster, e);
    }

    private void spawnParticles(ServerWorld world) {
        // Two spiral arms collapsing inward.
        double phase = age * 0.35;
        for (int arm = 0; arm < 2; arm++) {
            for (int i = 0; i < 6; i++) {
                double r = p.pullRadius() * (1.0 - ((age * 0.08 + i / 6.0) % 1.0));
                double a = phase + arm * Math.PI + i * 0.5;
                world.spawnParticles(ParticleTypes.REVERSE_PORTAL, center.x + Math.cos(a) * r,
                        center.y + MathHelper.sin((float) a) * 0.4, center.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }
        world.spawnParticles(VOID, center.x, center.y, center.z, 6, 0.25, 0.25, 0.25, 0);
        world.spawnParticles(ParticleTypes.SQUID_INK, center.x, center.y, center.z, 2, 0.1, 0.1, 0.1, 0.01);
    }

    private void implode(ServerWorld world) {
        for (LivingEntity e : Targeting.livingAround(caster, center, p.crushRadius() + 1.5)) {
            e.damage(caster.getDamageSources().indirectMagic(caster, caster), (float) p.implodeDamage());
        }
        world.spawnParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        world.spawnParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 80, 0.2, 0.2, 0.2, 1.2);
        world.playSound(null, center.x, center.y, center.z, SoundEvents.BLOCK_BEACON_DEACTIVATE,
                SoundCategory.PLAYERS, 1.4f, 0.6f);
        world.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                SoundCategory.PLAYERS, 1.0f, 0.4f);
    }
}
