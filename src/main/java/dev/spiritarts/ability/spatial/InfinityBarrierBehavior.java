package dev.spiritarts.ability.spatial;

import dev.spiritarts.registry.ModSounds;
import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.ability.ToggleBehavior;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.data.SpiritDefinitions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Ability 3 (toggle): a distortion field. Anything approaching the caster is slowed more and more
 * the closer it gets, so projectiles stall in mid-air and attackers crawl to a stop just short of
 * contact. Any melee/projectile hit that still lands is nullified for a small SE cost per hit.
 */
public class InfinityBarrierBehavior implements ToggleBehavior<InfinityBarrierParams> {
    /** Projectiles currently held by each caster -> their original no-gravity flag. */
    private static final Map<UUID, Map<ProjectileEntity, Boolean>> HELD = new HashMap<>();

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<InfinityBarrierParams> ability) {
        HELD.put(caster.getUuid(), new IdentityHashMap<>());
        caster.getServerWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                ModSounds.BARRIER_ON, SoundCategory.PLAYERS, 0.9f, 1f);
        return true;
    }

    @Override
    public void onDisable(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<InfinityBarrierParams> ability) {
        Map<ProjectileEntity, Boolean> held = HELD.remove(caster.getUuid());
        if (held != null) held.forEach(InfinityBarrierBehavior::release);
        caster.getServerWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                ModSounds.BARRIER_OFF, SoundCategory.PLAYERS, 0.7f, 1f);
    }

    @Override
    public void onTick(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<InfinityBarrierParams> ability) {
        InfinityBarrierParams cfg = ability.params();
        ServerWorld world = caster.getServerWorld();
        Vec3d center = caster.getPos().add(0, caster.getHeight() * 0.5, 0);
        Map<ProjectileEntity, Boolean> held = HELD.computeIfAbsent(caster.getUuid(), u -> new IdentityHashMap<>());

        // --- projectiles ---
        Box box = new Box(center, center).expand(cfg.fieldRadius() + 4);
        for (ProjectileEntity p : world.getEntitiesByClass(ProjectileEntity.class, box, p -> p.getOwner() != caster)) {
            Vec3d toCaster = center.subtract(p.getPos());
            double d = toCaster.length();
            Vec3d v = p.getVelocity();
            boolean alreadyHeld = held.containsKey(p);
            if (!alreadyHeld) {
                boolean approaching = v.dotProduct(toCaster) > 0;
                // Check where it'll be next tick too, so fast arrows can't skip the field.
                boolean entering = d <= cfg.fieldRadius() || center.distanceTo(p.getPos().add(v)) <= cfg.fieldRadius();
                if (!approaching || !entering) continue;
                held.put(p, p.hasNoGravity());
                p.setNoGravity(true);
            }
            // 1 at the edge of the field, 0 at the core: speed decays harder the closer it gets.
            double t = MathHelper.clamp((d - cfg.coreRadius()) / (cfg.fieldRadius() - cfg.coreRadius()), 0, 1);
            Vec3d slowed = v.multiply(0.1 + 0.45 * t);
            if (center.distanceTo(p.getPos().add(slowed)) < cfg.coreRadius()) slowed = Vec3d.ZERO;
            p.setVelocity(slowed);
            p.velocityModified = true;
            if (caster.age % 4 == 0) {
                world.spawnParticles(ModParticles.STALLED, p.getX(), p.getY(), p.getZ(), 1, 0.05, 0.05, 0.05, 0);
            }
        }
        // Let go of anything that left the field or died.
        for (Iterator<Map.Entry<ProjectileEntity, Boolean>> it = held.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<ProjectileEntity, Boolean> e = it.next();
            ProjectileEntity p = e.getKey();
            if (p.isRemoved() || p.getWorld() != world || p.getPos().distanceTo(center) > cfg.fieldRadius() + 1.5) {
                release(p, e.getValue());
                it.remove();
            }
        }

        // --- melee attackers ---
        for (LivingEntity mob : Targeting.livingAround(caster, center, cfg.mobRadius())) {
            Vec3d toCaster = center.subtract(mob.getBoundingBox().getCenter());
            double d = toCaster.length();
            if (d < 1e-3) continue;
            Vec3d dir = toCaster.normalize();
            double t = MathHelper.clamp((d - cfg.coreRadius()) / (cfg.mobRadius() - cfg.coreRadius()), 0, 1);
            Vec3d v = mob.getVelocity();
            double inward = v.dotProduct(dir);
            if (inward > 0) v = v.subtract(dir.multiply(inward * (1.0 - t)));
            if (d < cfg.coreRadius() + 0.4) v = v.subtract(dir.multiply(0.08)); // never quite touching
            mob.setVelocity(v);
            mob.velocityModified = true;
            int amp = (int) Math.round((1.0 - t) * 5);
            if (amp > 0) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 5, amp - 1, false, false, false));
            }
        }

        if (caster.age % 5 == 0) {
            for (int i = 0; i < 6; i++) {
                double a = world.getRandom().nextDouble() * Math.PI * 2;
                double y = world.getRandom().nextDouble() * 2 - 1;
                double r = Math.sqrt(1 - y * y) * cfg.coreRadius();
                world.spawnParticles(ModParticles.BARRIER_LATTICE, center.x + Math.cos(a) * r, center.y + y * cfg.coreRadius(),
                        center.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }
    }

    private static void release(ProjectileEntity p, boolean originalNoGravity) {
        if (p.isRemoved()) return;
        p.setNoGravity(originalNoGravity);
        if (p.getVelocity().lengthSquared() < 1e-4) p.setVelocity(0, -0.05, 0); // drop out of the air
        p.velocityModified = true;
    }

    /**
     * Fabric ALLOW_DAMAGE hook: nullify melee and projectile hits while the barrier is up.
     * @return false to cancel the damage
     */
    public static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayerEntity player)) return true;
        SpiritData data = SpiritEnergy.get(player);
        InfinityBarrierParams p = activeBarrier(data);
        if (p == null) return true;
        boolean blockable = source.isOf(DamageTypes.MOB_ATTACK) || source.isOf(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || source.isOf(DamageTypes.PLAYER_ATTACK) || source.isIn(DamageTypeTags.IS_PROJECTILE);
        if (!blockable || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        if (!player.isCreative()) {
            if (data.currentSe() < p.blockHitCost()) return true;
            data.setCurrentSe(data.currentSe() - p.blockHitCost());
        }
        ServerWorld world = player.getServerWorld();
        world.spawnParticles(ModParticles.RIPPLE, player.getX(), player.getY() + 1, player.getZ(),
                4, 0.35, 0.45, 0.35, 0);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BARRIER_BLOCK,
                SoundCategory.PLAYERS, 1.0f, 1f);
        return false;
    }

    /** Params of the player's currently active Infinity Barrier, or null if none is up. */
    private static InfinityBarrierParams activeBarrier(SpiritData data) {
        if (data.activeToggles().isEmpty()) return null;
        ResolvedTechnique technique = SpiritDefinitions.current().technique(data.techniqueId());
        if (technique == null) return null;
        for (ResolvedAbility<?> a : technique.abilities()) {
            if (a.params() instanceof InfinityBarrierParams params && data.isToggleActive(a.id())) return params;
        }
        return null;
    }
}
