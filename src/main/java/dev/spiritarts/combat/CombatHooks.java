package dev.spiritarts.combat;

import dev.spiritarts.energy.SpiritEnergy;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** Server-side damage pipeline hook, called after armor/enchant reductions. */
public final class CombatHooks {
    private CombatHooks() {}

    public static float modifyIncomingDamage(LivingEntity victim, DamageSource source, float amount) {
        float result = amount;

        Entity attacker = source.getAttacker();
        if (attacker instanceof ServerPlayerEntity player && source.getSource() == player
                && player instanceof SoulStrikeState state && state.spiritarts$consumeSoulStrike()) {
            result = SoulStrike.execute(player, victim, result);
        }

        if (victim instanceof ServerPlayerEntity owner) {
            result = dev.spiritarts.dome.gamble.GlassCannon.damageTaken(result, dev.spiritarts.dome.gamble.IdleDeathGamble.allIn(owner));
        }
        if (victim instanceof PlayerEntity target && SpiritEnergy.get(target).reinforcementActive()) {
            result = Reinforcement.reduceIncoming(result);
        }
        result = dev.spiritarts.adapt.Adaptation.modifyIncoming(victim, source, result);
        return result;
    }
}
