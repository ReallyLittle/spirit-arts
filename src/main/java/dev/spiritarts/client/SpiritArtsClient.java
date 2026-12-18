package dev.spiritarts.client;

import dev.spiritarts.client.particle.ModParticleFactories;
import dev.spiritarts.client.render.GravityOrbModel;
import dev.spiritarts.client.render.GravityOrbRenderer;
import dev.spiritarts.registry.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import dev.spiritarts.network.AlertPayload;
import dev.spiritarts.network.DefinitionsSyncPayload;
import dev.spiritarts.network.OpenTechniqueScreenPayload;
import dev.spiritarts.network.SyncSpiritPayload;
import dev.spiritarts.network.DomeViewPayload;
import dev.spiritarts.network.GambleSpinPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import dev.spiritarts.client.render.DomeRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public final class SpiritArtsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientVersionCheck.register();
        ClientSettings.load();
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("spiritsettings").executes(ctx -> {
                    var mc = ctx.getSource().getClient();
                    mc.send(() -> mc.setScreen(new dev.spiritarts.client.screen.SettingsScreen(null)));
                    return 1;
                })));
        SpiritKeybinds.register();
        ModParticleFactories.register();
        EntityModelLayerRegistry.registerModelLayer(GravityOrbModel.LAYER, GravityOrbModel::getTexturedModelData);
        EntityRendererRegistry.register(ModEntities.GRAVITY_ORB, GravityOrbRenderer::new);
        EntityRendererRegistry.register(ModEntities.TRANSFIGURED_HUMAN, dev.spiritarts.client.render.TransfiguredHumanRenderer::new);
        EntityRendererRegistry.register(ModEntities.RED_SHOT, ctx -> new dev.spiritarts.client.render.TintedOrbRenderer<>(ctx, 0xFFFF3020, 0.8f));
        EntityRendererRegistry.register(ModEntities.HOLLOW_PURPLE, dev.spiritarts.client.render.HollowPurpleRenderer::new);
        EntityRendererRegistry.register(ModEntities.FINGER_BEARER, dev.spiritarts.client.render.FingerBearerRenderer::new);
        EntityRendererRegistry.register(ModEntities.FLAME_ARROW, net.minecraft.client.render.entity.EmptyEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.ORB_FX, dev.spiritarts.client.render.OrbFxRenderer::new);
        EntityRendererRegistry.register(ModEntities.NAIL, dev.spiritarts.client.render.NailRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.NailStuckPayload.ID, (payload, context) -> ClientNails.accept(payload));
        WorldRenderEvents.AFTER_ENTITIES.register(ClientNails::render);
        // The 3D doll shows a nail through its chest while someone is pinned to it.
        net.minecraft.client.item.ModelPredicateProviderRegistry.register(dev.spiritarts.registry.ModItems.STRAW_DOLL,
                dev.spiritarts.SpiritArts.id("pinned"), (stack, world, entity, seed) ->
                        stack.contains(dev.spiritarts.registry.ModComponents.PINNED) ? 1f : 0f);

        ClientPlayNetworking.registerGlobalReceiver(SyncSpiritPayload.ID,
                (payload, context) -> ClientSpiritState.apply(payload));
        ClientPlayNetworking.registerGlobalReceiver(DefinitionsSyncPayload.ID,
                (payload, context) -> ClientDefinitions.apply(payload));
        ClientPlayNetworking.registerGlobalReceiver(OpenTechniqueScreenPayload.ID,
                (payload, context) -> TechniqueScreens.onOpen(context.client(), payload));
        ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.RollResultPayload.ID,
                (payload, context) -> ClientRoll.result = payload.technique());
        RollMascot.writeHelp();
        ClientPlayNetworking.registerGlobalReceiver(AlertPayload.ID, (payload, context) -> AlertOverlay.receive(payload));
        ClientPlayNetworking.registerGlobalReceiver(DomeViewPayload.ID, (payload, context) -> ClientDomes.apply(payload));
        ClientPlayNetworking.registerGlobalReceiver(GambleSpinPayload.ID, (payload, context) -> ClientGamble.receive(payload));
        ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.GambleArenaPayload.ID, (payload, context) -> ClientStandoff.receive(payload));
        ClientTickEvents.END_CLIENT_TICK.register(ClientStandoff::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(ClientStandoff::render);
        WorldRenderEvents.AFTER_ENTITIES.register(ClientHands::render);
        ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.FingerSyncPayload.ID, (payload, context) -> ClientFingers.update(payload));
        ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.HintPayload.ID, (payload, context) -> HintToasts.show(context.client(), payload));
        ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.WheelPayload.ID, (payload, context) -> ClientWheels.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.AdaptationListPayload.ID, (payload, context) ->
                context.client().setScreen(new dev.spiritarts.client.screen.AdaptationScreen(payload)));
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof net.minecraft.client.render.entity.PlayerEntityRenderer pr) {
                helper.register(new dev.spiritarts.client.render.WheelFeatureRenderer(pr, ctx.getItemRenderer()));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.InfinityHoldersPayload.ID, (payload, context) ->
                ClientInfinity.set(payload.entityIds()));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(ClientInfinity::tick);
        ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.OpenDollPayload.ID, (payload, context) ->
                context.client().setScreen(new dev.spiritarts.client.screen.DollScreen(payload.targets(), payload.mass())));
        ClientTickEvents.END_CLIENT_TICK.register(ClientGamble::tick);
        ClientTickEvents.END_CLIENT_TICK.register(ClientBlackFlash::tick);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(dev.spiritarts.network.BlackFlashPayload.ID,
                (payload, context) -> ClientBlackFlash.onPayload(context.client(), payload));
        WorldRenderEvents.AFTER_ENTITIES.register(DomeRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(SpiritKeybinds::tick);
        ClientTickEvents.END_CLIENT_TICK.register(TechniqueScreens::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientSpiritState.reset();
            ClientDefinitions.reset();
            SpiritKeybinds.reset();
            TechniqueScreens.reset();
            AlertOverlay.reset();
            ClientDomes.reset();
            ClientGamble.reset();
            ClientStandoff.reset();
        });
        HudRenderCallback.EVENT.register(SpiritHud::render);
        HudRenderCallback.EVENT.register(ClientBlackFlash::renderHud);
        HudRenderCallback.EVENT.register(ClientSixEyes::renderHud);
        ClientTickEvents.END_CLIENT_TICK.register(ClientSixEyes::tick);
        HudRenderCallback.EVENT.register(ClientDomes::renderHud);
        HudRenderCallback.EVENT.register(ClientGamble::renderHud);
        HudRenderCallback.EVENT.register(AlertOverlay::render);
    }
}
