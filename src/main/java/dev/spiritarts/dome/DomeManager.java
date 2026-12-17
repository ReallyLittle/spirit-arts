package dev.spiritarts.dome;

import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.registry.ModBlocks;
import dev.spiritarts.registry.ModSounds;
import dev.spiritarts.registry.ModParticles;
import net.minecraft.sound.SoundCategory;
import dev.spiritarts.technique.TechniqueManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Every dome that is up, server-wide. Opens them (trap, place the shell), keeps the wall (nobody crosses it, however
 * they move), runs the sure-hit and closes them (restore blocks, linger, Burnout).
 */
public final class DomeManager {
    private static final Map<UUID, ActiveDome> DOMES = new LinkedHashMap<>();
    /** Extra protection from the sure-hit (Simple Domain). */
    private static Predicate<LivingEntity> shielded = e -> false;
    /** Notified when a dome opens or closes (view sync). */
    static BiConsumer<MinecraftServer, ActiveDome> onChange = (s, d) -> {};

    private DomeManager() {}

    public static void setShield(Predicate<LivingEntity> shield) { shielded = shield; }

    public static List<ActiveDome> all() { return List.copyOf(DOMES.values()); }

    public static Optional<ActiveDome> activeOf(PlayerEntity player) {
        for (ActiveDome d : DOMES.values()) if (d.owner().equals(player.getUuid())) return Optional.of(d);
        return Optional.empty();
    }

    public static boolean isTrapped(LivingEntity entity) {
        for (ActiveDome d : DOMES.values()) if (d.trapped().contains(entity.getUuid())) return true;
        return false;
    }

    public static List<ActiveDome> domesAt(ServerWorld world, Vec3d pos) {
        List<ActiveDome> out = new ArrayList<>();
        for (ActiveDome d : DOMES.values()) {
            if (d.world() == world.getRegistryKey() && DomeShape.contains(d.center(), d.radius(), pos)) out.add(d);
        }
        return out;
    }

    /** Is this entity inside the dome's wall: trapped, or the caster. */
    public static boolean isInside(ActiveDome d, Entity e) {
        return d.owner().equals(e.getUuid()) || d.trapped().contains(e.getUuid());
    }

    public static boolean sureHitReaches(ActiveDome d, LivingEntity victim) {
        if (d.clashWith() != null) return false;
        if (d.owner().equals(victim.getUuid()) || !d.trapped().contains(victim.getUuid())) return false;
        if (!victim.isAlive() || d.dome().spares(d, victim)) return false;
        return !shielded.test(victim);
    }

    // ---------------- open ----------------

    /** A dome this cast would clash with: one whose sphere overlaps, or which has the caster trapped. */
    public static Optional<ActiveDome> findClashPartner(ServerPlayerEntity caster, int radius) {
        Vec3d center = caster.getPos().add(0, 1, 0);
        for (ActiveDome d : DOMES.values()) {
            if (d.world() != caster.getServerWorld().getRegistryKey() || d.nested()) continue;
            if (d.trapped().contains(caster.getUuid())
                    || ClashSetup.overlaps(d.center().distanceTo(center), d.radius(), radius)) return Optional.of(d);
        }
        return Optional.empty();
    }

    /** False when the cast would land on a clash already under way (only two domes can clash). */
    public static boolean canOpen(ServerPlayerEntity caster, int radius) {
        return findClashPartner(caster, radius)
                .map(d -> d.clashWith() == null && !dev.spiritarts.dome.gamble.Standoff.isStandoff(d.id())).orElse(true);
    }

