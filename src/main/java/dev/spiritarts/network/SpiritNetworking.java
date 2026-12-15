package dev.spiritarts.network;

import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.technique.TechniqueManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class SpiritNetworking {
    private SpiritNetworking() {}

    public static void initCommon() {
        PayloadTypeRegistry.playS2C().register(SyncSpiritPayload.ID, SyncSpiritPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ReinforcePayload.ID, ReinforcePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AbilityInputPayload.ID, AbilityInputPayload.CODEC);

        // Fabric runs play-payload handlers on the server thread.
        ServerPlayNetworking.registerGlobalReceiver(ReinforcePayload.ID, (payload, context) ->
                SpiritEnergy.get(context.player()).setReinforceRequested(payload.active()));
        ServerPlayNetworking.registerGlobalReceiver(AbilityInputPayload.ID, (payload, context) ->
                TechniqueManager.handleInput(context.player(), payload.input()));
    }
}
