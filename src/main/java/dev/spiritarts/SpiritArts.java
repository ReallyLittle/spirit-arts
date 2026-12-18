package dev.spiritarts;

import dev.spiritarts.ability.spatial.InfinityField;
import dev.spiritarts.ability.spatial.SpatialAbilities;
import dev.spiritarts.command.SpiritCommand;
import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.data.SpiritDataLoader;
import dev.spiritarts.effect.WorldEffectManager;
import dev.spiritarts.energy.SpiritAttachments;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.energy.SpiritTicker;
import dev.spiritarts.network.SpiritNetworking;
import dev.spiritarts.progression.ModCriteria;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.registry.ModEntities;
import dev.spiritarts.registry.ModBlocks;
import dev.spiritarts.dome.DomeProtection;
import dev.spiritarts.dome.DomeManager;
import dev.spiritarts.dome.CloseReason;
import dev.spiritarts.dome.DomeCasting;
import dev.spiritarts.dome.gamble.Fever;
import dev.spiritarts.dome.gamble.TrainStrikes;
import dev.spiritarts.dome.gamble.GambleFx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import dev.spiritarts.dome.gamble.IdleDeathGamble;
import dev.spiritarts.ability.jackpot.JackpotAbilities;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import dev.spiritarts.combat.SimpleDomain;
import dev.spiritarts.dome.DomeViews;
import dev.spiritarts.dome.WallDamage;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.world.ServerWorld;
import dev.spiritarts.dome.sensory.SensoryVoid;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.registry.ModSounds;
import dev.spiritarts.technique.PickerManager;
import dev.spiritarts.technique.TechniqueManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.resource.ResourceType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common (both sides) entrypoint. */
public final class SpiritArts implements ModInitializer {
    public static final String MOD_ID = "spiritarts";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    /** Reads the server's config files; called at start-up and by /reload and /spirit reload. */
    public static void loadConfigs() {
        SpiritServerConfig.load(FabricLoader.getInstance().getConfigDir().resolve("spiritarts.json"));
        dev.spiritarts.config.RollConfig.load(FabricLoader.getInstance().getConfigDir().resolve("spiritarts-roll.json"));
    }

    @Override
    public void onInitialize() {
        SpiritAttachments.init();
        ModEffects.init();
        dev.spiritarts.registry.ModComponents.init();
        dev.spiritarts.registry.ModItems.init();
        ModSounds.init();
        ModParticles.init();
        ModCriteria.init();
        ModEntities.init();
        ModBlocks.init();
        SensoryVoid.init();
        IdleDeathGamble.init();
        dev.spiritarts.dome.gamble.Standoff.init();
        JackpotAbilities.init();
        dev.spiritarts.ability.doll.DollAbilities.init();
        dev.spiritarts.ability.soul.SoulAbilities.init();
        dev.spiritarts.ability.soul.Allies.init();
        dev.spiritarts.ability.soul.SelfTransfiguration.init();
        dev.spiritarts.ability.soul.VillagerFear.init();
        dev.spiritarts.ability.spatial.SixEyesOverload.init();
        dev.spiritarts.ability.vessel.Fingers.init();
        dev.spiritarts.ability.vessel.FingerTracker.init();
        dev.spiritarts.ability.vessel.FingerSources.init();
        dev.spiritarts.ability.vessel.VesselAbilities.init();
        dev.spiritarts.ability.vessel.VesselBody.init();
        dev.spiritarts.dome.soul.SelfEmbodiment.init();
        // Jackpot: only one hit of at least your max health can kill you.
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !Fever.savesFromDeath(entity, amount));
        SimpleDomain.init();
        SpatialAbilities.init();
        dev.spiritarts.ability.wheel.WheelAbilities.init();
        SpiritNetworking.initCommon();
        WorldEffectManager.init();
        ResourceManagerHelper.get(ResourceType.SERVER_DATA).registerReloadListener(new SpiritDataLoader());

