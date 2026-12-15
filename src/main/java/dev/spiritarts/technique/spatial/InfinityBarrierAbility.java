package dev.spiritarts.technique.spatial;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.technique.ToggleAbility;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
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
public class InfinityBarrierAbility extends ToggleAbility {
    public static final Identifier ID = SpiritArts.id("spatial/infinity_barrier");
    /** Outer edge of the field, measured from the caster's center. */
    public static final double FIELD_RADIUS = 5.0;
    /** Inner radius where approaching things reach (near) zero speed. */
    public static final double CORE_RADIUS = 1.1;
    public static final double MOB_RADIUS = 3.5;
    /** SE spent to nullify a hit that still connects. */
    public static final float BLOCK_HIT_COST = 25f;

    /** Projectiles currently held by each caster -> their original no-gravity flag. */
    private static final Map<UUID, Map<ProjectileEntity, Boolean>> HELD = new HashMap<>();

    public InfinityBarrierAbility() {
        super(ID, 50f, 1.2f, 20 * 4);
    }

    @Override
    protected boolean onEnable(ServerPlayerEntity caster, SpiritData data) {
        HELD.put(caster.getUuid(), new IdentityHashMap<>());
        caster.getServerWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.9f, 1.8f);
        return true;
    }

    @Override
    public void onDisable(ServerPlayerEntity caster, SpiritData data) {
        Map<ProjectileEntity, Boolean> held = HELD.remove(caster.getUuid());
        if (held != null) held.forEach(InfinityBarrierAbility::release);
        caster.getServerWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.7f, 1.8f);
    }

    @Override
    public void onTick(ServerPlayerEntity caster, SpiritData data) {
        ServerWorld world = caster.getServerWorld();
        Vec3d center = caster.getPos().add(0, caster.getHeight() * 0.5, 0);
        Map<ProjectileEntity, Boolean> held = HELD.computeIfAbsent(caster.getUuid(), u -> new IdentityHashMap<>());

        // --- projectiles ---
        Box box = new Box(center, center).expand(FIELD_RADIUS + 4);
        for (ProjectileEntity p : world.getEntitiesByClass(ProjectileEntity.class, box, p -> p.getOwner() != caster)) {
            Vec3d toCaster = center.subtract(p.getPos());
            double d = toCaster.length();
            Vec3d v = p.getVelocity();
            boolean alreadyHeld = held.containsKey(p);
            if (!alreadyHeld) {
                boolean approaching = v.dotProduct(toCaster) > 0;
                // Check where it'll be next tick too, so fast arrows can't skip the field.
                boolean entering = d <= FIELD_RADIUS || center.distanceTo(p.getPos().add(v)) <= FIELD_RADIUS;
                if (!approaching || !entering) continue;
                held.put(p, p.hasNoGravity());
                p.setNoGravity(true);
            }
            // 1 at the edge of the field, 0 at the core: speed decays harder the closer it gets.
            double t = MathHelper.clamp((d - CORE_RADIUS) / (FIELD_RADIUS - CORE_RADIUS), 0, 1);
            Vec3d slowed = v.multiply(0.1 + 0.45 * t);
            if (center.distanceTo(p.getPos().add(slowed)) < CORE_RADIUS) slowed = Vec3d.ZERO;
            p.setVelocity(slowed);
            p.velocityModified = true;
            if (caster.age % 4 == 0) {
                world.spawnParticles(ParticleTypes.END_ROD, p.getX(), p.getY(), p.getZ(), 1, 0.05, 0.05, 0.05, 0);
            }
        }
        // Let go of anything that left the field or died.
        for (Iterator<Map.Entry<ProjectileEntity, Boolean>> it = held.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<ProjectileEntity, Boolean> e = it.next();
            ProjectileEntity p = e.getKey();
            if (p.isRemoved() || p.getWorld() != world || p.getPos().distanceTo(center) > FIELD_RADIUS + 1.5) {
                release(p, e.getValue());
                it.remove();
            }
        }

        // --- melee attackers ---
        for (LivingEntity mob : Targeting.livingAround(caster, center, MOB_RADIUS)) {
            Vec3d toCaster = center.subtract(mob.getBoundingBox().getCenter());
            double d = toCaster.length();
            if (d < 1e-3) continue;
            Vec3d dir = toCaster.normalize();
            double t = MathHelper.clamp((d - CORE_RADIUS) / (MOB_RADIUS - CORE_RADIUS), 0, 1);
            Vec3d v = mob.getVelocity();
            double inward = v.dotProduct(dir);
            if (inward > 0) v = v.subtract(dir.multiply(inward * (1.0 - t)));
            if (d < CORE_RADIUS + 0.4) v = v.subtract(dir.multiply(0.08)); // never quite touching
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
                double r = Math.sqrt(1 - y * y) * CORE_RADIUS;
                world.spawnParticles(ParticleTypes.ENCHANT, center.x + Math.cos(a) * r, center.y + y * CORE_RADIUS,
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
        if (!data.isToggleActive(ID)) return true;
        boolean blockable = source.isOf(DamageTypes.MOB_ATTACK) || source.isOf(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || source.isOf(DamageTypes.PLAYER_ATTACK) || source.isIn(DamageTypeTags.IS_PROJECTILE);
        if (!blockable || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        if (!player.isCreative()) {
            if (data.currentSe() < BLOCK_HIT_COST) return true;
            data.setCurrentSe(data.currentSe() - BLOCK_HIT_COST);
        }
        ServerWorld world = player.getServerWorld();
        world.spawnParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY() + 1, player.getZ(),
                12, 0.4, 0.5, 0.4, 0.2);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.PLAYERS, 1.0f, 1.6f);
        return false;
    }
}
