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

    public static final EntityType<dev.spiritarts.entity.RedShotEntity> RED_SHOT = Registry.register(Registries.ENTITY_TYPE,
            SpiritArts.id("red_shot"),
            EntityType.Builder.<dev.spiritarts.entity.RedShotEntity>create(dev.spiritarts.entity.RedShotEntity::new, SpawnGroup.MISC)
                    .dimensions(0.5f, 0.5f).maxTrackingRange(6).trackingTickInterval(1).disableSaving()
                    .build(SpiritArts.id("red_shot").toString()));
    public static final EntityType<dev.spiritarts.entity.HollowPurpleEntity> HOLLOW_PURPLE = Registry.register(Registries.ENTITY_TYPE,
            SpiritArts.id("hollow_purple"),
            EntityType.Builder.<dev.spiritarts.entity.HollowPurpleEntity>create(dev.spiritarts.entity.HollowPurpleEntity::new, SpawnGroup.MISC)
                    .dimensions(1.5f, 1.5f).maxTrackingRange(8).trackingTickInterval(1).disableSaving()
                    .build(SpiritArts.id("hollow_purple").toString()));
    public static final EntityType<dev.spiritarts.entity.NailEntity> NAIL = Registry.register(Registries.ENTITY_TYPE,
            SpiritArts.id("nail"),
            EntityType.Builder.<dev.spiritarts.entity.NailEntity>create(dev.spiritarts.entity.NailEntity::new, SpawnGroup.MISC)
                    .dimensions(0.25f, 0.25f)
                    .maxTrackingRange(4)
                    .trackingTickInterval(20) // like arrows: nails stuck in blocks are saved
                    .build(SpiritArts.id("nail").toString()));

    public static final EntityType<dev.spiritarts.entity.OrbFxEntity> ORB_FX = Registry.register(Registries.ENTITY_TYPE,
            SpiritArts.id("orb_fx"),
            EntityType.Builder.<dev.spiritarts.entity.OrbFxEntity>create(dev.spiritarts.entity.OrbFxEntity::new, SpawnGroup.MISC)
                    .dimensions(0.5f, 0.5f).maxTrackingRange(6).trackingTickInterval(1).disableSaving()
                    .build(SpiritArts.id("orb_fx").toString()));

    /** A villager Mahito reshaped (Reshape). Never saved: Allies removes any found on load. */
    public static final EntityType<dev.spiritarts.entity.TransfiguredHumanEntity> TRANSFIGURED_HUMAN = Registry.register(Registries.ENTITY_TYPE,
            SpiritArts.id("transfigured_human"),
            EntityType.Builder.<dev.spiritarts.entity.TransfiguredHumanEntity>create(dev.spiritarts.entity.TransfiguredHumanEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.55f, 2.5f).eyeHeight(2.2f).maxTrackingRange(8).disableSaving()
                    .build(SpiritArts.id("transfigured_human").toString()));

    public static final EntityType<dev.spiritarts.entity.FingerBearerEntity> FINGER_BEARER = Registry.register(Registries.ENTITY_TYPE,
            SpiritArts.id("finger_bearer"),
            EntityType.Builder.<dev.spiritarts.entity.FingerBearerEntity>create(dev.spiritarts.entity.FingerBearerEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.96f, 3.1f).eyeHeight(2.7f).maxTrackingRange(10)
                    .build(SpiritArts.id("finger_bearer").toString()));

    public static final EntityType<dev.spiritarts.entity.FlameArrowEntity> FLAME_ARROW = Registry.register(Registries.ENTITY_TYPE,
            SpiritArts.id("flame_arrow"),
            EntityType.Builder.<dev.spiritarts.entity.FlameArrowEntity>create(dev.spiritarts.entity.FlameArrowEntity::new, SpawnGroup.MISC)
                    .dimensions(0.4f, 0.4f).maxTrackingRange(8).trackingTickInterval(1).disableSaving()
                    .build(SpiritArts.id("flame_arrow").toString()));

    public static void init() {
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(FINGER_BEARER,
                net.minecraft.entity.mob.ZombieEntity.createZombieAttributes()
                        .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH, 80)
                        .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE, 8)
                        .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.28)
                        .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FOLLOW_RANGE, 48)
                        .add(net.minecraft.entity.attribute.EntityAttributes.ZOMBIE_SPAWN_REINFORCEMENTS, 0));
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(TRANSFIGURED_HUMAN,
                net.minecraft.entity.mob.ZombieEntity.createZombieAttributes()
                        .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH, 30)
                        .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE, 5));
    }
}
