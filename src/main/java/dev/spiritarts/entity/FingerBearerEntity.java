package dev.spiritarts.entity;

import dev.spiritarts.registry.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.World;

/** A curse that swallowed one of Sukuna's fingers and grew huge on it. Very rare; drops its finger when it dies. */
public class FingerBearerEntity extends ZombieEntity {
    public FingerBearerEntity(EntityType<? extends ZombieEntity> type, World world) {
        super(type, world);
        setPersistent(); // it carries a finger: never despawns
        experiencePoints = 40;
    }

    @Override protected boolean burnsInDaylight() { return false; }
    @Override protected boolean canConvertInWater() { return false; }
    @Override protected boolean shouldBreakDoors() { return true; }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient && random.nextInt(2) == 0) {
            getWorld().addParticle(random.nextBoolean() ? ParticleTypes.SOUL : ParticleTypes.SQUID_INK,
                    getParticleX(0.6), getRandomBodyY(), getParticleZ(0.6), 0, 0.02, 0);
        }
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!getWorld().isClient) dropStack(new ItemStack(ModItems.CURSED_FINGER));
    }
}
