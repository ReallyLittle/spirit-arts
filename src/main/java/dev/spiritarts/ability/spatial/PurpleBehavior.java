package dev.spiritarts.ability.spatial;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityBehavior;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.entity.HollowPurpleEntity;
import dev.spiritarts.entity.OrbFxEntity;
import dev.spiritarts.registry.ModEntities;
import dev.spiritarts.registry.ModSounds;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/**
 * Ability type {@code spiritarts:hollow_purple}: hold still-ish while a Blue and a Red orb converge in front of you,
 * then release a sphere of imaginary mass that erases everything in a straight line. Any hit breaks the charge.
 */
public class PurpleBehavior implements AbilityBehavior<PurpleParams> {
    private static final Identifier SLOW_ID = SpiritArts.id("purple_charge");
    private static final DustParticleEffect BLUE = new DustParticleEffect(new Vector3f(0.2f, 0.45f, 1f), 1.5f);
    private static final DustParticleEffect RED = new DustParticleEffect(new Vector3f(1f, 0.15f, 0.12f), 1.5f);
    private static final DustParticleEffect PURPLE = new DustParticleEffect(new Vector3f(0.65f, 0.2f, 1f), 2f);

    private record Charge(PurpleParams params, int total, int left, float strain, OrbFxEntity blue, OrbFxEntity red) {}

    /** Costs most of the caster's whole bar (se_fraction), so it needs a nearly full one. */
    @Override
    public float seCost(ServerPlayerEntity caster, ResolvedAbility<PurpleParams> ability) {
        return PurpleCost.of(SpiritEnergy.get(caster).maxSe(), ability.params().seFraction(), ability.definition().seCost());
    }

    private static OrbFxEntity orb(ServerWorld w, Vec3d at, int argb) {
        OrbFxEntity o = new OrbFxEntity(ModEntities.ORB_FX, w);
        o.setLook(argb, 0.5f);
        o.setPosition(at.x, at.y, at.z);
        w.spawnEntity(o);
        return o;
    }

    private static final Map<UUID, Charge> CHARGING = new HashMap<>();

    /** Strain is added on release, not at the start, so a charge begun just short of cracking still fires. */
    @Override
    public float strainGain(ServerPlayerEntity caster, ResolvedAbility<PurpleParams> ability) { return 0f; }

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<PurpleParams> ability) {
        if (CHARGING.containsKey(caster.getUuid())) return false;
        PurpleParams p = ability.params();
        ServerWorld w = caster.getServerWorld();
        Vec3d at = caster.getEyePos();
        CHARGING.put(caster.getUuid(), new Charge(p, p.chargeTicks(), p.chargeTicks(), ability.definition().strain(),
                orb(w, at, 0xFF3070FF), orb(w, at, 0xFFFF3020)));
        EntityAttributeInstance speed = caster.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(SLOW_ID)) {
            speed.addTemporaryModifier(new EntityAttributeModifier(SLOW_ID, -0.6, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        caster.getServerWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.PURPLE_CHARGE,
                SoundCategory.PLAYERS, 1.3f, 1f);
        return true;
    }

    public static void tick(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Charge>> it = CHARGING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Charge> e = it.next();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
            if (p == null || !p.isAlive() || SpiritEnergy.get(p).strained()) {
                if (p != null) unslow(p);
                dropOrbs(e.getValue());
                it.remove();
                continue;
            }
            Charge c = e.getValue();
            Vec3d look = p.getRotationVec(1f);
            Vec3d right = look.crossProduct(new Vec3d(0, 1, 0));
            right = right.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : right.normalize();
            Vec3d front = p.getEyePos().add(look.multiply(1.2)).add(0, -0.3, 0);
            // Blue (left) and Red (right) spiral in around your line of sight and slam together in front of you.
            double k = c.left() / (double) c.total();          // 1 at the start, 0 at release
            Vec3d up = right.crossProduct(look).normalize();
            double spin = (1 - k) * Math.PI * 3;
            Vec3d arm = right.multiply(Math.cos(spin)).add(up.multiply(Math.sin(spin))).multiply(2.2 * k);
            ServerWorld w = p.getServerWorld();
            Vec3d b = front.subtract(arm), r = front.add(arm);
            float size = (float) (0.45 + 0.5 * (1 - k));
            place(c.blue(), b, 0xFF3070FF, size);
            place(c.red(), r, 0xFFFF3020, size);
            w.spawnParticles(BLUE, b.x, b.y, b.z, 3, 0.15, 0.15, 0.15, 0);
            w.spawnParticles(RED, r.x, r.y, r.z, 3, 0.15, 0.15, 0.15, 0);
            if (c.left() % 8 == 0) w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_BEACON_AMBIENT, SoundCategory.PLAYERS, 1.5f, 0.5f + (float) (1 - k));
            if (c.left() <= 1) {
                unslow(p);
                it.remove();
                dropOrbs(c);
                // The collision: a white flash, a shockwave and a deep boom.
                w.spawnParticles(net.minecraft.particle.ParticleTypes.FLASH, front.x, front.y, front.z, 3, 0.2, 0.2, 0.2, 0);
                w.spawnParticles(net.minecraft.particle.ParticleTypes.SONIC_BOOM, front.x, front.y, front.z, 1, 0, 0, 0, 0);
                w.spawnParticles(PURPLE, front.x, front.y, front.z, 80, 0.6, 0.6, 0.6, 0.15);
                for (int i = 0; i < 40; i++) {
                    double a = Math.PI * 2 * i / 40;
                    Vec3d dirv = right.multiply(Math.cos(a)).add(up.multiply(Math.sin(a)));
                    w.spawnParticles(net.minecraft.particle.ParticleTypes.END_ROD, front.x, front.y, front.z, 0, dirv.x, dirv.y, dirv.z, 0.6);
                }
                HollowPurpleEntity.spawn(p, front, look, c.params());
                Strain.add(p, c.strain());
                w.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.PURPLE_FIRE, SoundCategory.PLAYERS, 3f, 1f);
                w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 2f, 0.6f);
                w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 2f, 0.5f);
            } else {
                e.setValue(new Charge(c.params(), c.total(), c.left() - 1, c.strain(), c.blue(), c.red()));
            }
        }
    }

    private static void place(OrbFxEntity o, Vec3d at, int argb, float size) {
        o.setLook(argb, size);
        o.refreshPositionAndAngles(at.x, at.y - o.getHeight() * 0.5, at.z, 0, 0);
    }

    private static void dropOrbs(Charge c) {
        c.blue().discard();
        c.red().discard();
    }

    /** AFTER_DAMAGE: any hit while charging breaks it (cost and cooldown stay spent). */
    public static void onDamaged(LivingEntity entity) {
        Charge broken = entity instanceof ServerPlayerEntity sp ? CHARGING.get(sp.getUuid()) : null;
        if (broken != null) dropOrbs(broken);
        if (entity instanceof ServerPlayerEntity p && CHARGING.remove(p.getUuid()) != null) {
            unslow(p);
            p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.PLAYERS, 1f, 0.6f);
        }
    }

    public static void forget(ServerPlayerEntity p) {
        Charge c = CHARGING.remove(p.getUuid());
        if (c != null) { unslow(p); dropOrbs(c); }
    }

    private static void unslow(ServerPlayerEntity p) {
        EntityAttributeInstance speed = p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOW_ID);
    }
}
