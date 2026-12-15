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

/** Hakari's shutter doors (two trains, see {@link TrainStrikes}) and the steel ball's trail. */
public final class Shutters {
    private Shutters() {}

    public static void slam(ServerPlayerEntity caster, LivingEntity target, float damage, int rootTicks) {
        TrainStrikes.start(caster, target, damage, rootTicks);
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
