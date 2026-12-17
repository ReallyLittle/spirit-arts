package dev.spiritarts.entity;

import dev.spiritarts.ability.spatial.InfinityPiercing;
import dev.spiritarts.ability.spatial.PurpleLine;
import dev.spiritarts.ability.spatial.PurpleParams;
import dev.spiritarts.block.DomeBarrierBlock;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.dome.DomeManager;
import dev.spiritarts.registry.ModEntities;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Hollow Purple: imaginary mass travelling in a straight line, erasing blocks and everything it touches. */
public class HollowPurpleEntity extends Entity implements InfinityPiercing {
    private static final DustParticleEffect GLOW = new DustParticleEffect(new Vector3f(0.65f, 0.2f, 1f), 2.5f);
    @Nullable private ServerPlayerEntity owner;
    @Nullable private PurpleParams params;
    private Vec3d dir = Vec3d.ZERO;
    private double traveled;
    private final Set<UUID> hit = new HashSet<>();
    private static final net.minecraft.entity.data.TrackedData<Float> RADIUS =
            DataTracker.registerData(HollowPurpleEntity.class, net.minecraft.entity.data.TrackedDataHandlerRegistry.FLOAT);

    /** How big to draw it (synced: the client has no params). */
    public float radius() { return dataTracker.get(RADIUS); }

    public HollowPurpleEntity(EntityType<? extends HollowPurpleEntity> type, World world) {
        super(type, world);
        this.noClip = true;
        setNoGravity(true);
    }

    public static void spawn(ServerPlayerEntity owner, Vec3d from, Vec3d look, PurpleParams params) {
        HollowPurpleEntity e = new HollowPurpleEntity(ModEntities.HOLLOW_PURPLE, owner.getServerWorld());
        e.owner = owner;
        e.params = params;
        e.dir = look.normalize();
        e.dataTracker.set(RADIUS, (float) params.radius());
        e.setPosition(from.x, from.y - e.getHeight() * 0.5, from.z);
        e.setVelocity(e.dir.multiply(params.speed()));
        owner.getServerWorld().spawnEntity(e);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3d v = getVelocity();
        if (!(getWorld() instanceof ServerWorld world)) {
            setPosition(getPos().add(v));
            return;
        }
        if (owner == null || params == null || owner.isRemoved() || owner.getServerWorld() != world) {
            discard();
            return;
        }
        PurpleParams p = params;
        Vec3d c = getBoundingBox().getCenter();
        double step = Math.min(p.speed(), p.length() - traveled);
        boolean erase = SpiritServerConfig.current().abilitiesBreakBlocks() && owner.canModifyBlocks();
        int debris = 0;
        for (BlockPos pos : PurpleLine.cells(c, dir, step, p.radius(), pos -> isProtected(world, pos))) {
            BlockState s = world.getBlockState(pos);
            if (s.isAir()) continue;
            if (erase && debris++ < 6) { // the trench throws up broken pieces of what it erases
                world.spawnParticles(new net.minecraft.particle.BlockStateParticleEffect(net.minecraft.particle.ParticleTypes.BLOCK, s),
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.4);
            }
            if (s.getBlock() instanceof DomeBarrierBlock) {
                DomeManager.damageWall(world, pos, owner, (float) p.damage());
                continue;
            }
            if (erase && world.canPlayerModifyAt(owner, pos)) world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        }
        Box sweep = getBoundingBox().stretch(dir.multiply(step)).expand(p.radius());
        for (Entity e : world.getOtherEntities(this, sweep, e -> e != owner)) {
            if (e.getBoundingBox().getCenter().distanceTo(nearest(c, step, e.getBoundingBox().getCenter())) > p.radius() + e.getWidth() * 0.5) continue;
            if (e instanceof LivingEntity living) {
                if (Targeting.isValidTarget(owner, living) && hit.add(living.getUuid())) {
                    living.damage(owner.getDamageSources().indirectMagic(this, owner), (float) p.damage());
                    if (owner instanceof net.minecraft.server.network.ServerPlayerEntity sp) dev.spiritarts.progression.Guide.goal(sp, "erased");
                }
            } else if (e instanceof ItemEntity || e instanceof ProjectileEntity) {
                e.discard(); // erased
            }
        }
        double rr = p.radius();
        world.spawnParticles(GLOW, c.x, c.y, c.z, 10, rr * 0.6, rr * 0.6, rr * 0.6, 0.01);
        Vec3d back = c.subtract(dir.multiply(rr)); // a fading purple haze left behind
        world.spawnParticles(net.minecraft.particle.ParticleTypes.REVERSE_PORTAL, back.x, back.y, back.z, 25, rr * 0.5, rr * 0.5, rr * 0.5, 0.05);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.DRAGON_BREATH, back.x, back.y, back.z, 8, rr * 0.4, rr * 0.4, rr * 0.4, 0.01);
        if (age % 10 == 0) world.playSound(null, c.x, c.y, c.z, net.minecraft.sound.SoundEvents.BLOCK_BEACON_POWER_SELECT, net.minecraft.sound.SoundCategory.PLAYERS, 2f, 0.5f);
        traveled += step;
        setPosition(getPos().add(dir.multiply(step)));
        if (traveled >= p.length()) {
            // The end: a flash and a ring of purple light spreading outward.
            world.spawnParticles(GLOW, c.x, c.y, c.z, 120, rr, rr, rr, 0.1);
            world.spawnParticles(net.minecraft.particle.ParticleTypes.FLASH, c.x, c.y, c.z, 4, 0.5, 0.5, 0.5, 0);
            for (int i = 0; i < 64; i++) {
                double a = Math.PI * 2 * i / 64;
                world.spawnParticles(net.minecraft.particle.ParticleTypes.END_ROD, c.x, c.y, c.z, 0, Math.cos(a), 0, Math.sin(a), 0.9);
                world.spawnParticles(net.minecraft.particle.ParticleTypes.DRAGON_BREATH, c.x, c.y, c.z, 0, Math.cos(a), 0.05, Math.sin(a), 0.5);
            }
            world.playSound(null, c.x, c.y, c.z, net.minecraft.sound.SoundEvents.ENTITY_GENERIC_EXPLODE.value(), net.minecraft.sound.SoundCategory.PLAYERS, 3f, 0.6f);
            discard();
        }
    }

    private Vec3d nearest(Vec3d from, double step, Vec3d point) {
        double t = Math.max(0, Math.min(step, point.subtract(from).dotProduct(dir)));
        return from.add(dir.multiply(t));
    }

    private static boolean isProtected(ServerWorld world, BlockPos pos) {
        BlockState s = world.getBlockState(pos);
        if (s.getBlock() instanceof DomeBarrierBlock) return false; // damages the wall instead of erasing it
        return s.getHardness(world, pos) < 0f || world.getBlockEntity(pos) != null || s.isOf(Blocks.BEDROCK);
    }

    @Override protected void initDataTracker(DataTracker.Builder builder) { builder.add(RADIUS, 1.5f); }
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
