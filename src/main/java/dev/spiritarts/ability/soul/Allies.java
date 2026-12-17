package dev.spiritarts.ability.soul;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import dev.spiritarts.mixin.MobEntityAccessor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.AbstractPiglinEntity;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

import java.util.*;

/**
 * Mahito's transfigured mobs: they fight for their owner for a short time, then crumble. Never saved: any found on
 * load are removed. They never hurt their owner or each other, and drop nothing when they die.
 */
public final class Allies {
    private Allies() {}

    public static final String TAG = "spiritarts_transfigured";

    private record Ally(UUID mob, RegistryKey<World> world, long expires) {}

    private static final Map<UUID, Deque<Ally>> BY_OWNER = new HashMap<>();
    private static final Map<UUID, UUID> OWNER_OF = new HashMap<>();
    private static final Map<UUID, UUID> FOCUS = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Allies::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { BY_OWNER.clear(); OWNER_OF.clear(); FOCUS.clear(); });
        ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
            if (e.getCommandTags().contains(TAG) && !OWNER_OF.containsKey(e.getUuid())) e.discard();
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) -> {
            Entity attacker = source.getAttacker();
            if (attacker == null) return true;
            UUID a = sideOf(attacker), v = sideOf(victim);
            return !(a != null && a.equals(v) && (OWNER_OF.containsKey(attacker.getUuid()) || OWNER_OF.containsKey(victim.getUuid())));
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
            Entity attacker = source.getAttacker();
            if (!(attacker instanceof LivingEntity)) return;
            if (BY_OWNER.containsKey(attacker.getUuid()) && !isAllyOf(victim, attacker.getUuid())) FOCUS.put(attacker.getUuid(), victim.getUuid());
            if (BY_OWNER.containsKey(victim.getUuid()) && !isAllyOf(attacker, victim.getUuid())) FOCUS.put(victim.getUuid(), attacker.getUuid());
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
            if (!OWNER_OF.containsKey(e.getUuid())) return true;
            crumble(e); // no drops, no XP
            return false;
        });
    }

    /** The owner a mob fights for, or the entity itself if it is an owner/anyone else. */
    private static UUID sideOf(Entity e) {
        return OWNER_OF.getOrDefault(e.getUuid(), e.getUuid());
    }

    public static boolean isAllyOf(Entity e, UUID owner) {
        return e != null && owner.equals(OWNER_OF.get(e.getUuid()));
    }

    public static boolean isAlly(Entity e) { return e != null && OWNER_OF.containsKey(e.getUuid()); }

    /** Makes {@code mob} (not yet spawned) fight for {@code owner}; the oldest crumble past {@code cap}. */
    public static void add(ServerPlayerEntity owner, MobEntity mob, int lifetimeTicks, int cap) {
        MinecraftServer server = owner.getServer();
        Deque<Ally> list = BY_OWNER.computeIfAbsent(owner.getUuid(), k -> new ArrayDeque<>());
        for (int n = SoulRules.toCrumble(list.size(), cap); n > 0 && !list.isEmpty(); n--) crumble(server, list.pollFirst());
        mob.addCommandTag(TAG);
        ((MobEntityAccessor) mob).spiritarts$targetSelector().clear(g -> true);
        mob.setTarget(null);
        if (mob instanceof AbstractPiglinEntity p) p.setImmuneToZombification(true);
        if (mob instanceof HoglinEntity h) h.setImmuneToZombification(true);
        list.addLast(new Ally(mob.getUuid(), mob.getWorld().getRegistryKey(), server.getOverworld().getTime() + lifetimeTicks));
        OWNER_OF.put(mob.getUuid(), owner.getUuid());
    }

    private static void tick(MinecraftServer server) {
        long now = server.getOverworld().getTime();
        for (Iterator<Map.Entry<UUID, Deque<Ally>>> it = BY_OWNER.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            ServerPlayerEntity owner = server.getPlayerManager().getPlayer(entry.getKey());
            boolean ownerGone = owner == null || !owner.isAlive();
            for (Iterator<Ally> ai = entry.getValue().iterator(); ai.hasNext(); ) {
                Ally a = ai.next();
                ServerWorld w = server.getWorld(a.world);
                Entity e = w == null ? null : w.getEntity(a.mob);
                if (e == null || !e.isAlive()) { OWNER_OF.remove(a.mob); ai.remove(); continue; }
                if (ownerGone || now >= a.expires || owner.getWorld() != w) { crumble(e); ai.remove(); continue; }
                if (e instanceof MobEntity m) steer(owner, m);
            }
            if (entry.getValue().isEmpty() || ownerGone) { FOCUS.remove(entry.getKey()); it.remove(); }
        }
    }

    private static void steer(ServerPlayerEntity owner, MobEntity mob) {
        UUID focusId = FOCUS.get(owner.getUuid());
        Entity f = focusId == null ? null : ((ServerWorld) mob.getWorld()).getEntity(focusId);
        LivingEntity focus = f instanceof LivingEntity l && l.isAlive() && l != owner && !isAllyOf(l, owner.getUuid())
                && l.squaredDistanceTo(owner) < 32 * 32 ? l : null;
        var brain = mob.getBrain();
        if (focus != null) {
            mob.setTarget(focus);
            if (brain.hasMemoryModule(MemoryModuleType.ATTACK_TARGET)) brain.remember(MemoryModuleType.ATTACK_TARGET, focus);
            return;
        }
        LivingEntity t = mob.getTarget();
        if (t == owner || isAllyOf(t, owner.getUuid())) mob.setTarget(null);
        if (brain.hasMemoryModule(MemoryModuleType.ATTACK_TARGET)) {
            var bt = brain.getOptionalRegisteredMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
            if (bt == owner || isAllyOf(bt, owner.getUuid())) brain.forget(MemoryModuleType.ATTACK_TARGET);
        }
        if (brain.hasMemoryModule(MemoryModuleType.ANGRY_AT)) brain.forget(MemoryModuleType.ANGRY_AT);
        double d = mob.squaredDistanceTo(owner);
        if (d > 24 * 24) mob.refreshPositionAndAngles(owner.getX(), owner.getY(), owner.getZ(), mob.getYaw(), 0);
        else if (d > 10 * 10) mob.getNavigation().startMovingTo(owner, 1.2);
    }

    private static void crumble(MinecraftServer server, Ally a) {
        ServerWorld w = server.getWorld(a.world);
        Entity e = w == null ? null : w.getEntity(a.mob);
        OWNER_OF.remove(a.mob);
        if (e != null) crumble(e);
    }

    /** Soul particles, then gone. */
    public static void crumble(Entity e) {
        OWNER_OF.remove(e.getUuid());
        puff(e);
        e.discard();
    }

    public static void puff(Entity e) {
        if (!(e.getWorld() instanceof ServerWorld w)) return;
        w.spawnParticles(ParticleTypes.SOUL, e.getX(), e.getBodyY(0.5), e.getZ(), 18,
                e.getWidth() / 2, e.getHeight() / 2, e.getWidth() / 2, 0.02);
        w.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.BLOCK_SOUL_SAND_BREAK, SoundCategory.PLAYERS, 1f, 0.7f);
    }
}
