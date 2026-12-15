package dev.spiritarts.client.particle;

import dev.spiritarts.registry.ModParticles;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.particle.SimpleParticleType;

/** Client particle factories for every ModParticles type. */
public final class ModParticleFactories {
    private ModParticleFactories() {}

    public static void register() {
        PixelParticle.Settings d = PixelParticle.Settings.DEFAULT;
        register(ModParticles.AWAKENING_GLYPH, d);
        register(ModParticles.PIXEL_SHARD, d);
        register(ModParticles.PIXEL_SPARK_BLACK, d);
        register(ModParticles.PIXEL_SPARK_RED, d);
        register(ModParticles.REINFORCE_MOTE, d);
        register(ModParticles.BARRIER_LATTICE, d);
        register(ModParticles.STALLED, d);
        register(ModParticles.RIPPLE, d);
        register(ModParticles.RING_SHARD, d);
    }

    private static void register(SimpleParticleType type, PixelParticle.Settings settings) {
        ParticleFactoryRegistry.getInstance().register(type, sprites ->
                (params, world, x, y, z, vx, vy, vz) -> new PixelParticle(world, x, y, z, vx, vy, vz, sprites, settings));
    }
}
