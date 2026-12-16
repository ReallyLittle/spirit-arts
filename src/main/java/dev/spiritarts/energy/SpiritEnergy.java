package dev.spiritarts.energy;

import dev.spiritarts.network.SyncSpiritPayload;
import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.dome.ActiveDome;
import dev.spiritarts.dome.DomeAccess;
import dev.spiritarts.dome.DomeCasting;
import dev.spiritarts.dome.DomeManager;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.data.TechniqueDefinition;
import dev.spiritarts.data.SpiritDefinitions;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Public API other systems (techniques, domes) use to read and spend Spirit Energy.
 */
public final class SpiritEnergy {
    private SpiritEnergy() {}

    @SuppressWarnings("UnstableApiUsage")
    public static SpiritData get(PlayerEntity player) {
        return player.getAttachedOrCreate(SpiritAttachments.SPIRIT);
    }

    /** Spends SE if the player has enough. Creative players never pay. */
    public static boolean trySpend(ServerPlayerEntity player, float amount) {
        if (player.isCreative()) return true;
        SpiritData data = get(player);
        if (data.currentSe() < amount) return false;
        data.setCurrentSe(data.currentSe() - amount);
        sync(player);
        return true;
    }

    public static void restore(ServerPlayerEntity player, float amount) {
        SpiritData data = get(player);
        data.setCurrentSe(data.currentSe() + amount);
        sync(player);
    }

    public static boolean isInTheZone(PlayerEntity player) {
        return player.hasStatusEffect(ModEffects.IN_THE_ZONE);
    }

    /** Re-reads max SE from basics.json (on join and after /reload), then syncs. */
    public static void applyBasics(ServerPlayerEntity player) {
        get(player).setMaxSe(SpiritDefinitions.current().basics().energy().maxSe());
        sync(player);
    }

    public static void sync(ServerPlayerEntity player) {
        if (player.networkHandler == null) return;
        SpiritData d = get(player);
        StatusEffectInstance zone = player.getStatusEffect(ModEffects.IN_THE_ZONE);
        int[] cooldowns = new int[TechniqueDefinition.ABILITY_COUNT];
        int activeMask = 0;
        ResolvedTechnique technique = SpiritDefinitions.current().technique(d.techniqueId());
        if (technique != null) {
            for (int i = 0; i < technique.abilities().size(); i++) {
                ResolvedAbility<?> a = technique.ability(i);
                cooldowns[i] = d.cooldown(a.id());
                if (d.isToggleActive(a.id())) activeMask |= 1 << i;
            }
        }
        var active = DomeManager.activeOf(player);
        DomeAccess.State dome = technique == null ? DomeAccess.State.LOCKED : DomeAccess.state(d.domeUnlocked(),
                d.burnoutTicks(), active.isPresent(), DomeCasting.isWindingUp(player), d.fraction(),
                technique.ultimateCostFraction());
        ServerPlayNetworking.send(player, new SyncSpiritPayload(
                d.currentSe(), d.maxSe(), d.techniqueId(), d.selectedAbility(),
                d.reinforcementActive(), zone == null ? 0 : zone.getDuration(), cooldowns, activeMask,
                (byte) dome.ordinal(), d.burnoutTicks(), SpiritServerConfig.current().burnoutTicks(),
                active.map(ActiveDome::ticksLeft).orElse(0),
                active.map(a -> a.definition().maxDurationTicks()).orElse(1),
                d.strain().strain(), d.strain().strainedTicks()));
    }
}
