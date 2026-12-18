package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.packet.Packet;
import net.minecraft.server.network.ServerPlayerConfigurationTask;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/**
 * Turns away a player whose Spirit Arts version differs from the server's (or who has none), with a plain message
 * naming the version they need, instead of letting them in to hit confusing errors later. Runs while the player is
 * still connecting: the server sends its version, the client answers with its own.
 */
public final class VersionCheck {
    private VersionCheck() {}

    /** Why this client can't join, or null if it can. {@code client} is null when the client lacks the mod. */
    public static String problem(String server, String client) {
        if (client == null) return "This server needs the Spirit Arts mod, version " + server + ".";
        if (!server.equals(client)) return "This server runs Spirit Arts " + server + ", but you have " + client
                + ". Install Spirit Arts " + server + " to join.";
        return null;
    }

    public static String ownVersion() {
        return FabricLoader.getInstance().getModContainer(SpiritArts.MOD_ID)
                .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
    }

    public record VersionPayload(String version) implements CustomPayload {
        public static final Id<VersionPayload> ID = new Id<>(SpiritArts.id("version"));
        public static final PacketCodec<PacketByteBuf, VersionPayload> CODEC =
                PacketCodecs.STRING.xmap(VersionPayload::new, VersionPayload::version).cast();
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    private record Task(String version) implements ServerPlayerConfigurationTask {
        static final Key KEY = new Key(SpiritArts.id("version").toString());
        @Override public void sendPacket(Consumer<Packet<?>> sender) {
            sender.accept(ServerConfigurationNetworking.createS2CPacket(new VersionPayload(version)));
        }
        @Override public Key getKey() { return KEY; }
    }

    public static void initCommon() {
        PayloadTypeRegistry.configurationS2C().register(VersionPayload.ID, VersionPayload.CODEC);
        PayloadTypeRegistry.configurationC2S().register(VersionPayload.ID, VersionPayload.CODEC);
        String mine = ownVersion();
        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
            if (ServerConfigurationNetworking.canSend(handler, VersionPayload.ID)) handler.addTask(new Task(mine));
            else handler.disconnect(Text.literal(problem(mine, null)));
        });
        ServerConfigurationNetworking.registerGlobalReceiver(VersionPayload.ID, (payload, context) -> {
            String why = problem(mine, payload.version());
            if (why != null) context.networkHandler().disconnect(Text.literal(why));
            else context.networkHandler().completeTask(Task.KEY);
        });
    }
}
