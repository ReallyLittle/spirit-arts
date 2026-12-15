package dev.spiritarts.energy;

import dev.spiritarts.combat.SimpleDomain;
import dev.spiritarts.dome.gamble.Fever;

import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.SpiritConfig;
import dev.spiritarts.combat.Reinforcement;
import dev.spiritarts.technique.PickerManager;
import dev.spiritarts.technique.TechniqueManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Server tick: SE regen, reinforcement drain, periodic client sync. */
public final class SpiritTicker {
    private SpiritTicker() {}

    public static void tickServer(MinecraftServer server) {
        boolean syncTick = server.getTicks() % SpiritConfig.SYNC_INTERVAL_TICKS == 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PickerManager.tick(player);
            tickPlayer(player);
            if (syncTick) SpiritEnergy.sync(player);
        }
    }

    private static void tickPlayer(ServerPlayerEntity player) {
        SpiritData data = SpiritEnergy.get(player);
        Fever.tick(player, data); // jackpot: SE stays full, fast healing
        boolean simpleDomain = SimpleDomain.tick(player, data);
        boolean canReinforce = !simpleDomain && data.reinforceRequested() && player.isAlive() && !player.isSpectator()
                && (player.isCreative() || data.currentSe() > 0f);

        if (canReinforce) {
            if (!player.isCreative()) {
                data.setCurrentSe(data.currentSe() - SpiritDefinitions.current().basics().reinforcement().drainPerTick());
            }
        } else if (player.isAlive() && !simpleDomain && !player.hasStatusEffect(dev.spiritarts.registry.ModEffects.EXHAUSTED)) {
            float regen = SpiritDefinitions.current().basics().energy().baseRegenPerTick();
            if (SpiritEnergy.isInTheZone(player)) regen *= SpiritDefinitions.current().basics().energy().zoneRegenMultiplier();
            data.setCurrentSe(data.currentSe() + regen);
        }

        if (data.reinforcementActive() != canReinforce) {
            data.setReinforcementActive(canReinforce);
            SpiritEnergy.sync(player);
        }
        Reinforcement.update(player, canReinforce);
        TechniqueManager.tickPlayer(player, data);
    }
}
