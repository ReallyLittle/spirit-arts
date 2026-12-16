package dev.spiritarts.ability.spatial;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.spatial.InfinityRules.Kind;
import dev.spiritarts.combat.SimpleDomain;
import dev.spiritarts.dome.ActiveDome;
import dev.spiritarts.dome.DomeManager;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.network.InfinityHoldersPayload;
import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Infinity, always on for Spatial Manipulation users. Canon physics: projectiles slow the closer they get and hang
 * frozen in mid-air just short of you; bodies can't cross the shell and slide around it; blows never land. Only
 * {@link InfinityRules} decides what gets through.
 */
public final class InfinityField {
    private InfinityField() {}

    public static final Identifier TECHNIQUE = SpiritArts.id("spatial_manipulation");
    public static final double FIELD = 5.0;
    public static final double SHELL = 1.1;
    /** Frozen projectiles are let go once the holder is this much further than the field edge. */
    private static final double RELEASE_SLACK = 1.5;
    private static final double SYNC_RANGE = 48.0;

    private record Held(boolean noGravity, Vec3d original) {}

    private static final Map<UUID, Map<ProjectileEntity, Held>> HELD = new HashMap<>();

    public static boolean active(ServerPlayerEntity p) {
        if (!p.isAlive() || p.isSpectator()) return false;
        SpiritData d = SpiritEnergy.get(p);
        if (!TECHNIQUE.equals(d.techniqueId()) || d.strained()) return false;
        return p.isCreative() || d.currentSe() > 0f;
    }

    private static Vec3d center(Entity e) { return e.getPos().add(0, e.getHeight() * 0.5, 0); }