    public static ActiveDome open(ServerPlayerEntity caster, ResolvedDome<?> dome) {
        ServerWorld world = caster.getServerWorld();
        MinecraftServer server = world.getServer();
        Vec3d center = caster.getPos().add(0, 1, 0);
        ActiveDome d = new ActiveDome(UUID.randomUUID(), caster.getUuid(), world.getRegistryKey(), center, dome);
        d.setServerWorld(world);
        int r = d.radius();
        ActiveDome partner = findClashPartner(caster, r).filter(p -> p.clashWith() == null).orElse(null);

        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, new Box(center, center).expand(r),
                e -> e != caster && e.isAlive() && DomeShape.contains(center, r, e.getPos()) && canTrap(server, e))) {
            d.trapped().add(e.getUuid());
            d.lastGood.put(e.getUuid(), e.getPos());
        }
        d.lastGood.put(caster.getUuid(), caster.getPos());

        DOMES.put(d.id(), d);
        if (partner != null) {
            // Domain clash: both sure-hits switch off and the barriers wear each other down. The newer dome lives
            // inside the older one's wall and holds only what is inside both.
            Set<UUID> inBoth = ClashSetup.nestedTrapped(d.trapped(), partner.trapped(), partner.owner());
            d.trapped().clear();
            d.trapped().addAll(inBoth);
            partner.trapped().add(caster.getUuid());
            d.setNested(true);
            d.setClashWith(partner);
            partner.setClashWith(d);
            d.setClashStrength(ClashMath.START);
            partner.setClashStrength(ClashMath.START);
        } else {
            placeShell(server, world, d);
        }
        dome.onOpen(d);
        onChange.accept(server, d);
        return d;
    }

    public static boolean canTrap(MinecraftServer server, LivingEntity e) {
        if (e instanceof ArmorStandEntity) return false;
        boolean player = e instanceof PlayerEntity;
        boolean exempt = e instanceof PlayerEntity p && (p.isCreative() || p.isSpectator());
        return TrapRules.canTrap(player, exempt, server.isPvpEnabled(), e instanceof EnderDragonEntity);
    }

    /** Saves the snapshot first, then swaps barrier blocks in and protects the terrain the shell runs through. */
    static void placeShell(MinecraftServer server, ServerWorld world, ActiveDome d) {
        BlockPos c = d.centerPos();
        List<BlockPos> shell = DomeShape.shell(d.radius(), world.getBottomY(), world.getTopY() - 1, c.getY());
        Map<BlockPos, NbtCompound> replaced = new LinkedHashMap<>();
        List<BlockPos> place = new ArrayList<>();
        for (BlockPos off : shell) {
            BlockPos pos = c.add(off);
            DomeProtection.add(world.getRegistryKey(), pos, d.id());
            BlockState state = world.getBlockState(pos);
            if (state.isOf(ModBlocks.DOME_BARRIER)) continue; // already another dome's wall
            Replacement.Action a = Replacement.decide(state.isAir(), state.isReplaceable(),
                    !state.getCollisionShape(world, pos).isEmpty(), state.hasBlockEntity());
            if (a == Replacement.Action.PLACE) {
                replaced.put(pos, NbtHelper.fromBlockState(state));
                place.add(pos);
            }
        }
        BarrierSnapshot snap = new BarrierSnapshot(d.id(), world.getRegistryKey(), replaced);
        d.setSnapshot(snap);
        SnapshotStore.get(server).put(server, snap);
        BlockState barrier = ModBlocks.DOME_BARRIER.getDefaultState();
        for (BlockPos pos : place) world.setBlockState(pos, barrier, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    // ---------------- tick ----------------

    public static void tick(MinecraftServer server) {
        for (ActiveDome d : List.copyOf(DOMES.values())) {
            if (!DOMES.containsKey(d.id())) continue;
            ServerWorld world = server.getWorld(d.world());
            ServerPlayerEntity owner = server.getPlayerManager().getPlayer(d.owner());
            if (world == null || owner == null) { close(server, d, CloseReason.CASTER_LEFT); continue; }
            if (!owner.isAlive()) { close(server, d, CloseReason.CASTER_DOWN); continue; }
            boolean away = d.dome().ownerAway(d);
            if (owner.getServerWorld() != world && !away) { close(server, d, CloseReason.CASTER_LEFT); continue; }

            d.tickAge();
            if (d.ticks() >= d.definition().maxDurationTicks()) { close(server, d, CloseReason.TIMEOUT); continue; }

            if (d.clashWith() != null) {
                ServerPlayerEntity rival = server.getPlayerManager().getPlayer(d.clashWith().owner());
                float seFraction = rival == null ? 0f : SpiritEnergy.get(rival).fraction();
                d.setClashStrength(d.clashStrength()
                        - ClashMath.wearPerTick(d.clashWith().definition().refinement(), seFraction));
                if (d.clashStrength() <= 0f) { close(server, d, CloseReason.LOST_CLASH); continue; }
            }
            if (!away) enforceWall(world, d, owner);
            for (UUID id : List.copyOf(d.trapped())) {
                if (world.getEntity(id) instanceof LivingEntity v && sureHitReaches(d, v)) {
                    d.addExposure(id);
                    d.dome().applySureHit(d, v);
                }
            }
            d.dome().tick(d);
        }
    }

    /** Nobody crosses the wall: trapped entities (and the caster) stay in, everyone else stays out. */
    static void enforceWall(ServerWorld world, ActiveDome d, ServerPlayerEntity owner) {
        if (d.nested()) return; // the older dome's wall holds both
        double r = d.radius();
        Vec3d c = d.center();
        hold(owner, d, true);
        for (UUID id : List.copyOf(d.trapped())) {
            Entity e = world.getEntity(id);
            if (e == null || !e.isAlive()) { d.trapped().remove(id); d.lastGood.remove(id); continue; }
            hold(e, d, true);
        }
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, new Box(c, c).expand(r + 2),
                e -> e.isAlive() && !wallIgnores(e) && !isInsideAny(d, e))) {
            hold(e, d, false);
        }
        // Nothing crosses the wall: arrows, potions and pearls that pass through are stopped there.
        for (ProjectileEntity p : world.getEntitiesByClass(ProjectileEntity.class, new Box(c, c).expand(r + 4),
                p -> p.isAlive())) {
            boolean was = DomeShape.contains(c, r, new Vec3d(p.prevX, p.prevY, p.prevZ));
            boolean is = DomeShape.contains(c, r, p.getPos());
            if (!WallRules.crosses(was, is)) continue;
            if (!was) {
                Entity shooter = p.getOwner() != null ? p.getOwner() : p;
                damageWall(world, BlockPos.ofFloored(p.getPos()), d, shooter, WallDamage.PROJECTILE);
            }
            p.discard();
        }
    }

    private static boolean wallIgnores(Entity e) {
        boolean objectOrBoss = e instanceof ArmorStandEntity || e instanceof EnderDragonEntity;
        return WallRules.ignores(objectOrBoss, e.isSpectator(), e instanceof PlayerEntity p && p.isCreative());
    }

    /** Inside this dome or the one it clashes with (the older wall holds both). */
    private static boolean isInsideAny(ActiveDome d, Entity e) {
        if (isInside(d, e)) return true;
        for (ActiveDome n : DOMES.values()) if (n.nested() && n.clashWith() == d && isInside(n, e)) return true;
        return false;
    }

    private static void hold(Entity e, ActiveDome d, boolean keepIn) {
        boolean in = DomeShape.contains(d.center(), d.radius(), e.getPos());
        if (in == keepIn) {
            d.lastGood.put(e.getUuid(), e.getPos());
            return;
        }
        Vec3d back = d.lastGood.get(e.getUuid());
        if (back == null || DomeShape.contains(d.center(), d.radius(), back) != keepIn) back = fallback(e, d, keepIn);
        e.requestTeleport(back.x, back.y, back.z);
        e.setVelocity(Vec3d.ZERO);
        e.velocityModified = true;
        if (!(e instanceof PlayerEntity) && !keepIn) d.lastGood.remove(e.getUuid());
    }

    /**
     * Somewhere on the right side of the wall with room to stand: just inside (or outside) the wall along the line
     * from the centre, moved up until there is space. Inside, the centre itself is the last resort; outside, the
     * spot above the dome's top.
     */
    private static Vec3d fallback(Entity e, ActiveDome d, boolean keepIn) {
        Vec3d dir = e.getPos().subtract(d.center());
        if (dir.lengthSquared() < 1e-4) dir = new Vec3d(1, 0, 0);
        double dist = keepIn ? d.radius() - 1.5 : d.radius() + 1.5;
        Vec3d start = d.center().add(dir.normalize().multiply(dist));
        java.util.function.Predicate<Vec3d> free = p -> DomeShape.contains(d.center(), d.radius(), p) == keepIn
                && e.getWorld().isSpaceEmpty(e, e.getBoundingBox().offset(p.subtract(e.getPos())));
        return WallRules.firstFree(start, new Vec3d(0, 1, 0), 2 * d.radius() + 4, free)
                .orElse(keepIn ? d.center() : d.center().add(0, d.radius() + 1.5, 0));
    }

    /** A mob that turns into another (zombie to drowned, a cured villager) stays trapped. */
    public static void onConverted(Entity before, Entity after) {
        for (ActiveDome d : DOMES.values()) if (d.trapped().remove(before.getUuid())) d.trapped().add(after.getUuid());
    }

    // ---------------- close ----------------

    public static void close(MinecraftServer server, ActiveDome d, CloseReason reason) {
        close(server, d, reason, null);
    }

    /** The caster's own dome ends because of them (they died, left or changed dimension) while we still hold them. */
    public static void closeFor(ServerPlayerEntity caster, CloseReason.Event event) {
        activeOf(caster).ifPresent(d -> close(caster.getServer(), d, CloseReason.forCasterEvent(event), caster));
    }

    private static void close(MinecraftServer server, ActiveDome d, CloseReason reason, ServerPlayerEntity known) {
        if (DOMES.remove(d.id()) == null) return;
        ServerWorld world = server.getWorld(d.world());
        d.dome().onClose(d, reason);
        DomeProtection.removeDome(d.id());
        if (world != null) DomeProtection.restore(world, d.snapshot());
        SnapshotStore.get(server).remove(d.id());
        afterClose(server, d);
        if (world != null) {
            boolean shattered = reason == CloseReason.BROKEN_FROM_OUTSIDE || reason == CloseReason.LOST_CLASH;
            world.playSound(null, d.center().x, d.center().y, d.center().z,
                    shattered ? ModSounds.DOME_SHATTER : ModSounds.DOME_CLOSE, SoundCategory.PLAYERS, 4.0f, 1.0f);
        }

        ServerPlayerEntity owner = WallRules.owner(known, () -> server.getPlayerManager().getPlayer(d.owner()));
        if (owner != null && d.dome().burnoutAfter(reason)) {
            SpiritData data = SpiritEnergy.get(owner);
            data.setBurnoutTicks(d.dome().burnoutTicks(reason, SpiritServerConfig.current().burnoutTicks()));
            dev.spiritarts.progression.Guide.hint(owner, "burnout");
            TechniqueManager.disableAllToggles(owner, false);
            SpiritEnergy.sync(owner);
        }
        onChange.accept(server, d);
    }

    /** Ends a clash: the survivor's sure-hit comes back, and if it was the newer dome it now needs its own wall. */
    static void afterClose(MinecraftServer server, ActiveDome d) {
        ActiveDome other = d.clashWith();
        if (other == null) return;
        d.setClashWith(null);
        other.setClashWith(null);
        if (other.nested() && !d.nested()) {
            other.setNested(false);
            ServerWorld world = server.getWorld(other.world());
            if (world != null) placeShell(server, world, other);
        }
    }

    /**
     * A hit on a dome's wall. Only counts from outside — a barrier is weak outside, strong inside. Returns true if
     * the position belonged to a live dome.
     */
    public static boolean damageWall(ServerWorld world, BlockPos pos, Entity attacker, float amount) {
        UUID id = DomeProtection.domeAt(world, pos);
        ActiveDome d = id == null ? null : DOMES.get(id);
        if (d == null) return false;
        return damageWall(world, pos, d, attacker, amount);
    }

    private static boolean damageWall(ServerWorld world, BlockPos pos, ActiveDome d, Entity attacker, float amount) {
        if (isInsideAny(d, attacker)) return true;
        d.setWallHp(d.wallHp() - amount);
        world.spawnParticles(ModParticles.PIXEL_SPARK_BLACK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                8, 0.3, 0.3, 0.3, 0.05);
        world.playSound(null, pos, ModSounds.WALL_CRACK, SoundCategory.BLOCKS, 1.0f, 0.8f + world.random.nextFloat() * 0.4f);
        if (d.wallHp() <= 0f) close(world.getServer(), d, CloseReason.BROKEN_FROM_OUTSIDE);
        return true;
    }

    /** A clashing caster who takes a hit loses barrier strength. */
    public static void onCasterHit(LivingEntity entity) {
        if (!(entity instanceof ServerPlayerEntity p)) return;
        activeOf(p).filter(d -> d.clashWith() != null)
                .ifPresent(d -> d.setClashStrength(d.clashStrength() - ClashMath.HIT_WEAR));
    }

    public static void closeAll(MinecraftServer server, CloseReason reason) {
        for (ActiveDome d : List.copyOf(DOMES.values())) close(server, d, reason);
    }

    @Nullable
    public static ActiveDome byId(UUID id) { return DOMES.get(id); }
}
