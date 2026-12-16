package dev.spiritarts.ability.spatial;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityBehavior;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.entity.HollowPurpleEntity;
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

    private record Charge(PurpleParams params, int total, int left, float strain) {}

    private static final Map<UUID, Charge> CHARGING = new HashMap<>();

    /** Strain is added on release, not at the start, so a charge begun just short of cracking still fires. */
    @Override
    public float strainGain(ServerPlayerEntity caster, ResolvedAbility<PurpleParams> ability) { return 0f; }

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<PurpleParams> ability) {
        if (CHARGING.containsKey(caster.getUuid())) return false;
        PurpleParams p = ability.params();
        CHARGING.put(caster.getUuid(), new Charge(p, p.chargeTicks(), p.chargeTicks(), ability.definition().strain()));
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
                it.remove();
                continue;
            }
            Charge c = e.getValue();
            Vec3d look = p.getRotationVec(1f);
            Vec3d right = look.crossProduct(new Vec3d(0, 1, 0));
            right = right.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : right.normalize();
            Vec3d front = p.getEyePos().add(look.multiply(1.2)).add(0, -0.3, 0);
            double spread = 0.9 * c.left() / (double) c.total();
            ServerWorld w = p.getServerWorld();
            Vec3d b = front.add(right.multiply(-spread)), r = front.add(right.multiply(spread));
            w.spawnParticles(BLUE, b.x, b.y, b.z, 4, 0.08, 0.08, 0.08, 0);
            w.spawnParticles(RED, r.x, r.y, r.z, 4, 0.08, 0.08, 0.08, 0);
            if (c.left() <= 1) {
                unslow(p);
                it.remove();
                w.spawnParticles(PURPLE, front.x, front.y, front.z, 40, 0.3, 0.3, 0.3, 0.05);
                HollowPurpleEntity.spawn(p, front, look, c.params());
                Strain.add(p, c.strain());
                w.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.PURPLE_FIRE, SoundCategory.PLAYERS, 2f, 1f);
            } else {
                e.setValue(new Charge(c.params(), c.total(), c.left() - 1, c.strain()));
            }
        }
    }

    /** AFTER_DAMAGE: any hit while charging breaks it (cost and cooldown stay spent). */
    public static void onDamaged(LivingEntity entity) {
        if (entity instanceof ServerPlayerEntity p && CHARGING.remove(p.getUuid()) != null) {
            unslow(p);
            p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.PLAYERS, 1f, 0.6f);
        }
    }

    public static void forget(ServerPlayerEntity p) {
        if (CHARGING.remove(p.getUuid()) != null) unslow(p);
    }

    private static void unslow(ServerPlayerEntity p) {
        EntityAttributeInstance speed = p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOW_ID);
    }
}
