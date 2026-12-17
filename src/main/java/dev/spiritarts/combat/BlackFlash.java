package dev.spiritarts.combat;

import dev.spiritarts.registry.ModSounds;
import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.registry.ModEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import dev.spiritarts.network.BlackFlashPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Black Flash: a hit that lands just as the swing recharges. Each one in a row puts you deeper In the Zone,
 * which widens the window for the next. Timing only, no luck. Rules live in {@link BlackFlashRules}.
 */
public final class BlackFlash {
    private BlackFlash() {}

    private static final int HIT_PAUSE_TICKS = 2;
    private static final double FX_RANGE = 48;

    /** Target hit by each attacker's Black Flash during the swing in progress, frozen once the swing ends. */
    private static final Map<UUID, LivingEntity> STRUCK = new HashMap<>();
    private static final Map<LivingEntity, Frozen> FROZEN = new HashMap<>();

    private record Frozen(Vec3d velocity, int ticksLeft) {}

    /** Clean hits so far toward a primed fist, and when the last one landed. Not saved: a fight is a fight. */
    private record Focus(int hits, long lastHit) {}
    private static final Map<UUID, Focus> FOCUS = new HashMap<>();

    private static dev.spiritarts.data.BasicsDefinition.BlackFlash cfg() { return SpiritDefinitions.current().basics().blackFlash(); }

    /** Black Flashes in a row so far (0 outside the zone). */
    public static int chain(PlayerEntity player) {
        StatusEffectInstance zone = player.getStatusEffect(ModEffects.IN_THE_ZONE);
        return BlackFlashRules.chain(zone != null, zone == null ? 0 : zone.getAmplifier());
    }

    /** This player's window right now, in ticks after the swing recharges. */
    public static float window(PlayerEntity player) {
        float w = BlackFlashRules.window(chain(player), cfg().baseWindowTicks(), cfg().windowPerChain(), cfg().chainCap());
        return dev.spiritarts.ability.vessel.VesselRules.blackFlashWindow(w,
                player instanceof ServerPlayerEntity sp && dev.spiritarts.ability.vessel.Fingers.isVessel(sp));
    }

    /** Ticks since the swing reached full charge (negative while still recharging). Vanilla uses lastAttackedTicks + 0.5. */
    public static float ticksSinceFullCharge(PlayerEntity player, float ticksSinceSwing) {
        return ticksSinceSwing + 0.5f - player.getAttackCooldownProgressPerTick();
    }

    /**
     * Called at the start of PlayerEntity#attack, before the cooldown is reset.
     *
     * @param lastAttackedTicks ticks since the player's last swing (vanilla attack-cooldown counter)
     */
    public static boolean shouldTrigger(PlayerEntity player, Entity target, int lastAttackedTicks) {
        if (!(player instanceof ServerPlayerEntity sp)) return false;
        if (!(target instanceof LivingEntity) || !target.isAttackable() || target.handleAttack(player)) return false;
        float since = ticksSinceFullCharge(player, lastAttackedTicks);
        boolean primed = player.hasStatusEffect(ModEffects.PRIMED);
        switch (BlackFlashRules.resolve(primed, BlackFlashRules.inWindow(since, window(player)))) {
            case BLACK_FLASH -> { return true; }
            case FIZZLE -> fizzle(sp);
            case NONE -> { if (since >= 0f) buildFocus(sp); }
        }
        return false;
    }

    /** A clean, fully charged hit: one step closer to a primed fist. */
    private static void buildFocus(ServerPlayerEntity player) {
        var c = cfg();
        long now = player.getWorld().getTime();
        Focus old = FOCUS.get(player.getUuid());
        int focus = old == null ? 0 : BlackFlashRules.decayed(old.hits(), now, old.lastHit(), c.focusDrainTicks());
        focus = BlackFlashRules.addFocus(focus, c.focusHits());
        if (focus >= c.focusHits()) {
            FOCUS.remove(player.getUuid());
            player.addStatusEffect(new StatusEffectInstance(ModEffects.PRIMED, c.primedTicks(), 0, false, false, true));
            Vec3d hand = handPos(player);
            player.getServerWorld().playSound(null, hand.x, hand.y, hand.z, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.6f, 1.7f);
            dev.spiritarts.progression.Guide.hint(player, "primed");
        } else {
            FOCUS.put(player.getUuid(), new Focus(focus, now));
        }
    }

    /** A primed hit outside the window: the crackle dies, the zone and chain end, focus starts over. */
    private static void fizzle(ServerPlayerEntity player) {
        FOCUS.remove(player.getUuid());
        player.removeStatusEffect(ModEffects.PRIMED);
        player.removeStatusEffect(ModEffects.IN_THE_ZONE);
        ServerWorld world = player.getServerWorld();
        Vec3d hand = handPos(player);
        world.spawnParticles(ParticleTypes.SMOKE, hand.x, hand.y, hand.z, 8, 0.08, 0.08, 0.08, 0.02);
        world.playSound(null, hand.x, hand.y, hand.z, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.5f, 1.5f);
    }

