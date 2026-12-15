package dev.spiritarts.dome.gamble;

import dev.spiritarts.registry.ModSounds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

/** Two spectral train doors slam shut on a target: blunt damage and a brief root. */
public final class Shutters {
    private Shutters() {}

    public static void slam(ServerPlayerEntity caster, LivingEntity target, float damage, int rootTicks) {
        ServerWorld world = caster.getServerWorld();
        Vec3d c = target.getPos();
        Vec3d side = target.getPos().subtract(caster.getPos()).crossProduct(new Vec3d(0, 1, 0));
        side = side.lengthSquared() < 1e-4 ? new Vec3d(1, 0, 0) : side.normalize();
        // Two door panels, one each side, meeting on the target.
        for (int s = -1; s <= 1; s += 2) {
            for (double w = 0.1; w <= 0.9; w += 0.2) {
                for (double h = 0; h <= 2.2; h += 0.25) {
                    Vec3d p = c.add(side.multiply(s * w)).add(0, h, 0);
                    world.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
            }
        }
        world.spawnParticles(ParticleTypes.CLOUD, c.x, c.y + 1, c.z, 12, 0.3, 0.6, 0.3, 0.02);
        world.playSound(null, c.x, c.y, c.z, ModSounds.SHUTTER_SLAM, SoundCategory.PLAYERS, 1.2f, 0.9f);
        target.damage(world.getDamageSources().playerAttack(caster), damage);
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, rootTicks, 255, false, false, true));
    }

    /** A glowing steel ball's path between two points. */
    public static void ballTrail(ServerWorld world, Vec3d from, Vec3d to) {
        Vec3d d = to.subtract(from);
        int n = Math.max(2, (int) (d.length() * 3));
        for (int i = 0; i <= n; i++) {
            Vec3d p = from.add(d.multiply(i / (double) n));
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }
}
