package dev.spiritarts.entity;

import dev.spiritarts.registry.ModComponents;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.registry.ModEntities;
import dev.spiritarts.registry.ModItems;
import dev.spiritarts.ability.doll.DollRules;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

/** Hammer Flick's nail. A hit draws blood: the enemy's Blood-Stained Nail drops at the thrower's feet. */
public class NailEntity extends ThrownItemEntity {
    private float damage = 4f;

    public NailEntity(EntityType<? extends NailEntity> type, World world) { super(type, world); }

    public NailEntity(World world, LivingEntity owner, float damage) {
        super(ModEntities.NAIL, owner, world);
        this.damage = damage;
    }

    @Override
    protected Item getDefaultItem() { return ModItems.NAIL; }

    @Override
    protected void onEntityHit(EntityHitResult hit) {
        super.onEntityHit(hit);
        if (!(getWorld() instanceof ServerWorld world) || !(hit.getEntity() instanceof LivingEntity target)
                || target == getOwner()) return;
        target.damage(world.getDamageSources().thrown(this, getOwner()), damage);
        world.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getBodyY(0.6), target.getZ(), 4, 0.2, 0.2, 0.2, 0.1);
        if (getOwner() instanceof LivingEntity owner) {
            ItemStack blood = new ItemStack(ModItems.BLOOD_NAIL);
            blood.set(ModComponents.BLOOD, new ModComponents.Blood(target.getUuid(), target.getName().getString(), world.getTime()));
            ItemEntity drop = new ItemEntity(world, owner.getX(), owner.getY(), owner.getZ(), blood);
            drop.setPickupDelay(0);
            world.spawnEntity(drop);
            target.addStatusEffect(new StatusEffectInstance(ModEffects.CURSED, DollRules.FRESH_TICKS, 0, false, false, true));
            if (owner instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                dev.spiritarts.progression.Guide.hint(sp, "blood");
                dev.spiritarts.progression.Guide.goal(sp, "first_blood");
            }
        }
    }

    @Override
    protected void onCollision(HitResult hit) {
        super.onCollision(hit);
        if (!getWorld().isClient) {
            getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_CHAIN_HIT, SoundCategory.PLAYERS, 0.8f, 1.4f);
            discard();
        }
    }
}
