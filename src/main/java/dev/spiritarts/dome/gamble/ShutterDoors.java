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
 * Shutter Strike: two of the train's doors, laid flat, snap shut on the target from above and below and pin it between
 * them (as when Hakari slams a door-table up into Yuji). The lower door appears under the target's feet, the upper one
 * drops onto its head; on contact it is hit and held until the doors vanish.
 */
public final class ShutterDoors {
    /** A train door lying flat, centred on its origin with its bottom face at y = 0: steel, green panel, window, seal. */
    static final List<TrainModel.Part> DOOR = List.of(
            new TrainModel.Part("minecraft:iron_block", 2.2f, 0.16f, 1.5f, -1.1f, 0f, -0.75f, false),
            new TrainModel.Part("minecraft:green_concrete", 0.95f, 0.18f, 1.3f, -1.0f, -0.01f, -0.65f, false),
            new TrainModel.Part("minecraft:light_blue_stained_glass", 0.7f, 0.18f, 0.5f, 0.2f, -0.01f, -0.25f, false),
            new TrainModel.Part("minecraft:black_concrete", 0.06f, 0.2f, 1.52f, -0.03f, -0.02f, -0.76f, false));

    /** Ticks for the upper door to drop; then the hit. */
    static final int SLAM_TICKS = 4;
    static final double DROP = 1.8;

    private static final class Slam {
        final ServerWorld world;
        final ServerPlayerEntity caster;
        final LivingEntity target;
        final Vec3d feet;
        final double height;
        final float damage;
        final int holdTicks;
        final List<Entity> lower, upper;
        int tick;

        Slam(ServerPlayerEntity caster, LivingEntity target, float damage, int holdTicks, List<Entity> lower, List<Entity> upper) {
            this.world = caster.getServerWorld(); this.caster = caster; this.target = target;
            this.feet = target.getPos(); this.height = target.getHeight();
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
        float yaw = TrainRush.yawFacing(to.x, to.z);
        Vec3d feet = target.getPos();
        List<Entity> lower = TrainStrikes.spawnParts(w, DOOR, feet.add(0, -0.12, 0), yaw);
        List<Entity> upper = TrainStrikes.spawnParts(w, DOOR, feet.add(0, target.getHeight() + DROP, 0), yaw);
        // Caught the moment the doors appear: no stepping out from between them.
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, SLAM_TICKS + rootTicks, 255, false, false, true));
        w.playSound(null, feet.x, feet.y, feet.z, ModSounds.TRAIN_RUSH, SoundCategory.PLAYERS, 0.8f, 1.8f);
        SLAMS.add(new Slam(caster, target, damage, rootTicks, lower, upper));
    }

    private static void tick(MinecraftServer server) {
        for (Iterator<Slam> it = SLAMS.iterator(); it.hasNext(); ) {
            Slam s = it.next();
            s.tick++;
            if (s.tick <= SLAM_TICKS) {
                double t = s.tick / (double) SLAM_TICKS;
                double y = s.feet.y + s.height + DROP * (1 - t * t);          // speeds up as it falls
                TrainStrikes.moveCar(s.upper, new Vec3d(s.feet.x, y, s.feet.z));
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
        Vec3d c = s.feet.add(0, s.height, 0);
        s.world.playSound(null, c.x, c.y, c.z, ModSounds.SHUTTER_SLAM, SoundCategory.PLAYERS, 2f, 0.9f);
        s.world.spawnParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 30, 0.9, 0.1, 0.9, 0.4);
        s.world.spawnParticles(ParticleTypes.CLOUD, c.x, s.feet.y + 0.1, c.z, 10, 0.9, 0.05, 0.9, 0.05);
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
