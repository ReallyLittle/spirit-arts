package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** Pixel-art particle types. Client factories live in dev.spiritarts.client.particle. */
public final class ModParticles {
    private ModParticles() {}

    public static final SimpleParticleType AWAKENING_GLYPH = register("awakening_glyph");
    public static final SimpleParticleType PIXEL_SHARD = register("pixel_shard");
    public static final SimpleParticleType PIXEL_SPARK_BLACK = register("pixel_spark_black");
    public static final SimpleParticleType PIXEL_SPARK_RED = register("pixel_spark_red");
    public static final SimpleParticleType REINFORCE_MOTE = register("reinforce_mote");
    public static final SimpleParticleType BARRIER_LATTICE = register("barrier_lattice");
    public static final SimpleParticleType STALLED = register("stalled");
    public static final SimpleParticleType RIPPLE = register("ripple");
    public static final SimpleParticleType RING_SHARD = register("ring_shard");

    private static SimpleParticleType register(String name) {
        return Registry.register(Registries.PARTICLE_TYPE, SpiritArts.id(name), FabricParticleTypes.simple());
    }

    public static void init() {}
}
