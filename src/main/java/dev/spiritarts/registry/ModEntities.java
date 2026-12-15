package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.entity.GravityOrbEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
    private ModEntities() {}

    public static final EntityType<GravityOrbEntity> GRAVITY_ORB = Registry.register(Registries.ENTITY_TYPE,
            SpiritArts.id("gravity_orb"),
            EntityType.Builder.<GravityOrbEntity>create(GravityOrbEntity::new, SpawnGroup.MISC)
                    .dimensions(0.5f, 0.5f)
                    .maxTrackingRange(4) // chunks: 64 blocks
                    .trackingTickInterval(1)
                    .disableSaving()
                    .build(SpiritArts.id("gravity_orb").toString()));

    public static void init() {}
}
