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
                // Combo: whoever Express Line just ran over is the target, even behind you, at double range.
                LivingEntity combo = ExpressLine.comboTarget(caster, a.params().range() * 2);
                LivingEntity target = combo != null ? combo : aim(caster, a.params().range());
                if (combo != null) ExpressLine.forgetCombo(caster);
                if (target == null) return false;
                Shutters.slam(caster, target, GlassCannon.abilityDamage(a.params().damage(), Fever.active(caster)), a.params().rootTicks());
                bonus(caster);
                return true;
            }, ShutterStrikeParams::placeholders));

    /** Ride a train in, clipping everyone in the way; press again within the window to snap back out. */
    public static final AbilityType<ExpressLineParams> EXPRESS_LINE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("express_line"), ExpressLineParams.CODEC, new ExpressLine(), ExpressLineParams::placeholders));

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

    static void bonus(ServerPlayerEntity caster) {
        DomeManager.activeOf(caster).ifPresent(d -> IdleDeathGamble.bonusSpin(caster, IdleDeathGamble.bonusGap(d)));
    }
}
