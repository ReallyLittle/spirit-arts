package dev.spiritarts.ability.vessel;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;
import dev.spiritarts.ability.soul.SoulAbilities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Yuji's abilities. */
public final class VesselAbilities {
    private VesselAbilities() {}

    private record Echo(ServerPlayerEntity caster, LivingEntity target, float damage, int at) {}

    private static final List<Echo> ECHOES = new ArrayList<>();

    /** A punch that lands twice: the hit now, and a second impact of cursed energy a moment later. */
    public static final AbilityType<DivergentFistParams> DIVERGENT_FIST = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("divergent_fist"), DivergentFistParams.CODEC, (caster, data, a) -> {
                DivergentFistParams p = a.params();
                LivingEntity t = SoulAbilities.touched(caster, p.range());
                if (t == null) return false;
                ServerWorld w = caster.getServerWorld();
                caster.swingHand(Hand.MAIN_HAND, true);
                t.damage(w.getDamageSources().playerAttack(caster), p.damage());
                w.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 1f, 1f);
                ECHOES.add(new Echo(caster, t, p.damage() * p.echoFraction(), caster.getServer().getTicks() + p.echoDelayTicks()));
                return true;
            }, DivergentFistParams::placeholders));

    /** A power Sukuna hasn't given you yet: the finger requirement on the ability is what refuses it. */
    public static final AbilityType<net.minecraft.util.Unit> SEALED = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("sealed"), com.mojang.serialization.MapCodec.unit(net.minecraft.util.Unit.INSTANCE),
            (caster, data, a) -> false, p -> java.util.Map.of()));

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (Iterator<Echo> it = ECHOES.iterator(); it.hasNext(); ) {
                Echo e = it.next();
                if (server.getTicks() < e.at()) continue;
                it.remove();
                LivingEntity t = e.target();
                if (!t.isAlive() || e.caster().isRemoved()) continue;
                ServerWorld w = (ServerWorld) t.getWorld();
                t.timeUntilRegen = 0; // the second impact isn't swallowed by the first hit's invulnerability
                t.damage(w.getDamageSources().indirectMagic(e.caster(), e.caster()), e.damage());
                Vec3d push = t.getPos().subtract(e.caster().getPos()).multiply(1, 0, 1);
                if (push.lengthSquared() > 1e-4) {
                    push = push.normalize().multiply(0.9);
                    t.addVelocity(push.x, 0.25, push.z);
                    t.velocityModified = true;
                }
                Vec3d c = t.getBoundingBox().getCenter();
                w.spawnParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 25, 0.4, 0.5, 0.4, 0.4);
                w.spawnParticles(ParticleTypes.SONIC_BOOM, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                w.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.5f, 1.8f);
            }
        });
    }
}
