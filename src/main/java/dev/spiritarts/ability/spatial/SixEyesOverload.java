package dev.spiritarts.ability.spatial;

import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.registry.ModItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** The Six Eyes overwhelm a Spatial Manipulation user who isn't wearing a Blindfold. Effects are client-side (ClientSixEyes). */
public final class SixEyesOverload {
    private SixEyesOverload() {}

    public static boolean overwhelmed(PlayerEntity p, net.minecraft.util.Identifier technique) {
        return !p.isSpectator() && InfinityField.TECHNIQUE.equals(technique)
                && !p.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.BLINDFOLD);
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 40 != 0) return;
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                if (overwhelmed(p, SpiritEnergy.get(p).techniqueId())) dev.spiritarts.progression.Guide.hint(p, "six_eyes");
            }
        });
    }
}
