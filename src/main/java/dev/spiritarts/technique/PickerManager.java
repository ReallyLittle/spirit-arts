package dev.spiritarts.technique;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.network.OpenTechniqueScreenPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;

/**
 * Players who still have to choose a technique. While picking they are frozen in place, can't be hurt and can't
 * act, so the picker grants no advantage.
 */
public final class PickerManager {
    private PickerManager() {}

    private static final PickerState STATE = new PickerState();

    public static boolean isPicking(ServerPlayerEntity player) {
        return STATE.isPicking(player.getUuid());
    }

    /** Opens the picker if the player has no valid technique. */
    public static void openIfNeeded(ServerPlayerEntity player) {
        if (PickerRules.needsPicker(SpiritDefinitions.current(), TechniqueManager.techniqueOf(player))) open(player);
    }

    /** After a reload or command: stop holding a player whose technique now works (or who has nothing to pick). */
    public static void releaseIfResolved(ServerPlayerEntity player) {
        if (PickerRules.shouldRelease(SpiritDefinitions.current(), isPicking(player), TechniqueManager.techniqueOf(player))) {
            clear(player);
        }
    }

    public static void open(ServerPlayerEntity player) {
        STATE.open(player.getUuid(), player.getPos());
        SpiritEnergy.sync(player); // the client must see "no technique" before it opens the picker
        ServerPlayNetworking.send(player, new OpenTechniqueScreenPayload(true, entries(player)));
    }

    /** Spin length on the client; the character is set (and the ceremony starts) when the reel stops. */
    public static final int SPIN_TICKS = 60;
    private record Pending(Identifier technique, int at) {}
    private static final java.util.Map<java.util.UUID, Pending> PENDING = new java.util.HashMap<>();

    private static java.util.Map<String, Integer> weights(ServerPlayerEntity player) {
        dev.spiritarts.config.RollConfig cfg = dev.spiritarts.config.RollConfig.current();
        java.util.Set<String> taken = new java.util.HashSet<>(Claims.get(player.getServer()).takenExcept(player.getUuid()));
        PENDING.forEach((id, p) -> { if (!id.equals(player.getUuid())) taken.add(p.technique().toString()); });
        java.util.List<String> all = SpiritDefinitions.current().techniques().stream().map(t -> t.id().toString()).toList();
        return RollRules.weights(all, cfg.tiers(), cfg.odds(), taken, cfg.onePlayerPerCharacter());
    }

    private static java.util.List<OpenTechniqueScreenPayload.Entry> entries(ServerPlayerEntity player) {
        dev.spiritarts.config.RollConfig cfg = dev.spiritarts.config.RollConfig.current();
        java.util.Map<String, Integer> w = weights(player);
        Claims claims = Claims.get(player.getServer());
        java.util.List<OpenTechniqueScreenPayload.Entry> out = new java.util.ArrayList<>();
        for (ResolvedTechnique t : SpiritDefinitions.current().techniques()) {
            String id = t.id().toString(), holder = claims.holder(id, player.getUuid());
            out.add(new OpenTechniqueScreenPayload.Entry(id, cfg.tiers().getOrDefault(id, RollRules.DEFAULT_TIER),
                    (float) RollRules.percent(w, id), holder == null ? "" : holder));
        }
        return out;
    }

    /** The Roll button: the server picks a free character, the client spins to it, then it's set. */
    public static void handleRoll(ServerPlayerEntity player) {
        if (!isPicking(player) || PENDING.containsKey(player.getUuid())) return;
        java.util.Map<String, Integer> w = weights(player);
        if (w.isEmpty()) return;
        Identifier result = Identifier.of(RollRules.pick(w, player.getRandom().nextDouble()));
        PENDING.put(player.getUuid(), new Pending(result, player.getServer().getTicks() + SPIN_TICKS));
        ServerPlayNetworking.send(player, new dev.spiritarts.network.RollResultPayload(result));
    }

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var it = PENDING.entrySet().iterator(); it.hasNext(); ) {
                var e = it.next();
                if (server.getTicks() < e.getValue().at()) continue;
                it.remove();
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
                if (p != null) handleChoice(p, e.getValue().technique());
            }
        });
    }

    private static void handleChoice(ServerPlayerEntity player, Identifier choice) {
        SpiritDefinitions defs = SpiritDefinitions.current();
        Optional<String> error = PickerRules.validateChoice(defs, isPicking(player), choice);
        if (error.isPresent()) {
            SpiritArts.LOGGER.warn("Rejected technique choice {} from {}: {}", choice,
                    player.getName().getString(), error.get());
            if (isPicking(player)) open(player); // re-send so the client shows the picker again
            return;
        }
        ResolvedTechnique technique = defs.technique(choice);
        TechniqueManager.setTechnique(player, choice);
        if (technique.hasDrawback(dev.spiritarts.ability.doll.OffhandLock.DRAWBACK)) { // Straw Doll starts with nails
            net.minecraft.item.ItemStack nails = new net.minecraft.item.ItemStack(dev.spiritarts.registry.ModItems.NAIL, 32);
            if (!player.getInventory().insertStack(nails)) player.dropItem(nails, false);
            dev.spiritarts.energy.SpiritEnergy.get(player).setHammerOut(true); // OffhandLock puts the hammer in the off hand
        }
        clear(player);
        AwakeningCeremony.start(player, technique);
    }

    public static void clear(ServerPlayerEntity player) {
        STATE.clear(player.getUuid());
    }

    /** Keeps picking players exactly where the picker opened. */
    public static void tick(ServerPlayerEntity player) {
        Vec3d anchor = STATE.anchor(player.getUuid());
        if (anchor == null) return;
        if (player.getPos().squaredDistanceTo(anchor) > 1.0e-4) {
            player.requestTeleport(anchor.x, anchor.y, anchor.z);
        }
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0f;
    }
}
