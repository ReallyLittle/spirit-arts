package dev.spiritarts.ability.jackpot;

import dev.spiritarts.ability.AbilityBehavior;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.dome.gamble.Fever;
import dev.spiritarts.dome.gamble.GlassCannon;
import dev.spiritarts.dome.gamble.TrainRush;
import dev.spiritarts.dome.gamble.TrainStrikes;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.registry.ModSounds;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/**
 * Express Line (Hakari): a train carries him up to {@code distance} blocks forward, clipping everyone in the way. For a
 * few seconds afterwards, pressing again rides it back to where he started. When the ride is over the cooldown starts,
 * unless luck skips it (always during a won gamble).
 */
public final class ExpressLine implements AbilityBehavior<ExpressLineParams> {
    private static final class Run {
        final Identifier ability;
        final ExpressLineParams p;
        final Vec3d start;
        Vec3d from, to;
        int tick;
        boolean riding = true, back;
        int windowLeft;
        List<Entity> car = List.of();
        final Set<UUID> hit = new HashSet<>();

        Run(Identifier ability, ExpressLineParams p, Vec3d start) { this.ability = ability; this.p = p; this.start = start; }
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();

    /** Who each rider last ran over, and when: Shutter Strike locks onto them for {@link ExpressRules#COMBO_TICKS}. */
    private record Clip(UUID target, long at) {}
    private static final Map<UUID, Clip> LAST_CLIP = new HashMap<>();

    /** The enemy this player just ran over with Express Line, if still fresh, alive and within {@code range}; else null. */
    public static LivingEntity comboTarget(ServerPlayerEntity p, double range) {
        Clip c = LAST_CLIP.get(p.getUuid());
        if (c == null) return null;
        if (p.getServerWorld().getTime() - c.at() > ExpressRules.COMBO_TICKS) { LAST_CLIP.remove(p.getUuid()); return null; }
        return p.getServerWorld().getEntity(c.target()) instanceof LivingEntity e && e.isAlive()
                && e.squaredDistanceTo(p) <= range * range ? e : null;
    }

    public static void forgetCombo(ServerPlayerEntity p) { LAST_CLIP.remove(p.getUuid()); }

    static {
        ServerTickEvents.END_SERVER_TICK.register(ExpressLine::tick);
    }

    @Override
    public float seCost(ServerPlayerEntity caster, ResolvedAbility<ExpressLineParams> a) {
        Run r = RUNS.get(caster.getUuid());
        return r != null && !r.riding ? 0f : a.definition().seCost(); // the ride back is free
    }

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<ExpressLineParams> a) {
        Run r = RUNS.get(caster.getUuid());
        switch (ExpressRules.press(r != null && !r.riding, r != null && r.riding)) {
            case BUSY -> { return false; }
            case RETURN -> {
                ride(caster, r, caster.getPos(), r.start, true);
                return true;
            }
            default -> {}
        }
        Vec3d dir = caster.getRotationVector().multiply(1, 0, 1);
        if (dir.lengthSquared() < 1e-4) return false;
        dir = dir.normalize();
        Vec3d start = caster.getPos();
        Vec3d end = lineEnd(caster, start, dir, a.params().distance());
        if (end.squaredDistanceTo(start) < 1) return false; // a wall right in front
        Run run = new Run(a.id(), a.params(), start);
        RUNS.put(caster.getUuid(), run);
        ride(caster, run, start, end, false);
        JackpotAbilities.bonus(caster);
        return true;
    }

    /** Furthest free spot along the line: climbs single-block steps (up to {@link ExpressRules#MAX_STEPS}), stops at walls. */
    private static Vec3d lineEnd(ServerPlayerEntity p, Vec3d start, Vec3d dir, double distance) {
        ServerWorld w = p.getServerWorld();
        Box box = p.getBoundingBox();
        Vec3d last = start;
        int steps = 0;
        for (double d = 0.5; d <= distance; d += 0.5) {
            Vec3d at = start.add(dir.multiply(d)).add(0, steps, 0);
            if (!w.isSpaceEmpty(p, box.offset(at.subtract(start)))) {
                Vec3d up = at.add(0, 1, 0);
                if (steps >= ExpressRules.MAX_STEPS || !w.isSpaceEmpty(p, box.offset(up.subtract(start)))) break;
                steps++;
                at = up;
            }
            last = at;
        }
        return last;
    }

