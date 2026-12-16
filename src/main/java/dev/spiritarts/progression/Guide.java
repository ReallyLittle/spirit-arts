package dev.spiritarts.progression;

import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.network.HintPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

/** Learn by playing on the server: first-time hint popups and Spirit Arts goals. */
public final class Guide {
    private Guide() {}

    /** Shows a hint popup the first time only (saved per player). */
    public static void hint(ServerPlayerEntity p, String id) {
        if (!GuideRules.firstTime(SpiritEnergy.get(p).hintsSeen(), id)) return;
        if (ServerPlayNetworking.canSend(p, HintPayload.ID)) ServerPlayNetworking.send(p, new HintPayload(id));
    }

    /** Completes a goal advancement (vanilla ignores repeats). */
    public static void goal(ServerPlayerEntity p, String id) {
        ModCriteria.GOAL.trigger(p, id);
    }

    /** Counts toward a goal; completes it on reaching {@code target}. */
    public static void count(ServerPlayerEntity p, String id, int target) {
        SpiritData d = SpiritEnergy.get(p);
        if (GuideRules.bump(d.goalCounts(), id, target)) goal(p, id);
    }
}
