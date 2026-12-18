package dev.spiritarts.entity;

import dev.spiritarts.ability.vessel.FlameArrowParams;
import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Sukuna's Flame Arrow: a streak of fire flying straight that bursts into a fiery explosion on whatever it hits. */
public class FlameArrowEntity extends Entity {
    @Nullable private ServerPlayerEntity owner;
    @Nullable private FlameArrowParams params;
    private double traveled;

    public FlameArrowEntity(EntityType<? extends FlameArrowEntity> type, World world) {
        super(type, world);
        noClip = true;
        setNoGravity(true);
    }

    public static void fire(ServerPlayerEntity owner, Vec3d from, Vec3d dir, FlameArrowParams p) {
        FlameArrowEntity e = new FlameArrowEntity(ModEntities.FLAME_ARROW, owner.getServerWorld());
        e.owner = owner;
        e.params = p;
        e.setPosition(from);
        e.setVelocity(dir.normalize().multiply(p.speed()));
        owner.getServerWorld().spawnEntity(e);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(getWorld() instanceof ServerWorld w)) return;
        if (owner == null || params == null || owner.isRemoved()) { discard(); return; }
        Vec3d from = getPos(), v = getVelocity(), to = from.add(v);
        HitResult block = w.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        Vec3d end = block.getType() == HitResult.Type.MISS ? to : block.getPos();
        LivingEntity hit = null;
        for (Entity e : w.getOtherEntities(this, new Box(from, end).expand(0.6), e -> e != owner && e instanceof LivingEntity)) {
            if (e instanceof LivingEntity l && Targeting.isValidTarget(owner, l)) { hit = l; end = l.getBoundingBox().getCenter(); break; }
        }
        // the arrow's streak: a dense line of fire
        for (int i = 0; i < 6; i++) {
            Vec3d p = from.lerp(end, i / 6.0);
            w.spawnParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 3, 0.05, 0.05, 0.05, 0.01);
            w.spawnParticles(ParticleTypes.SMALL_FLAME, p.x, p.y, p.z, 2, 0.12, 0.12, 0.12, 0.02);
        }
        traveled += from.distanceTo(end);
        if (hit != null || block.getType() != HitResult.Type.MISS) { burst(w, end, hit); return; }
        setPosition(end);
        if (traveled >= params.range()) burst(w, end, null);
    }

    private void burst(ServerWorld w, Vec3d at, @Nullable LivingEntity hit) {
        if (hit != null) hit.damage(w.getDamageSources().indirectMagic(this, owner), params.damage());
        boolean breaks = SpiritServerConfig.current().abilitiesBreakBlocks() && owner.canModifyBlocks();
        // Explosions ignore spawn protection in vanilla; this one checks every block it would break, so it can't
        // grief a server's spawn or reach past the world border, however close to the edge it lands.
        net.minecraft.world.explosion.ExplosionBehavior guard = new net.minecraft.world.explosion.ExplosionBehavior() {
            @Override
            public boolean canDestroyBlock(net.minecraft.world.explosion.Explosion explosion, net.minecraft.world.BlockView world,
                                           net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState state, float power) {
                return (!(owner instanceof net.minecraft.entity.player.PlayerEntity pl) || w.canPlayerModifyAt(pl, pos))
                        && super.canDestroyBlock(explosion, world, pos, state, power);
            }
        };
        w.createExplosion(this, w.getDamageSources().explosion(this, owner), guard, at.x, at.y, at.z, params.power(), true,
                breaks ? World.ExplosionSourceType.TNT : World.ExplosionSourceType.NONE);
        w.spawnParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 120, 1.2, 1.2, 1.2, 0.25);
        w.spawnParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 30, 1, 1, 1, 0);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 2f, 0.6f);
        discard();
    }

    @Override protected void initDataTracker(DataTracker.Builder builder) {}
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
