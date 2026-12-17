package dev.spiritarts.dome.gamble;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.dome.ActiveDome;
import dev.spiritarts.dome.DomeManager;
import dev.spiritarts.network.GambleArenaPayload;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.fantasy.Fantasy;
import xyz.nucleoid.fantasy.RuntimeWorldConfig;
import xyz.nucleoid.fantasy.RuntimeWorldHandle;
import xyz.nucleoid.fantasy.util.VoidChunkGenerator;

import java.util.*;

/**
 * The Idle Death Gamble standoff. Hakari and one enemy are taken to a temporary, empty, glowing-white world (Fantasy),
 * placed 14 blocks apart facing each other, and frozen: nobody moves, attacks, uses anything or takes damage until
 * the domain ends. Then both go back exactly where they stood and the world is deleted.
 */
public final class Standoff {
    public static final Identifier ARENA_TYPE = SpiritArts.id("gamble_arena");
    /** Marks a player who is (or was, if the server stopped badly) in an arena; cleared when they are sent back. */
    private static final String TAG = "spiritarts_arena";

    private record Return(RegistryKey<World> world, Vec3d pos, float yaw, float pitch, boolean noGravity,
                          boolean aiDisabled) {}

    private static final class Arena {
        final UUID caster, target;
        final RuntimeWorldHandle handle;
        final Map<UUID, Return> returns = new HashMap<>();
        final Map<UUID, Vec3d> spots = new HashMap<>();

        Arena(UUID caster, UUID target, RuntimeWorldHandle handle) {
            this.caster = caster;
            this.target = target;
            this.handle = handle;
        }
    }

    private static final Map<UUID, Arena> ARENAS = new HashMap<>(); // by dome id
    private static final Set<UUID> FROZEN = new HashSet<>();

    private Standoff() {}