    /** Roughly where the main hand is, for the crackle and the fizzle. */
    private static Vec3d handPos(PlayerEntity player) {
        double yaw = Math.toRadians(player.bodyYaw);
        double side = player.getMainArm() == net.minecraft.util.Arm.RIGHT ? 1 : -1;
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw)).multiply(0.38 * side);
        Vec3d look = player.getRotationVector().multiply(0.35);
        return player.getPos().add(0, player.getHeight() * 0.52, 0).add(right).add(look);
    }

    /** Applies the strike to a damage value (post-armor) and plays all feedback. Returns the new damage. */
    public static float execute(ServerPlayerEntity attacker, LivingEntity target, float damage) {
        var c = cfg();
        float boosted = Math.max(damage * c.floorMultiplier(), (float) Math.pow(damage, c.exponent()));
        int before = chain(attacker);
        int chain = before + 1;

        SpiritEnergy.restore(attacker, SpiritEnergy.get(attacker).maxSe() * c.seRestoreFraction());
        attacker.addStatusEffect(new StatusEffectInstance(ModEffects.IN_THE_ZONE,
                c.zoneDurationTicks(), BlackFlashRules.amplifierAfter(before), false, false, true));
        // In the Zone the fist stays primed: chain them while it lasts.
        attacker.addStatusEffect(new StatusEffectInstance(ModEffects.PRIMED, c.zoneDurationTicks(), 0, false, false, true));
        dev.spiritarts.progression.Guide.hint(attacker, "black_flash");
        dev.spiritarts.progression.Guide.goal(attacker, "black_flash");
        if (chain >= 4) dev.spiritarts.progression.Guide.goal(attacker, "four_in_a_row");
        STRUCK.put(attacker.getUuid(), target);

        ServerWorld world = attacker.getServerWorld();
        Vec3d center = target.getPos().add(0, target.getHeight() * 0.55, 0);
        Random random = world.getRandom();
        spawnLightning(world, center, random, 8 + 2 * Math.min(chain, c.chainCap()));
        world.spawnParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        world.spawnParticles(ModParticles.RIPPLE, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        world.spawnParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 30, 0.4, 0.4, 0.4, 0.7);
        float pitch = BlackFlashRules.pitch(chain, c.chainCap());
        world.playSound(null, center.x, center.y, center.z, ModSounds.BLACK_FLASH, SoundCategory.PLAYERS, 1.6f, pitch);
        world.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.2f, 0.55f * pitch);
        world.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.5f, 1.6f * pitch);

        BlackFlashPayload fx = new BlackFlashPayload(center.x, center.y, center.z, chain, attacker.getId(), target.getId());
        for (ServerPlayerEntity p : PlayerLookup.around(world, center, FX_RANGE)) {
            if (ServerPlayNetworking.canSend(p, BlackFlashPayload.ID)) ServerPlayNetworking.send(p, fx);
        }
        return boosted;
    }

    /** End of the swing: knockback has been applied, so hold the target still for a moment, then let it fly. */
    public static void afterAttack(PlayerEntity attacker) {
        LivingEntity target = STRUCK.remove(attacker.getUuid());
        if (target == null || !target.isAlive()) return;
        FROZEN.put(target, new Frozen(target.getVelocity(), HIT_PAUSE_TICKS));
        hold(target);
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.hasStatusEffect(ModEffects.PRIMED) || p.isSpectator()) continue;
            ServerWorld world = p.getServerWorld();
            if (p.age % 2 == 0) { // the fist crackles
                Vec3d h = handPos(p);
                world.spawnParticles(ModParticles.PIXEL_SPARK_BLACK, h.x, h.y, h.z, 2, 0.09, 0.09, 0.09, 0.01);
                world.spawnParticles(ModParticles.PIXEL_SPARK_RED, h.x, h.y, h.z, 1, 0.06, 0.06, 0.06, 0.01);
            }
            if (p.age % 18 == 0) {
                Vec3d h = handPos(p);
                world.playSound(null, h.x, h.y, h.z, SoundEvents.BLOCK_FIRE_AMBIENT, SoundCategory.PLAYERS, 0.35f, 1.8f);
            }
        }
        Iterator<Map.Entry<LivingEntity, Frozen>> it = FROZEN.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            LivingEntity target = e.getKey();
            Frozen f = e.getValue();
            if (!target.isAlive() || target.isRemoved()) { it.remove(); continue; }
            if (f.ticksLeft() <= 1) {
                target.setVelocity(f.velocity());
                target.velocityModified = true;
                it.remove();
            } else {
                hold(target);
                e.setValue(new Frozen(f.velocity(), f.ticksLeft() - 1));
            }
        }
    }

    private static void hold(LivingEntity target) {
        target.setVelocity(Vec3d.ZERO);
        target.velocityModified = true;
    }

    /** Jagged black arcs with red cores bursting out from the impact point. */
    private static void spawnLightning(ServerWorld world, Vec3d center, Random random, int bolts) {
        for (int b = 0; b < bolts; b++) {
            Vec3d dir = new Vec3d(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian()).normalize();
            Vec3d pos = center;
            for (int seg = 0; seg < 6; seg++) {
                Vec3d jitter = new Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).multiply(0.3);
                Vec3d next = pos.add(dir.multiply(0.55)).add(jitter);
                Vec3d step = next.subtract(pos);
                int points = 5;
                for (int p = 0; p <= points; p++) {
                    Vec3d at = pos.add(step.multiply(p / (double) points));
                    world.spawnParticles(ModParticles.PIXEL_SPARK_BLACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                    if (p % 2 == 0) world.spawnParticles(ModParticles.PIXEL_SPARK_RED, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0);
                }
                pos = next;
            }
        }
    }
}
