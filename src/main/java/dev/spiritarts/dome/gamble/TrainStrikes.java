package dev.spiritarts.dome.gamble;

import dev.spiritarts.registry.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Shutter Doors: two trains rush in from both sides and slam shut on a target. Built from block display entities,
 * tagged so any left behind by a crash are removed when their chunk loads.
 */
public final class TrainStrikes {
    public static final String TAG = "spiritarts_train";

    private static final class Strike {
        final ServerWorld world;
        final UUID caster, target;
        final Vec3d center, side;
        final float damage;
        final List<List<Entity>> cars = new ArrayList<>();
        final java.util.Set<UUID> run_over = new java.util.HashSet<>();
        int tick;

        Strike(ServerWorld world, UUID caster, UUID target, Vec3d center, Vec3d side, float damage) {
            this.world = world; this.caster = caster; this.target = target;
            this.center = center; this.side = side; this.damage = damage;
        }
    }

    private static final List<Strike> STRIKES = new ArrayList<>();
    private static boolean spawning;

    private TrainStrikes() {}

    public static void start(ServerPlayerEntity caster, LivingEntity target, float damage, int rootTicks) {
        ServerWorld world = caster.getServerWorld();
        Vec3d c = target.getPos();
        Vec3d side = c.subtract(caster.getPos()).crossProduct(new Vec3d(0, 1, 0)).multiply(1, 0, 1);
        side = side.lengthSquared() < 1e-4 ? new Vec3d(1, 0, 0) : side.normalize();
        Strike s = new Strike(world, caster.getUuid(), target.getUuid(), c, side, damage);
        // Held in place while the trains come, then for the root.
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, TrainRush.IMPACT_TICK + rootTicks, 255,
                false, false, true));
        for (int dir = -1; dir <= 1; dir += 2) {
            Vec3d from = side.multiply(dir);           // the side this car comes from
            Vec3d travel = from.multiply(-1);
            float yaw = TrainRush.yawFacing(travel.x, travel.z);
            Vec3d pos = nose(s, dir, 0);
            List<Entity> parts = new ArrayList<>();
            spawning = true;
            try {
                for (TrainModel.Part p : TrainModel.CAR) {
                    Entity e = EntityType.loadEntityWithPassengers(partNbt(p, pos, yaw), world, x -> x);
                    if (e != null && world.spawnEntity(e)) parts.add(e);
                }
            } finally {
                spawning = false;
            }
            s.cars.add(parts);
        }
        world.playSound(null, c.x, c.y, c.z, ModSounds.TRAIN_RUSH, SoundCategory.PLAYERS, 2f, 1f);
        STRIKES.add(s);
    }

    public static void tick(MinecraftServer server) {
        for (Iterator<Strike> it = STRIKES.iterator(); it.hasNext(); ) {
            Strike s = it.next();
            s.tick++;
            if (s.tick <= TrainRush.IMPACT_TICK) {
                for (int i = 0; i < s.cars.size(); i++) {
                    int dir = i == 0 ? -1 : 1;
                    Vec3d pos = nose(s, dir, s.tick);
                    for (Entity e : s.cars.get(i)) e.refreshPositionAndAngles(pos.x, pos.y, pos.z, e.getYaw(), 0);
                }
                runOver(s);
                if (s.tick % 2 == 0) {
                    for (int dir = -1; dir <= 1; dir += 2) {
                        Vec3d p = nose(s, dir, s.tick);
                        s.world.spawnParticles(ParticleTypes.CLOUD, p.x, p.y + 0.2, p.z, 3, 0.6, 0.1, 0.6, 0.02);
                    }
                }
            }
            if (s.tick == TrainRush.IMPACT_TICK) impact(s);
            if (s.tick >= TrainRush.GONE_TICK) {
                for (List<Entity> car : s.cars) for (Entity e : car) {
                    s.world.spawnParticles(ParticleTypes.POOF, e.getX(), e.getY() + 1.4, e.getZ(), 6, 0.8, 0.6, 0.8, 0.02);
                    e.discard();
                }
                it.remove();
            }
        }
    }

    /** Anyone a car passes through is hit and thrown along with it. */
    private static void runOver(Strike s) {
        ServerPlayerEntity caster = s.world.getEntity(s.caster) instanceof ServerPlayerEntity p ? p : null;
        if (caster == null) return;
        double reach = TrainRush.START_DISTANCE + TrainRush.CAR_LENGTH + 2;
        Vec3d across = new Vec3d(-s.side.z, 0, s.side.x);
        double front = 0.45 + TrainRush.frontDistance(s.tick);
        for (LivingEntity v : s.world.getEntitiesByClass(LivingEntity.class,
                new net.minecraft.util.math.Box(s.center, s.center).expand(reach, 4, reach), LivingEntity::isAlive)) {
            if (v == caster || v.getUuid().equals(s.target) || s.run_over.contains(v.getUuid()) || v.isSpectator()) continue;
            Vec3d rel = v.getPos().subtract(s.center);
            for (int dir = -1; dir <= 1; dir += 2) {
                Vec3d out = s.side.multiply(dir);
                if (TrainRush.inCar(front, rel.dotProduct(out), rel.dotProduct(across), rel.y)) {
                    s.run_over.add(v.getUuid());
                    v.damage(s.world.getDamageSources().playerAttack(caster), s.damage);
                    Vec3d push = out.multiply(-1.2).add(0, 0.5, 0);
                    v.addVelocity(push.x, push.y, push.z);
                    v.velocityModified = true;
                    s.world.spawnParticles(ParticleTypes.CRIT, v.getX(), v.getY() + 1, v.getZ(), 12, 0.3, 0.5, 0.3, 0.3);
                    s.world.playSound(null, v.getX(), v.getY(), v.getZ(), ModSounds.SHUTTER_SLAM, SoundCategory.PLAYERS, 1f, 1.3f);
                    break;
                }
            }
        }
    }

    private static void impact(Strike s) {
        Vec3d c = s.center;
        // Caught between the doors: everyone at the meeting point is crushed.
        if (s.world.getEntity(s.caster) instanceof ServerPlayerEntity cp) {
            for (LivingEntity v : s.world.getEntitiesByClass(LivingEntity.class,
                    new net.minecraft.util.math.Box(c, c).expand(1.5, 2, 1.5), LivingEntity::isAlive)) {
                if (v != cp && !v.getUuid().equals(s.target) && s.run_over.add(v.getUuid())) {
                    v.damage(s.world.getDamageSources().playerAttack(cp), s.damage);
                }
            }
        }
        s.world.spawnParticles(ParticleTypes.EXPLOSION, c.x, c.y + 1.2, c.z, 3, 0.4, 0.4, 0.4, 0);
        s.world.spawnParticles(ParticleTypes.CRIT, c.x, c.y + 1.2, c.z, 30, 0.6, 0.8, 0.6, 0.4);
        s.world.playSound(null, c.x, c.y, c.z, ModSounds.SHUTTER_SLAM, SoundCategory.PLAYERS, 2f, 0.9f);
        if (s.world.getEntity(s.target) instanceof LivingEntity t && t.isAlive()
                && t.getPos().squaredDistanceTo(c) < 3.0 * 3.0
                && s.world.getEntity(s.caster) instanceof ServerPlayerEntity caster) {
            t.damage(s.world.getDamageSources().playerAttack(caster), s.damage);
        }
    }

    /** Where car {@code dir}'s nose is: on the line through the target, closing in from that side. */
    private static Vec3d nose(Strike s, int dir, int tick) {
        return s.center.add(s.side.multiply(dir * (0.45 + TrainRush.frontDistance(tick))));
    }

    private static NbtCompound partNbt(TrainModel.Part p, Vec3d pos, float yaw) {
        NbtCompound n = new NbtCompound();
        n.putString("id", "minecraft:block_display");
        NbtCompound state = new NbtCompound();
        state.putString("Name", p.block());
        n.put("block_state", state);
        NbtCompound tf = new NbtCompound();
        tf.put("left_rotation", floats(0, 0, 0, 1));
        tf.put("right_rotation", floats(0, 0, 0, 1));
        tf.put("translation", floats(p.ox(), p.oy(), p.oz()));
        tf.put("scale", floats(p.sx(), p.sy(), p.sz()));
        n.put("transformation", tf);
        n.putInt("teleport_duration", 2);
        n.putFloat("view_range", 2f);
        if (p.glow()) {
            NbtCompound b = new NbtCompound();
            b.putInt("sky", 15);
            b.putInt("block", 15);
            n.put("brightness", b);
        }
        NbtList tags = new NbtList();
        tags.add(NbtString.of(TAG));
        n.put("Tags", tags);
        NbtList at = new NbtList();
        at.add(NbtDouble.of(pos.x)); at.add(NbtDouble.of(pos.y)); at.add(NbtDouble.of(pos.z));
        n.put("Pos", at);
        n.put("Rotation", floats(yaw, 0));
        return n;
    }

    private static NbtList floats(float... v) {
        NbtList l = new NbtList();
        for (float f : v) l.add(NbtFloat.of(f));
        return l;
    }

    /** Train cars other features (Express Line) run themselves, so cleanUp leaves them alone. */
    private static final java.util.Set<Entity> LOOSE = new java.util.HashSet<>();

    /** One train car whose nose is at {@code pos}, facing {@code yaw}. Move it with {@link #moveCar}, end it with {@link #removeCar}. */
    public static List<Entity> spawnCar(ServerWorld world, Vec3d pos, float yaw) {
        return spawnParts(world, TrainModel.CAR, pos, yaw);
    }

    /** Any block model (train car, shutter door) at {@code pos}, facing {@code yaw}; tagged for crash clean-up. */
    public static List<Entity> spawnParts(ServerWorld world, List<TrainModel.Part> model, Vec3d pos, float yaw) {
        List<Entity> parts = new ArrayList<>();
        spawning = true;
        try {
            for (TrainModel.Part p : model) {
                Entity e = EntityType.loadEntityWithPassengers(partNbt(p, pos, yaw), world, x -> x);
                if (e != null && world.spawnEntity(e)) parts.add(e);
            }
        } finally {
            spawning = false;
        }
        LOOSE.addAll(parts);
        return parts;
    }

    public static void moveCar(List<Entity> car, Vec3d pos) {
        for (Entity e : car) e.refreshPositionAndAngles(pos.x, pos.y, pos.z, e.getYaw(), 0);
    }

    public static void removeCar(ServerWorld world, List<Entity> car) {
        for (Entity e : car) {
            world.spawnParticles(ParticleTypes.POOF, e.getX(), e.getY() + 1.4, e.getZ(), 4, 0.8, 0.6, 0.8, 0.02);
            e.discard();
            LOOSE.remove(e);
        }
    }

    /** Removes train parts left behind by a crash or a server stop. */
    public static void cleanUp(Entity e) {
        if (!spawning && e.getCommandTags().contains(TAG) && !LOOSE.contains(e) && STRIKES.stream().noneMatch(s -> s.cars.stream().anyMatch(c -> c.contains(e)))) {
            e.discard();
        }
    }

    public static void clearAll() {
        for (Strike s : STRIKES) for (List<Entity> car : s.cars) car.forEach(Entity::discard);
        STRIKES.clear();
        LOOSE.forEach(Entity::discard);
        LOOSE.clear();
    }
}