        ServerLifecycleEvents.SERVER_STARTING.register(server -> loadConfigs());
        PickerManager.init();
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            loadConfigs();   // vanilla /reload also re-reads the config files
            SpiritNetworking.broadcastDefinitions(server);
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                SpiritEnergy.applyBasics(player);
                // A reload can remove a technique (pick again) or fix a broken one (stop holding them).
                if (PickerManager.isPicking(player)) PickerManager.releaseIfResolved(player);
                else PickerManager.openIfNeeded(player);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(SpiritTicker::tickServer);
        // A dome's replaced blocks come back even if the game stopped or crashed with the dome up.
        ServerLifecycleEvents.SERVER_STARTED.register(DomeProtection::restoreAll);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            TrainStrikes.clearAll();
            dev.spiritarts.dome.gamble.ShutterDoors.clearAll();
            GambleFx.clearAll();
            DomeManager.closeAll(server, CloseReason.SERVER_STOP);
            DomeProtection.restoreAll(server);
        });
        ServerTickEvents.END_SERVER_TICK.register(InfinityField::tick);
        ServerTickEvents.END_SERVER_TICK.register(dev.spiritarts.combat.BlackFlash::tick);
        ServerTickEvents.END_SERVER_TICK.register(dev.spiritarts.adapt.Adaptation::tick);
        ServerTickEvents.END_SERVER_TICK.register(dev.spiritarts.ability.spatial.PurpleBehavior::tick);
        ServerTickEvents.END_SERVER_TICK.register(DomeManager::tick);
        ServerTickEvents.END_SERVER_TICK.register(DomeCasting::tick);
        ServerTickEvents.END_SERVER_TICK.register(DomeViews::tick);
        ServerTickEvents.END_SERVER_TICK.register(TrainStrikes::tick);
        ServerTickEvents.END_SERVER_TICK.register(dev.spiritarts.ability.doll.Resonance::tick);
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerManager().getPlayerList()
                .forEach(dev.spiritarts.ability.doll.OffhandLock::tick));
        ServerTickEvents.END_SERVER_TICK.register(GambleFx::tick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            TrainStrikes.cleanUp(entity);
            GambleFx.cleanUp(entity);
            dev.spiritarts.ability.doll.OffhandLock.cleanUp(entity);
        });
        ServerLivingEntityEvents.MOB_CONVERSION.register((before, after, keep) -> DomeManager.onConverted(before, after));
        DomeViews.init();
        // Punching a dome's wall from outside wears it down (with the attack cooldown, like hitting a mob).
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (!(world instanceof ServerWorld sw) || !DomeProtection.isProtected(world, pos)) return ActionResult.PASS;
            float dmg = (float) player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE)
                    * player.getAttackCooldownProgress(0.5f);
            player.resetLastAttackedTicks();
            DomeManager.damageWall(sw, pos, player, WallDamage.amount(false, dmg));
            return ActionResult.SUCCESS;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (taken > 0f) {
                DomeCasting.onDamaged(entity);
                DomeManager.onCasterHit(entity);
            }
        });
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> !DomeProtection.isProtected(world, pos));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            SpiritNetworking.sendDefinitions(handler.player);
            dev.spiritarts.ability.vessel.Fingers.sync(handler.player);
            SpiritEnergy.applyBasics(handler.player);
            var held = dev.spiritarts.technique.TechniqueManager.techniqueOf(handler.player);
            if (held != null) dev.spiritarts.technique.Claims.get(server).set(handler.player.getUuid(),
                    handler.player.getGameProfile().getName(), held.id().toString()); // characters from before the Roll
            PickerManager.openIfNeeded(handler.player);
            dev.spiritarts.dome.gamble.Standoff.onJoin(handler.player);
            dev.spiritarts.ability.soul.SelfTransfiguration.reset(handler.player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            dev.spiritarts.ability.doll.Resonance.forget(handler.player.getUuid());
            InfinityField.releaseAll(handler.player);
            dev.spiritarts.adapt.Adaptation.forget(handler.player);
            dev.spiritarts.ability.spatial.PurpleBehavior.forget(handler.player);
            java.util.UUID standoff = dev.spiritarts.dome.gamble.Standoff.domeOfTarget(handler.player.getUuid());
            if (standoff != null && DomeManager.byId(standoff) != null) DomeManager.close(server, DomeManager.byId(standoff), CloseReason.OPPONENT_GONE);
            DomeManager.closeFor(handler.player, CloseReason.Event.DISCONNECTED); // Burnout is kept for when they return
            TechniqueManager.disableAllToggles(handler.player, false);
            PickerManager.clear(handler.player);
            SimpleDomain.clear(handler.player);
            Fever.forget(handler.player.getUuid());
            DomeCasting.clear(handler.player);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            SpiritEnergy.sync(newPlayer);
            PickerManager.openIfNeeded(newPlayer);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) {
                TechniqueManager.disableAllToggles(player, true);
                InfinityField.releaseAll(player);
                dev.spiritarts.adapt.Adaptation.onDeath(player);
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register(dev.spiritarts.adapt.Adaptation::allowDamage);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(InfinityField::allowDamage);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(dev.spiritarts.ability.spatial.AttractBehavior::allowFall);
        registerPickerLocks();

        CommandRegistrationCallback.EVENT.register(SpiritCommand::register);
        LOGGER.info("Spirit Arts initialized");
    }

    /** A player choosing their technique can't be hurt and can't act. */
    private static void registerPickerLocks() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayerEntity player && PickerManager.isPicking(player)));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            dev.spiritarts.ability.doll.Resonance.onDamaged(entity);
            dev.spiritarts.ability.spatial.PurpleBehavior.onDamaged(entity);
            dev.spiritarts.adapt.Adaptation.afterDamage(entity, source, taken);
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> lock(player));
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> lock(player));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> lock(player));
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> lock(player));
        UseItemCallback.EVENT.register((player, world, hand) -> lock(player) == ActionResult.FAIL
                ? TypedActionResult.fail(player.getStackInHand(hand))
                : TypedActionResult.pass(player.getStackInHand(hand)));
    }

    private static ActionResult lock(PlayerEntity player) {
        if (player.hasStatusEffect(ModEffects.OVERLOADED)) return ActionResult.FAIL; // Sensory Void: can't act
        if (player.hasStatusEffect(ModEffects.DISARMED)) return ActionResult.FAIL; // Straw Doll: nail in the arm
        return player instanceof ServerPlayerEntity sp && PickerManager.isPicking(sp) ? ActionResult.FAIL : ActionResult.PASS;
    }
}
