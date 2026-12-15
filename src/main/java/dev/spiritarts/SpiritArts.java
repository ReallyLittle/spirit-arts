package dev.spiritarts;

import dev.spiritarts.command.SpiritCommand;
import dev.spiritarts.energy.SpiritAttachments;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.energy.SpiritTicker;
import dev.spiritarts.network.SpiritNetworking;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.effect.WorldEffectManager;
import dev.spiritarts.technique.TechniqueManager;
import dev.spiritarts.technique.Techniques;
import dev.spiritarts.technique.spatial.InfinityBarrierAbility;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common (both sides) entrypoint. */
public final class SpiritArts implements ModInitializer {
    public static final String MOD_ID = "spiritarts";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        SpiritAttachments.init();
        ModEffects.init();
        Techniques.init();
        SpiritNetworking.initCommon();
        WorldEffectManager.init();

        ServerTickEvents.END_SERVER_TICK.register(SpiritTicker::tickServer);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            TechniqueManager.rollStartingTechnique(handler.player);
            SpiritEnergy.sync(handler.player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                TechniqueManager.disableAllToggles(handler.player, false));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) TechniqueManager.disableAllToggles(player, true);
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(InfinityBarrierAbility::allowDamage);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> SpiritEnergy.sync(newPlayer));
        CommandRegistrationCallback.EVENT.register(SpiritCommand::register);

        LOGGER.info("Spirit Arts initialized");
    }
}
