package dev.spiritarts.dome.gamble;

import dev.spiritarts.registry.ModSounds;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Shutter Strike: two of the train's doors, laid flat at waist height, slide in from either side and slam their edges
 * shut on the target, pinning it between them like train doors closing on someone. On contact it is hit and held until
 * the doors vanish.
 */
public final class ShutterDoors {
    /**
     * A train door lying flat. Its closing edge (black rubber seal) is at local x = 0 and it reaches back along +x;
     * centred on y = 0 and z = 0: steel, a window near the edge, green panel at the back.
     */
    static final List<TrainModel.Part> DOOR = List.of(
            new TrainModel.Part("minecraft:iron_block", 2.2f, 0.26f, 1.5f, 0.06f, -0.13f, -0.75f, false),
            new TrainModel.Part("minecraft:light_blue_stained_glass", 0.6f, 0.28f, 0.6f, 0.35f, -0.14f, -0.3f, false),
            new TrainModel.Part("minecraft:green_concrete", 1.0f, 0.28f, 1.3f, 1.15f, -0.14f, -0.65f, false),
            new TrainModel.Part("minecraft:black_concrete", 0.1f, 0.3f, 1.54f, -0.04f, -0.15f, -0.77f, false));

    /** Ticks for the doors to slide shut; then the hit. */
    static final int SLAM_TICKS = 4;
    /** How far out each door's edge starts. */
    static final double OPEN = 2.6;

    private static final class Slam {
        final ServerWorld world;
        final ServerPlayerEntity caster;
        final LivingEntity target;
        final Vec3d feet, side;
        final double height, halfWidth;
        final float damage;
        final int holdTicks;
        final List<Entity> lower, upper;
        int tick;

        Slam(ServerPlayerEntity caster, LivingEntity target, Vec3d side, float damage, int holdTicks, List<Entity> lower, List<Entity> upper) {
            this.world = caster.getServerWorld(); this.caster = caster; this.target = target; this.side = side;
            this.feet = target.getPos(); this.height = target.getHeight(); this.halfWidth = target.getWidth() / 2;
            this.damage = damage; this.holdTicks = holdTicks; this.lower = lower; this.upper = upper;
        }
    }

    private static final List<Slam> SLAMS = new ArrayList<>();

    static {
        ServerTickEvents.END_SERVER_TICK.register(ShutterDoors::tick);
    }

    private ShutterDoors() {}

    public static void slam(ServerPlayerEntity caster, LivingEntity target, float damage, int rootTicks) {
        ServerWorld w = caster.getServerWorld();
        Vec3d to = target.getPos().subtract(caster.getPos());
        // The doors close across your line of sight, so you see both edges meet on the target.
        Vec3d side = new Vec3d(-to.z, 0, to.x);
        side = side.lengthSquared() < 1e-4 ? new Vec3d(1, 0, 0) : side.normalize();
        Vec3d feet = target.getPos();
        List<Entity> lower = TrainStrikes.spawnParts(w, DOOR, doorPos(feet, target.getHeight(), side, OPEN), outward(side));
        List<Entity> upper = TrainStrikes.spawnParts(w, DOOR, doorPos(feet, target.getHeight(), side.multiply(-1), OPEN), outward(side.multiply(-1)));
        // Caught the moment the doors appear: no stepping out from between them.
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, SLAM_TICKS + rootTicks, 255, false, false, true));
        w.playSound(null, feet.x, feet.y, feet.z, ModSounds.TRAIN_RUSH, SoundCategory.PLAYERS, 0.8f, 1.8f);
        SLAMS.add(new Slam(caster, target, side, damage, rootTicks, lower, upper));
    }

    /** Where a door's edge sits: {@code gap} blocks out along {@code out}, at the target's waist. */
    static Vec3d doorPos(Vec3d feet, double height, Vec3d out, double gap) {
        return feet.add(out.multiply(gap)).add(0, height * 0.5, 0);
    }

    /** The yaw that turns the door's local +x (its back) toward {@code out}, so its edge faces the target. */
    static float outward(Vec3d out) {
        return TrainRush.yawFacing(-out.z, out.x);
    }

    private static void tick(MinecraftServer server) {
        for (Iterator<Slam> it = SLAMS.iterator(); it.hasNext(); ) {
            Slam s = it.next();
            s.tick++;
            if (s.tick <= SLAM_TICKS) {
                double t = s.tick / (double) SLAM_TICKS;
                double gap = s.halfWidth + (OPEN - s.halfWidth) * (1 - t * t);   // speeds up as they close
                TrainStrikes.moveCar(s.lower, doorPos(s.feet, s.height, s.side, gap));
                TrainStrikes.moveCar(s.upper, doorPos(s.feet, s.height, s.side.multiply(-1), gap));
                if (s.tick == SLAM_TICKS) hit(s);
            } else if (s.target.isAlive() && s.tick < SLAM_TICKS + s.holdTicks) {
                s.target.setVelocity(0, Math.min(0, s.target.getVelocity().y), 0);  // pinned: no jumping out
                s.target.velocityModified = true;
            }
            if (s.tick >= SLAM_TICKS + s.holdTicks || (!s.target.isAlive() && s.tick > SLAM_TICKS)) {
                TrainStrikes.removeCar(s.world, s.lower);
                TrainStrikes.removeCar(s.world, s.upper);
                it.remove();
            }
        }
    }

    private static void hit(Slam s) {
        Vec3d c = s.feet.add(0, s.height * 0.5, 0);
        s.world.playSound(null, c.x, c.y, c.z, ModSounds.SHUTTER_SLAM, SoundCategory.PLAYERS, 2f, 0.9f);
        s.world.spawnParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 30, 0.2, 0.6, 0.2, 0.4);
        s.world.spawnParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 10, 0.1, 0.4, 0.1, 0.05);
        // Only if it's still between the doors (it was slowed, but knockback or teleports can move it).
        if (s.target.isAlive() && s.target.getPos().multiply(1, 0, 1).squaredDistanceTo(s.feet.multiply(1, 0, 1)) < 1.5 * 1.5
                && s.caster.isAlive()) {
            s.target.damage(s.world.getDamageSources().playerAttack(s.caster), s.damage);
        }
    }

    public static void clearAll() {
        for (Slam s : SLAMS) { s.lower.forEach(Entity::discard); s.upper.forEach(Entity::discard); }
        SLAMS.clear();
    }
}
