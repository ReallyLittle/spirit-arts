package dev.spiritarts.alert;

import dev.spiritarts.network.AlertPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.Nullable;

/** Shows a black alert card at the top of every player's screen ("MOONIE AWAKENS", later "ARRIVES", "EXPANDS"). */
public final class Alerts {
    private Alerts() {}

    public static final String AWAKENS = "alert.spiritarts.awakens";

    /** @param subtitleKey lang key of the third line (e.g. the technique name), or null for none */
    public static void broadcast(ServerPlayerEntity who, String verbKey, @Nullable String subtitleKey) {
        AlertPayload payload = new AlertPayload(who.getName().getString(), verbKey,
                subtitleKey == null ? "" : subtitleKey, who.getServerWorld().getTimeOfDay());
        for (ServerPlayerEntity player : who.getServer().getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
