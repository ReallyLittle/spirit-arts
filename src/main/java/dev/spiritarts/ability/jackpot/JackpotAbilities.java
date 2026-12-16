package dev.spiritarts.ability.jackpot;

import dev.spiritarts.dome.gamble.GlassCannon;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.dome.DomeManager;
import dev.spiritarts.dome.gamble.Fever;
import dev.spiritarts.dome.gamble.IdleDeathGamble;
import dev.spiritarts.dome.gamble.Shutters;
import dev.spiritarts.registry.ModSounds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Ability types used by the Fever Jackpot technique. */
public final class JackpotAbilities {
    private JackpotAbilities() {}

    /** Spectral train doors slam shut on the enemy you're facing. */
    public static final AbilityType<ShutterStrikeParams> SHUTTER_STRIKE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("shutter_strike"), ShutterStrikeParams.CODEC, (caster, data, a) -> {
                LivingEntity target = aim(caster, a.params().range());
                if (target == null) return false;
                Shutters.slam(caster, target, GlassCannon.abilityDamage(a.params().damage(), Fever.active(caster)), a.params().rootTicks());
                bonus(caster);
                return true;
            }, ShutterStrikeParams::placeholders));

    /** A glowing steel ball bounces between up to three enemies; every hit is a Fever stack. */
    public static final AbilityType<PachinkoRicochetParams> PACHINKO_RICOCHET = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("pachinko_ricochet"), PachinkoRicochetParams.CODEC, (caster, data, a) -> {
                PachinkoRicochetParams p = a.params();
                LivingEntity first = aim(caster, p.range());
                if (first == null) return false;
                ServerWorld world = caster.getServerWorld();
                List<LivingEntity> hit = new ArrayList<>();
                Vec3d from = caster.getEyePos();
                LivingEntity next = first;
                int max = GlassCannon.pachinkoTargets(p.maxTargets(), Fever.active(caster));
                while (next != null && hit.size() < max) {
                    Vec3d to = next.getBoundingBox().getCenter();
                    Shutters.ballTrail(world, from, to);
                    next.damage(world.getDamageSources().playerAttack(caster), GlassCannon.abilityDamage(p.damage(), Fever.active(caster)));
                    world.playSound(null, to.x, to.y, to.z, ModSounds.PACHINKO_HIT, SoundCategory.PLAYERS, 1f,
                            1f + 0.25f * hit.size());
                    hit.add(next);
                    Fever.addStack(caster.getUuid());
                    dev.spiritarts.progression.Guide.hint(caster, "fever_stack");
                    if (Fever.stacks(caster.getUuid()) >= 5) dev.spiritarts.progression.Guide.goal(caster, "fever_pitch");
                    from = to;
                    LivingEntity prev = next;
                    next = Targeting.livingAround(caster, to, p.bounceRange()).stream()
                            .filter(e -> !hit.contains(e))
                            .min(Comparator.comparingDouble(e -> e.squaredDistanceTo(prev))).orElse(null);
                }
                bonus(caster);
                return true;
            }, PachinkoRicochetParams::placeholders));

    public static void init() {}

    /** Inside your dome: a trapped enemy you're facing (lock-on). Otherwise the nearest valid enemy in a 45° cone. */
    private static LivingEntity aim(ServerPlayerEntity caster, double range) {
        List<LivingEntity> sure = Targeting.sureHitTargets(caster);
        List<LivingEntity> pool = sure.isEmpty() ? Targeting.livingAround(caster, caster.getPos(), range) : sure;
        int i = Targeting.lockOn(caster.getEyePos(), caster.getRotationVec(1f),
                pool.stream().map(e -> e.getBoundingBox().getCenter()).toList());
        if (i < 0) return null;
        LivingEntity t = pool.get(i);
        // Outside a dome only something in front of you counts.
        if (sure.isEmpty()) {
            Vec3d to = t.getBoundingBox().getCenter().subtract(caster.getEyePos()).normalize();
            if (to.dotProduct(caster.getRotationVec(1f)) < Math.cos(Math.toRadians(45))) return null;
        }
        return t;
    }

    private static void bonus(ServerPlayerEntity caster) {
        DomeManager.activeOf(caster).ifPresent(d -> IdleDeathGamble.bonusSpin(caster, IdleDeathGamble.bonusGap(d)));
    }
}
