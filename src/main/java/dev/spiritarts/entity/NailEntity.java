package dev.spiritarts.entity;

import dev.spiritarts.ability.doll.DollRules;
import dev.spiritarts.network.NailStuckPayload;
import dev.spiritarts.registry.ModComponents;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.registry.ModEntities;
import dev.spiritarts.registry.ModItems;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3f;

/**
 * A hammered nail. Flies like an arrow, points where it flies, sticks in blocks (pick it back up) and lodges in whoever
 * it hits for a few seconds (drawn by the client from {@link NailStuckPayload}). Hammer Flick's nail draws blood: the
 * enemy's Blood-Stained Nail drops at the thrower's feet. Nail Burst's nails only hurt.
 */
public class NailEntity extends PersistentProjectileEntity {
    private static final DustParticleEffect TRAIL_BLACK = new DustParticleEffect(new Vector3f(0.08f, 0.02f, 0.03f), 0.6f);
    private static final DustParticleEffect TRAIL_RED = new DustParticleEffect(new Vector3f(0.75f, 0.06f, 0.1f), 0.5f);
    private float damage = 4f;
    private boolean drawsBlood = true;

    public NailEntity(EntityType<? extends NailEntity> type, World world) { super(type, world); }

    public NailEntity(World world, LivingEntity owner, float damage, boolean drawsBlood) {
        super(ModEntities.NAIL, owner, world, new ItemStack(ModItems.NAIL), null);
        this.damage = damage;
        this.drawsBlood = drawsBlood;
        if (owner instanceof PlayerEntity p && p.isCreative()) pickupType = PickupPermission.CREATIVE_ONLY;
    }

    @Override protected ItemStack getDefaultItemStack() { return new ItemStack(ModItems.NAIL); }
    @Override protected SoundEvent getHitSound() { return SoundEvents.BLOCK_CHAIN_HIT; }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient && !inGround && age > 1) { // a faint black-red streak
            Vec3d v = getVelocity();
            getWorld().addParticle(age % 2 == 0 ? TRAIL_BLACK : TRAIL_RED, getX() - v.x * 0.5, getY() - v.y * 0.5, getZ() - v.z * 0.5, 0, 0, 0);
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult hit) {
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (!(hit.getEntity() instanceof LivingEntity target) || target == getOwner()) return;
        if (!target.damage(world.getDamageSources().thrown(this, getOwner()), damage)) {
            setVelocity(getVelocity().multiply(-0.1)); // blocked: it bounces off
            return;
        }
        world.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getBodyY(0.6), target.getZ(), 4, 0.2, 0.2, 0.2, 0.1);
        world.playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_CHAIN_HIT, SoundCategory.PLAYERS, 0.8f, 1.4f);
        lodge(target);
        if (drawsBlood && getOwner() instanceof LivingEntity owner) {
            ItemStack blood = new ItemStack(ModItems.BLOOD_NAIL);
            blood.set(ModComponents.BLOOD, new ModComponents.Blood(target.getUuid(), target.getName().getString(), world.getTime()));
            ItemEntity drop = new ItemEntity(world, owner.getX(), owner.getY(), owner.getZ(), blood);
            drop.setPickupDelay(0);
            world.spawnEntity(drop);
            target.addStatusEffect(new StatusEffectInstance(ModEffects.CURSED, DollRules.FRESH_TICKS, 0, false, false, true));
            if (owner instanceof ServerPlayerEntity sp) {
                dev.spiritarts.progression.Guide.hint(sp, "blood");
                dev.spiritarts.progression.Guide.goal(sp, "first_blood");
            }
        }
        discard();
    }

    /** Tell nearby clients to draw this nail sticking out of the target, in the target's body frame. */
    private void lodge(LivingEntity target) {
        double yaw = Math.toRadians(target.getBodyYaw());
        Vec3d rel = getPos().subtract(target.getPos());
        Vec3d dir = getVelocity().normalize();
        float cos = (float) Math.cos(yaw), sin = (float) Math.sin(yaw);
        // Rotate into the body frame (undo the body yaw), keeping the point inside the hit box.
        double half = target.getWidth() * 0.45;
        double lx = Math.max(-half, Math.min(half, rel.x * cos + rel.z * sin));
        double lz = Math.max(-half, Math.min(half, -rel.x * sin + rel.z * cos));
        double ly = Math.max(0.1, Math.min(target.getHeight() - 0.1, rel.y));
        NailStuckPayload p = new NailStuckPayload(target.getId(), (float) lx, (float) ly, (float) lz,
                (float) (dir.x * cos + dir.z * sin), (float) dir.y, (float) (-dir.x * sin + dir.z * cos), drawsBlood);
        for (ServerPlayerEntity sp : PlayerLookup.tracking(target)) if (ServerPlayNetworking.canSend(sp, NailStuckPayload.ID)) ServerPlayNetworking.send(sp, p);
        if (target instanceof ServerPlayerEntity self && ServerPlayNetworking.canSend(self, NailStuckPayload.ID)) ServerPlayNetworking.send(self, p);
    }

    public boolean drawsBlood() { return drawsBlood; }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putFloat("NailDamage", damage);
        nbt.putBoolean("DrawsBlood", drawsBlood);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("NailDamage")) damage = nbt.getFloat("NailDamage");
        drawsBlood = !nbt.contains("DrawsBlood") || nbt.getBoolean("DrawsBlood");
    }
}