    public static void tick(MinecraftServer server) {
        List<ServerPlayerEntity> holders = new ArrayList<>();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (active(p)) {
                holders.add(p);
                tickHolder(p);
            } else if (HELD.containsKey(p.getUuid())) {
                releaseAll(p);
            }
        }
        if (server.getTicks() % 10 == 0) syncHolders(server, holders);
    }

    private static void tickHolder(ServerPlayerEntity holder) {
        ServerWorld world = holder.getServerWorld();
        Vec3d center = center(holder);
        Map<ProjectileEntity, Held> held = HELD.computeIfAbsent(holder.getUuid(), u -> new IdentityHashMap<>());

        // --- projectiles: slow, then hang just short of the shell ---
        Box box = new Box(center, center).expand(FIELD + 4);
        for (ProjectileEntity p : world.getEntitiesByClass(ProjectileEntity.class, box, p -> p.getOwner() != holder)) {
            Held h = held.get(p);
            Vec3d v = p.getVelocity();
            double d = center.distanceTo(p.getPos());
            if (h == null) {
                if (p instanceof InfinityPiercing || pierces(p.getOwner(), holder)) continue;
                boolean approaching = v.dotProduct(center.subtract(p.getPos())) > 0;
                boolean entering = d <= FIELD || center.distanceTo(p.getPos().add(v)) <= FIELD;
                if (!approaching || !entering) continue;
                if (p.getOwner() instanceof ServerPlayerEntity shooter) {
                    dev.spiritarts.adapt.Adaptation.expose(shooter, dev.spiritarts.adapt.AdaptationRules.INFINITY);
                }
                h = new Held(p.hasNoGravity(), v);
                dev.spiritarts.progression.Guide.hint(holder, "infinity");
                dev.spiritarts.progression.Guide.count(holder, "not_one_step_closer", dev.spiritarts.progression.GuideRules.FREEZE_TARGET);
                held.put(p, h);
                p.setNoGravity(true);
            }
            double speed = h.original().length() * InfinityRules.slowFactor(d, FIELD, SHELL);
            Vec3d dir = v.lengthSquared() > 1e-8 ? v.normalize() : h.original().normalize();
            Vec3d next = dir.multiply(speed);
            if (!InfinityRules.holds(center.distanceTo(p.getPos().add(next)), SHELL + 0.15)) next = Vec3d.ZERO;
            // The holder walked into a hanging projectile: it is pushed along, never touching.
            if (d < SHELL + 0.15) {
                Vec3d out = p.getPos().subtract(center);
                out = out.lengthSquared() < 1e-6 ? new Vec3d(0, 1, 0) : out.normalize();
                Vec3d pos = center.add(out.multiply(SHELL + 0.2));
                p.setPosition(pos.x, pos.y, pos.z);
            }
            p.setVelocity(next);
            p.velocityModified = true;
            if (holder.age % 4 == 0) world.spawnParticles(ModParticles.STALLED, p.getX(), p.getY(), p.getZ(), 1, 0.05, 0.05, 0.05, 0);
        }
        for (Iterator<Map.Entry<ProjectileEntity, Held>> it = held.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<ProjectileEntity, Held> e = it.next();
            ProjectileEntity p = e.getKey();
            if (p.isRemoved() || p.getWorld() != world || p.getPos().distanceTo(center) > FIELD + RELEASE_SLACK) {
                drop(p, e.getValue());
                it.remove();
            }
        }

        // --- bodies: can't cross the shell ---
        for (LivingEntity body : world.getEntitiesByClass(LivingEntity.class, box.contract(3.5),
                e -> dev.spiritarts.combat.Targeting.isValidTarget(holder, e))) { // not allies, pets or creative players
            if (pierces(body, holder)) continue;
            if (body instanceof ServerPlayerEntity bp && body.squaredDistanceTo(holder) < (FIELD * FIELD)) {
                dev.spiritarts.adapt.Adaptation.expose(bp, dev.spiritarts.adapt.AdaptationRules.INFINITY); // held off: the wheel learns
            }
            Vec3d v = InfinityRules.bodyVelocity(holder.getPos(), body.getPos(), body.getWidth() * 0.5,
                    holder.getY(), holder.getY() + holder.getHeight(), body.getY(), body.getY() + body.getHeight(),
                    body.getVelocity(), FIELD, SHELL);
            if (!v.equals(body.getVelocity())) {
                body.setVelocity(v);
                body.velocityModified = true;
            }
        }
    }

    /** Whether this attacker gets through Infinity: Simple Domain up, or it owns a dome whose sure-hit reaches us. */
    static boolean pierces(Entity attacker, ServerPlayerEntity holder) {
        if (attacker instanceof ServerPlayerEntity sp) {
            // Mahoraga's wheel, fully adapted to Infinity, cuts straight through it.
            if (dev.spiritarts.adapt.Adaptation.adapted(sp, dev.spiritarts.adapt.AdaptationRules.INFINITY)) return true;
            if (SimpleDomain.isRaised(sp)) return true;
            for (ActiveDome d : DomeManager.all()) {
                if (d.owner().equals(sp.getUuid()) && DomeManager.sureHitReaches(d, holder)) return true;
            }
        }
        return false;
    }

    /** Fabric ALLOW_DAMAGE: blows and projectiles stop short. @return false to cancel the damage */
    public static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayerEntity holder) || !active(holder)) return true;
        Entity attacker = source.getAttacker();
        Kind kind;
        if (source.getSource() instanceof InfinityPiercing) kind = Kind.ERASE;
        else if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) kind = Kind.WORLD;
        else if (attacker instanceof ServerPlayerEntity sp && !SimpleDomain.isRaised(sp) && pierces(sp, holder)) kind = Kind.SURE_HIT;
        else if (source.isIn(DamageTypeTags.IS_PROJECTILE)) kind = Kind.PROJECTILE;
        else if (source.isOf(DamageTypes.MOB_ATTACK) || source.isOf(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || source.isOf(DamageTypes.PLAYER_ATTACK)) kind = Kind.MELEE;
        else kind = Kind.WORLD;
        boolean simple = attacker instanceof ServerPlayerEntity sp && SimpleDomain.isRaised(sp);
        SpiritData data = SpiritEnergy.get(holder);
        float se = holder.isCreative() ? Float.MAX_VALUE : data.currentSe();
        if (!InfinityRules.blocks(kind, simple, data.strained(), se, amount)) {
            if (kind == Kind.SURE_HIT && attacker instanceof ServerPlayerEntity sp
                    && dev.spiritarts.adapt.Adaptation.adapted(sp, dev.spiritarts.adapt.AdaptationRules.INFINITY)) {
                dev.spiritarts.progression.Guide.goal(sp, "pierce_the_infinite");
            }
            return true;
        }

        if (!holder.isCreative()) data.setCurrentSe(data.currentSe() - InfinityRules.stopCost(amount));
        if (attacker instanceof ServerPlayerEntity sp) {
            dev.spiritarts.adapt.Adaptation.expose(sp, dev.spiritarts.adapt.AdaptationRules.INFINITY);
        }
        Strain.add(holder, StrainRules.INFINITY_STOP);
        Entity from = source.getSource() != null ? source.getSource() : attacker;
        Vec3d c = center(holder);
        Vec3d at = from == null ? c : c.add(center(from).subtract(c).normalize().multiply(SHELL));
        ServerWorld world = holder.getServerWorld();
        world.spawnParticles(ModParticles.RIPPLE, at.x, at.y, at.z, 6, 0.15, 0.15, 0.15, 0);
        world.playSound(null, at.x, at.y, at.z, ModSounds.INFINITY_THUD, SoundCategory.PLAYERS, 1f, 1f);
        return false;
    }

    /** Projectiles this holder has frozen, with the velocity each arrived with (for Red to fling back). */
    public static Map<ProjectileEntity, Vec3d> frozen(ServerPlayerEntity holder) {
        Map<ProjectileEntity, Vec3d> out = new IdentityHashMap<>();
        Map<ProjectileEntity, Held> held = HELD.get(holder.getUuid());
        if (held != null) held.forEach((p, h) -> { if (!p.isRemoved()) out.put(p, h.original()); });
        return out;
    }

    /** Forget a projectile without dropping it (Red took it over). */
    public static void forget(ServerPlayerEntity holder, ProjectileEntity p) {
        Map<ProjectileEntity, Held> held = HELD.get(holder.getUuid());
        if (held != null) {
            Held h = held.remove(p);
            if (h != null) p.setNoGravity(h.noGravity());
        }
    }

    /** Infinity dropped (Strained, dead, logged out, technique changed): everything hanging falls. */
    public static void releaseAll(ServerPlayerEntity holder) {
        Map<ProjectileEntity, Held> held = HELD.remove(holder.getUuid());
        if (held != null) held.forEach(InfinityField::drop);
    }

    private static void drop(ProjectileEntity p, Held h) {
        if (p.isRemoved()) return;
        p.setNoGravity(h.noGravity());
        if (p.getVelocity().lengthSquared() < 1e-4) p.setVelocity(0, -0.05, 0);
        p.velocityModified = true;
    }

    private static void syncHolders(MinecraftServer server, List<ServerPlayerEntity> holders) {
        for (ServerPlayerEntity viewer : server.getPlayerManager().getPlayerList()) {
            List<Integer> ids = new ArrayList<>();
            for (ServerPlayerEntity h : holders) {
                if (h != viewer && h.getWorld() == viewer.getWorld() && h.squaredDistanceTo(viewer) < SYNC_RANGE * SYNC_RANGE) {
                    ids.add(h.getId());
                }
            }
            if (!ids.isEmpty() || ClientNeedsClear.contains(viewer.getUuid())) {
                ServerPlayNetworking.send(viewer, new InfinityHoldersPayload(ids.stream().mapToInt(Integer::intValue).toArray()));
                if (ids.isEmpty()) ClientNeedsClear.remove(viewer.getUuid()); else ClientNeedsClear.add(viewer.getUuid());
            }
        }
    }

    /** Viewers whose client was last told about at least one holder (so they get one empty update when it ends). */
    private static final java.util.Set<UUID> ClientNeedsClear = new java.util.HashSet<>();
}
