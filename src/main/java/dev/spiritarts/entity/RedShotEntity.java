package dev.spiritarts.entity;

import dev.spiritarts.ability.spatial.RedParams;
import dev.spiritarts.ability.spatial.RedRules;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.registry.ModEntities;
import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.registry.ModSounds;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Red: a fast repulsion shot that bursts on the first thing it meets, blasting everything nearby away. */
public class RedShotEntity extends Entity {
    private static final DustParticleEffect TRAIL = new DustParticleEffect(new Vector3f(1f, 0.12f, 0.1f), 1.6f);
    @Nullable private ServerPlayerEntity owner;
    @Nullable private RedParams params;
    private double traveled;

    public RedShotEntity(EntityType<? extends RedShotEntity> type, World world) {
        super(type, world);
        this.noClip = true;
        setNoGravity(true);
    }

    public static void spawn(ServerPlayerEntity owner, Vec3d from, Vec3d dir, RedParams params) {
        RedShotEntity shot = new RedShotEntity(ModEntities.RED_SHOT, owner.getServerWorld());
        shot.owner = owner;
        shot.params = params;
        shot.setPosition(from.x, from.y - 0.25, from.z);
        shot.setVelocity(dir.normalize().multiply(params.speed()));
        owner.getServerWorld().spawnEntity(shot);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3d from = getPos(), v = getVelocity(), to = from.add(v);
        if (!(getWorld() instanceof ServerWorld world)) {
            setPosition(to);
            return;
        }
        if (owner == null || params == null || owner.isRemoved() || owner.getServerWorld() != world) {
            discard();
            return;
        }
        Vec3d mid = from.add(0, getHeight() * 0.5, 0);
        HitResult block = world.raycast(new RaycastContext(mid, mid.add(v), RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, this));
        EntityHitResult entity = ProjectileUtil.getEntityCollision(world, this, mid, mid.add(v),
                getBoundingBox().stretch(v).expand(0.6), e -> Targeting.isValidTarget(owner, e));
        Vec3d burstAt = null;
        if (entity != null) burstAt = entity.getEntity().getBoundingBox().getCenter();
        else if (block.getType() == HitResult.Type.BLOCK) burstAt = block.getPos();
        traveled += v.length();
        if (burstAt == null && traveled >= params.range()) burstAt = mid.add(v);
        if (burstAt != null) {
            burst(world, burstAt);
            discard();
            return;
        }
        setPosition(to);
        world.spawnParticles(TRAIL, mid.x, mid.y, mid.z, 3, 0.12, 0.12, 0.12, 0);
    }

    private void burst(ServerWorld world, Vec3d at) {
        RedParams p = params;
        double r = p.burstRadius();
        for (LivingEntity t : world.getEntitiesByClass(LivingEntity.class, new net.minecraft.util.math.Box(at, at).expand(r + 1),
                e -> Targeting.isValidTarget(owner, e) && e.getBoundingBox().getCenter().distanceTo(at) <= r + e.getWidth())) {
            t.damage(owner.getDamageSources().indirectMagic(this, owner), (float) p.damage());
            t.setVelocity(RedRules.knockback(at, t.getPos(), p.strength()));
            t.velocityModified = true;
        }
        if (SpiritServerConfig.current().abilitiesBreakBlocks() && owner.canModifyBlocks()) {
            BlockPos origin = BlockPos.ofFloored(at);
            int broken = 0;
            for (BlockPos pos : BlockPos.iterateOutwards(origin, p.blockRadius(), p.blockRadius(), p.blockRadius())) {
                if (broken >= p.maxBlocks()) break;
                BlockState s = world.getBlockState(pos);
                if (s.isAir() || !s.getFluidState().isEmpty()) continue;
                float h = s.getHardness(world, pos);
                if (h < 0f || h > p.maxBreakHardness() || !world.canPlayerModifyAt(owner, pos)) continue;
                if (world.breakBlock(pos, true, owner)) broken++;
            }
        }
        world.spawnParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.3, 0.3, 0.3, 0);
        world.spawnParticles(TRAIL, at.x, at.y, at.z, 60, r * 0.4, r * 0.4, r * 0.4, 0.1);
        world.spawnParticles(ModParticles.PIXEL_SHARD, at.x, at.y, at.z, 30, 0.3, 0.3, 0.3, 0.5);
        world.playSound(null, at.x, at.y, at.z, ModSounds.RED_BURST, SoundCategory.PLAYERS, 1.4f, 1f);
    }

    @Override protected void initDataTracker(DataTracker.Builder builder) {}
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
