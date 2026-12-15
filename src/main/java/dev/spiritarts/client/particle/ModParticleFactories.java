package dev.spiritarts.client.particle;

import dev.spiritarts.registry.ModParticles;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.particle.SimpleParticleType;

/** Client particle factories for every ModParticles type. */
public final class ModParticleFactories {
    private ModParticleFactories() {}

    public static void register() {
        //                                                   lifetime gravity scale fade  animate fullBright
        register(ModParticles.AWAKENING_GLYPH, new PixelParticle.Settings(8, 0f, 0.12f, true, true, true));
        register(ModParticles.PIXEL_SHARD, new PixelParticle.Settings(18, 0.04f, 0.1f, true, false, true));
        register(ModParticles.PIXEL_SPARK_BLACK, new PixelParticle.Settings(10, 0f, 0.12f, true, false, false));
        register(ModParticles.PIXEL_SPARK_RED, new PixelParticle.Settings(8, 0f, 0.1f, true, false, true));
        register(ModParticles.REINFORCE_MOTE, new PixelParticle.Settings(16, -0.02f, 0.08f, true, false, true));
        register(ModParticles.BARRIER_LATTICE, new PixelParticle.Settings(12, 0f, 0.12f, true, false, true));
        register(ModParticles.STALLED, new PixelParticle.Settings(6, 0f, 0.1f, true, false, true));
        register(ModParticles.RIPPLE, new PixelParticle.Settings(8, 0f, 0.4f, false, true, true));
        register(ModParticles.RING_SHARD, new PixelParticle.Settings(14, 0f, 0.15f, true, false, true));
    }

    private static void register(SimpleParticleType type, PixelParticle.Settings settings) {
        ParticleFactoryRegistry.getInstance().register(type, sprites ->
                (params, world, x, y, z, vx, vy, vz) -> new PixelParticle(world, x, y, z, vx, vy, vz, sprites, settings));
    }
}
