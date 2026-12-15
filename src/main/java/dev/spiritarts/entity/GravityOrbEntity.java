package dev.spiritarts.entity;

import dev.spiritarts.registry.ModSounds;
import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.ability.spatial.AttractParams;
import dev.spiritarts.ability.spatial.GravityMath;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * The orb spawned by Attract: pulls for a few seconds, crushes anything at its core, then implodes. Never saved;
 * it vanishes with its owner.
 */
public class GravityOrbEntity extends Entity {
    @Nullable private ServerPlayerEntity owner;
    @Nullable private AttractParams params;
    private int life;

    public GravityOrbEntity(EntityType<? extends GravityOrbEntity> type, World world) {
        super(type, world);
        this.noClip = true;
        setNoGravity(true);
    }

    public static GravityOrbEntity spawn(ServerPlayerEntity owner, Vec3d center, AttractParams params) {
        ServerWorld world = owner.getServerWorld();
        GravityOrbEntity orb = new GravityOrbEntity(ModEntities.GRAVITY_ORB, world);
        orb.owner = owner;
        orb.params = params;
        orb.setPosition(center.x, center.y - 0.25, center.z);
        world.spawnEntity(orb);
        return orb;
    }

    private Vec3d center() {
        return getBoundingBox().getCenter();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (owner == null || params == null || owner.isRemoved() || owner.getServerWorld() != world) {
            discard();
            return;
        }
        life++;
        AttractParams p = params;
        Vec3d center = center();

        Box area = new Box(center, center).expand(p.pullRadius());
        for (Entity e : world.getOtherEntities(this, area, this::pullable)) {
            Vec3d entityCenter = e.getBoundingBox().getCenter();
            Vec3d pulled = GravityMath.pull(entityCenter, e.getVelocity(), center, p.pullRadius());
            if (pulled == e.getVelocity()) continue;
            e.setVelocity(pulled);
            e.velocityModified = true;
            e.fallDistance = 0f;
            if (e instanceof LivingEntity living && entityCenter.distanceTo(center) <= p.crushRadius() && life % 10 == 0) {
                living.damage(owner.getDamageSources().indirectMagic(this, owner), (float) p.crushDamage());
            }
        }

        spawnParticles(world, center, p);
        if (life % 20 == 0) {
            world.playSound(null, center.x, center.y, center.z, SoundEvents.BLOCK_PORTAL_AMBIENT,
                    SoundCategory.PLAYERS, 0.6f, 0.5f);
        }
        if (life >= p.lifetimeTicks()) {
            implode(world, center, p);
            discard();
        }
    }

    private boolean pullable(Entity e) {
        return e != owner && !(e instanceof GravityOrbEntity)
                && (e instanceof ItemEntity || Targeting.isValidTarget(owner, e));
    }

    private void spawnParticles(ServerWorld world, Vec3d center, AttractParams p) {
        double phase = life * 0.35;
        for (int arm = 0; arm < 2; arm++) {
            for (int i = 0; i < 6; i++) {
                double r = p.pullRadius() * (1.0 - ((life * 0.08 + i / 6.0) % 1.0));
                double a = phase + arm * Math.PI + i * 0.5;
                double x = center.x + Math.cos(a) * r, y = center.y + MathHelper.sin((float) a) * 0.4;
                double z = center.z + Math.sin(a) * r;
                // count 0: the offsets become this shard's velocity, streaming it into the core
                Vec3d in = center.subtract(x, y, z).normalize();
                world.spawnParticles(ModParticles.PIXEL_SHARD, x, y, z, 0, in.x, in.y, in.z, 0.25);
            }
        }
        world.spawnParticles(ModParticles.PIXEL_SPARK_BLACK, center.x, center.y, center.z, 3, 0.25, 0.25, 0.25, 0);
    }

    private void implode(ServerWorld world, Vec3d center, AttractParams p) {
        for (LivingEntity e : Targeting.livingAround(owner, center, p.crushRadius() + 1.5)) {
            e.damage(owner.getDamageSources().indirectMagic(this, owner), (float) p.implodeDamage());
        }
        world.spawnParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        world.spawnParticles(ModParticles.PIXEL_SHARD, center.x, center.y, center.z, 80, 0.2, 0.2, 0.2, 0.6);
        world.playSound(null, center.x, center.y, center.z, ModSounds.ATTRACT_COLLAPSE,
                SoundCategory.PLAYERS, 1.4f, 1f);
    }

    @Override public boolean shouldSave() { return false; }
    @Override public boolean canHit() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override protected void initDataTracker(DataTracker.Builder builder) {}
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