    public static void init() {
        // Nobody in a standoff takes damage; /kill and the void still work, so an admin can clear a stuck one.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !frozen(entity)
                || source.isOf(net.minecraft.entity.damage.DamageTypes.GENERIC_KILL)
                || source.isOf(net.minecraft.entity.damage.DamageTypes.OUT_OF_WORLD));
        AttackEntityCallback.EVENT.register((p, w, h, e, hit) -> frozen(p) ? ActionResult.FAIL : ActionResult.PASS);
        AttackBlockCallback.EVENT.register((p, w, h, pos, dir) -> frozen(p) ? ActionResult.FAIL : ActionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, hit) -> frozen(p) ? ActionResult.FAIL : ActionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, hit) -> frozen(p) ? ActionResult.FAIL : ActionResult.PASS);
        UseItemCallback.EVENT.register((p, w, h) -> frozen(p)
                ? TypedActionResult.fail(p.getStackInHand(h)) : TypedActionResult.pass(p.getStackInHand(h)));
    }

    /** Frozen in a standoff: no moving, attacking, using anything, and no damage taken. */
    public static boolean frozen(@Nullable Entity e) { return e != null && FROZEN.contains(e.getUuid()); }

    public static boolean isStandoff(UUID domeId) { return ARENAS.containsKey(domeId); }

    /** Who the caster would gamble with: the closest living thing within 45° of their aim, else the closest. */
    @Nullable
    public static LivingEntity findTarget(ServerPlayerEntity caster, double radius) {
        List<LivingEntity> found = caster.getServerWorld().getEntitiesByClass(LivingEntity.class,
                caster.getBoundingBox().expand(radius), e -> e != caster && e.isAlive()
                        && e.squaredDistanceTo(caster) <= radius * radius && !frozen(e)
                        && DomeManager.canTrap(caster.getServer(), e));
        int i = Targeting.lockOn(caster.getEyePos(), caster.getRotationVec(1f),
                found.stream().map(e -> e.getBoundingBox().getCenter()).toList());
        return i < 0 ? null : found.get(i);
    }

    /** Opens the arena for this dome and moves both in. False if there is nobody to gamble with. */
    public static boolean open(ActiveDome dome, ServerPlayerEntity caster) {
        LivingEntity target = findTarget(caster, dome.radius());
        if (target == null) return false;
        MinecraftServer server = caster.getServer();
        dome.trapped().clear(); // only two people: the caster and this one enemy
        dome.trapped().add(target.getUuid());
        RuntimeWorldConfig config = new RuntimeWorldConfig()
                .setDimensionType(RegistryKey.of(RegistryKeys.DIMENSION_TYPE, ARENA_TYPE))
                .setGenerator(new VoidChunkGenerator(server))
                .setShouldTickTime(false)
                .setTimeOfDay(6000)
                .setGameRule(GameRules.DO_MOB_SPAWNING, false)
                .setGameRule(GameRules.DO_WEATHER_CYCLE, false);
        RuntimeWorldHandle handle = Fantasy.get(server).openTemporaryWorld(
                SpiritArts.id("gamble_" + dome.id().toString().substring(0, 8)), config);
        ServerWorld arena = handle.asWorld();
        arena.setChunkForced(-1, 0, true);
        arena.setChunkForced(0, 0, true);
        Arena a = new Arena(caster.getUuid(), target.getUuid(), handle);
        ARENAS.put(dome.id(), a);
        moveIn(a, arena, caster, StandoffRules.casterSpot());
        moveIn(a, arena, target, StandoffRules.targetSpot());
        String name = caster.getName().getString();
        ServerPlayNetworking.send(caster, new GambleArenaPayload(true, true, name));
        if (target instanceof ServerPlayerEntity p) ServerPlayNetworking.send(p, new GambleArenaPayload(true, false, name));
        return true;
    }

    private static void moveIn(Arena a, ServerWorld arena, Entity e, StandoffRules.Spot s) {
        a.returns.put(e.getUuid(), new Return(e.getWorld().getRegistryKey(), e.getPos(), e.getYaw(), e.getPitch(),
                e.hasNoGravity(), e instanceof MobEntity m && m.isAiDisabled()));
        Vec3d spot = new Vec3d(s.x(), StandoffRules.CENTER_Y, s.z());
        a.spots.put(e.getUuid(), spot);
        FROZEN.add(e.getUuid());
        if (e instanceof ServerPlayerEntity) e.addCommandTag(TAG);
        e.stopRiding();
        e.removeAllPassengers(); // a rider would be dragged along and stranded
        if (e instanceof ServerPlayerEntity p) dev.spiritarts.dome.DomeCasting.clear(p); // no domain finishes in here
        Entity moved = e.teleportTo(new TeleportTarget(arena, spot, Vec3d.ZERO, s.yaw(), 0f, TeleportTarget.NO_OP));
        if (moved == null) return;
        moved.setNoGravity(true);
        moved.setHeadYaw(s.yaw());
        moved.setBodyYaw(s.yaw());
        if (moved instanceof MobEntity m) m.setAiDisabled(true);
    }

    /** Holds both on their spots. False once the enemy is gone and the standoff should end. */
    public static boolean tick(ActiveDome dome) {
        Arena a = ARENAS.get(dome.id());
        if (a == null) return false;
        ServerWorld w = a.handle.asWorld();
        Entity target = w.getEntity(a.target);
        if (target == null || !target.isAlive()) return false;
        hold(a, w.getEntity(a.caster));
        hold(a, target);
        return true;
    }

    private static void hold(Arena a, @Nullable Entity e) {
        if (e == null) return;
        Vec3d spot = a.spots.get(e.getUuid());
        e.fallDistance = 0;
        if (!(e instanceof ServerPlayerEntity)) e.setVelocity(Vec3d.ZERO);
        Vec3d d = e.getPos().subtract(spot);
        if (!StandoffRules.drifted(d.x, d.y, d.z)) return;
        if (e instanceof ServerPlayerEntity p) {
            p.networkHandler.requestTeleport(spot.x, spot.y, spot.z, p.getYaw(), p.getPitch());
        } else {
            e.refreshPositionAndAngles(spot.x, spot.y, spot.z, e.getYaw(), e.getPitch());
        }
    }

    /** Ends the standoff: both go back where they stood, unfrozen, and the arena world is deleted. */
    public static void close(MinecraftServer server, UUID domeId) {
        Arena a = ARENAS.remove(domeId);
        if (a == null) return;
        ServerWorld arena = a.handle.asWorld();
        for (UUID id : List.of(a.caster, a.target)) {
            FROZEN.remove(id);
            Return r = a.returns.get(id);
            Entity e = arena.getEntity(id);
            if (e != null && e.isAlive() && r != null) {
                ServerWorld back = server.getWorld(r.world());
                if (back == null) back = server.getOverworld();
                Entity moved = e.teleportTo(new TeleportTarget(back, r.pos(), Vec3d.ZERO, r.yaw(), r.pitch(),
                        TeleportTarget.NO_OP));
                if (moved != null) {
                    moved.setNoGravity(r.noGravity());
                    moved.fallDistance = 0;
                    if (moved instanceof MobEntity m) m.setAiDisabled(r.aiDisabled());
                    moved.removeCommandTag(TAG);
                }
            }
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p != null) ServerPlayNetworking.send(p, new GambleArenaPayload(false, id.equals(a.caster), ""));
        }
        arena.setChunkForced(-1, 0, false); // forced chunks never unload, and Fantasy only deletes an unloaded world
        arena.setChunkForced(0, 0, false);
        a.handle.delete();
    }

    /** The enemy left mid-standoff: the dome it belongs to, so it can be ended without a penalty. */
    @Nullable
    public static UUID domeOfTarget(UUID player) {
        for (Map.Entry<UUID, Arena> e : ARENAS.entrySet()) if (e.getValue().target.equals(player)) return e.getKey();
        return null;
    }

    /** A player who logs in still marked as in an arena (the server stopped mid-standoff) goes to world spawn. */
    public static void onJoin(ServerPlayerEntity p) {
        if (!p.getCommandTags().contains(TAG) || FROZEN.contains(p.getUuid())) return;
        p.removeCommandTag(TAG);
        p.setNoGravity(false);
        ServerWorld world = p.getServer().getOverworld();
        BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, world.getSpawnPos());
        p.teleportTo(new TeleportTarget(world, Vec3d.ofBottomCenter(top), Vec3d.ZERO, p.getYaw(), p.getPitch(),
                TeleportTarget.NO_OP));
    }
}
