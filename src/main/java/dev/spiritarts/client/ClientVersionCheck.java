package dev.spiritarts.client;

import dev.spiritarts.network.VersionCheck;
import dev.spiritarts.network.VersionCheck.VersionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;

/** Answers the server's version check (see {@link VersionCheck}) with this client's Spirit Arts version. */
public final class ClientVersionCheck {
    private ClientVersionCheck() {}

    public static void register() {
        ClientConfigurationNetworking.registerGlobalReceiver(VersionPayload.ID,
                (payload, context) -> context.responseSender().sendPacket(new VersionPayload(VersionCheck.ownVersion())));
    }
}