    private static void ride(ServerPlayerEntity p, Run r, Vec3d from, Vec3d to, boolean back) {
        r.from = from; r.to = to; r.tick = 0; r.riding = true; r.back = back; r.hit.clear();
        Vec3d dir = to.subtract(from).normalize();
        r.car = TrainStrikes.spawnCar(p.getServerWorld(), from.add(dir.multiply(0.6)), TrainRush.yawFacing(dir.x, dir.z));
        p.getServerWorld().playSound(null, from.x, from.y, from.z, ModSounds.TRAIN_RUSH, SoundCategory.PLAYERS, 1.6f, 1.2f);
    }

    private static void tick(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Run>> it = RUNS.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            Run r = en.getValue();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(en.getKey());
            if (p == null || !p.isAlive()) {
                if (!r.car.isEmpty() && r.car.get(0).getWorld() instanceof ServerWorld w) TrainStrikes.removeCar(w, r.car);
                it.remove();
                continue;
            }
            if (r.riding) {
                r.tick++;
                Vec3d dir = r.to.subtract(r.from).normalize();
                Vec3d at = r.from.lerp(r.to, ExpressRules.progress(r.tick));
                p.requestTeleport(at.x, at.y, at.z);
                p.setVelocity(Vec3d.ZERO);
                p.fallDistance = 0;
                TrainStrikes.moveCar(r.car, at.add(dir.multiply(0.6)));
                clip(p, r, dir);
                p.getServerWorld().spawnParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 3, 0.4, 0.1, 0.4, 0.02);
                if (r.tick >= ExpressRules.DASH_TICKS) {
                    r.riding = false;
                    TrainStrikes.removeCar(p.getServerWorld(), r.car);
                    r.car = List.of();
                    // Step off the train still moving, so the ride flows into running or a follow-up.
                    Vec3d carry = dir.multiply(ExpressRules.EXIT_SPEED);
                    p.setVelocity(carry.x, 0.1, carry.z);
                    p.velocityModified = true;
                    if (r.back) { finish(p, r); it.remove(); }
                    else r.windowLeft = r.p.windowTicks();
                }
            } else if (--r.windowLeft <= 0) {
                finish(p, r);
                it.remove();
            } else if (r.windowLeft % 10 == 0) {
                p.sendMessage(Text.translatable("message.spiritarts.express.ride_back",
                        Text.keybind("key.spiritarts.activate_ability"), (r.windowLeft + 19) / 20).formatted(Formatting.YELLOW), true);
            }
        }
    }

    /** Everyone the car runs into is hit, thrown aside, and adds a Fever stack. */
    private static void clip(ServerPlayerEntity p, Run r, Vec3d dir) {
        ServerWorld w = p.getServerWorld();
        Vec3d side = new Vec3d(-dir.z, 0, dir.x);
        for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(1.0),
                e -> e != p && e.isAlive() && !e.isSpectator() && !r.hit.contains(e.getUuid()))) {
            r.hit.add(e.getUuid());
            LAST_CLIP.put(p.getUuid(), new Clip(e.getUuid(), w.getTime()));
            e.damage(w.getDamageSources().playerAttack(p), GlassCannon.abilityDamage(r.p.damage(), Fever.active(p)));
            Vec3d push = side.multiply(side.dotProduct(e.getPos().subtract(p.getPos())) >= 0 ? 1.1 : -1.1);
            e.addVelocity(push.x, 0.35, push.z);
            e.velocityModified = true;
            w.playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.SHUTTER_SLAM, SoundCategory.PLAYERS, 0.7f, 1.4f);
            Fever.addStack(p.getUuid());
            dev.spiritarts.progression.Guide.hint(p, "fever_stack");
            if (Fever.stacks(p.getUuid()) >= 5) dev.spiritarts.progression.Guide.goal(p, "fever_pitch");
        }
    }

    /** The ride is over: start the cooldown, unless luck (or a won gamble) skips it. */
    private static void finish(ServerPlayerEntity p, Run r) {
        boolean jackpot = Fever.active(p);
        if (ExpressRules.lucky(p.getRandom().nextDouble(), r.p.luckyChance(), jackpot)) {
            p.sendMessage(Text.translatable("message.spiritarts.express.lucky").formatted(Formatting.GOLD), true);
            p.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.4f);
            return;
        }
        SpiritEnergy.get(p).setCooldown(r.ability, GlassCannon.cooldown(r.p.cooldownTicks(), jackpot));
    }
}
