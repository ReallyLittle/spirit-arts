package dev.spiritarts.network;

import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.energy.SpiritEnergy;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import dev.spiritarts.technique.PickerManager;
import dev.spiritarts.technique.TechniqueManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class SpiritNetworking {
    private SpiritNetworking() {}

    public static void initCommon() {
        VersionCheck.initCommon();
        PayloadTypeRegistry.playS2C().register(SyncSpiritPayload.ID, SyncSpiritPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DefinitionsSyncPayload.ID, DefinitionsSyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ReinforcePayload.ID, ReinforcePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AbilityInputPayload.ID, AbilityInputPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenTechniqueScreenPayload.ID, OpenTechniqueScreenPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RollTechniquePayload.ID, RollTechniquePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RollResultPayload.ID, RollResultPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AlertPayload.ID, AlertPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DomeViewPayload.ID, DomeViewPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(GambleSpinPayload.ID, GambleSpinPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(GambleArenaPayload.ID, GambleArenaPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenDollPayload.ID, OpenDollPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(InfinityHoldersPayload.ID, InfinityHoldersPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(WheelPayload.ID, WheelPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(HintPayload.ID, HintPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(FingerSyncPayload.ID, FingerSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(BlackFlashPayload.ID, BlackFlashPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(NailStuckPayload.ID, NailStuckPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AdaptationListPayload.ID, AdaptationListPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AdaptationRequestPayload.ID, AdaptationRequestPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AdaptationRequestPayload.ID, (payload, context) ->
                dev.spiritarts.adapt.Adaptation.request(context.player(), payload.lockKey()));
        PayloadTypeRegistry.playC2S().register(DollPickPayload.ID, DollPickPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DollPickPayload.ID, (payload, context) ->
                dev.spiritarts.ability.doll.Resonance.pick(context.player(), payload.part()));

        // Fabric runs play-payload handlers on the server thread.
        ServerPlayNetworking.registerGlobalReceiver(ReinforcePayload.ID, (payload, context) ->
                SpiritEnergy.get(context.player()).setReinforceRequested(payload.active()));
        ServerPlayNetworking.registerGlobalReceiver(AbilityInputPayload.ID, (payload, context) ->
                TechniqueManager.handleInput(context.player(), payload.input()));
        ServerPlayNetworking.registerGlobalReceiver(RollTechniquePayload.ID, (payload, context) ->
                PickerManager.handleRoll(context.player()));
    }

    public static void sendDefinitions(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, DefinitionsSyncPayload.from(SpiritDefinitions.current()));
    }

    public static void broadcastDefinitions(MinecraftServer server) {
        DefinitionsSyncPayload payload = DefinitionsSyncPayload.from(SpiritDefinitions.current());
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
