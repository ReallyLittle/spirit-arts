package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server -> every client: show an alert card. Lang keys are translated on each player's own client. */
public record AlertPayload(String name, String verbKey, String subtitleKey, long timeOfDay) implements CustomPayload {
    public static final Id<AlertPayload> ID = new Id<>(SpiritArts.id("alert"));
    public static final PacketCodec<ByteBuf, AlertPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, AlertPayload::name,
            PacketCodecs.STRING, AlertPayload::verbKey,
            PacketCodecs.STRING, AlertPayload::subtitleKey,
            PacketCodecs.VAR_LONG, AlertPayload::timeOfDay,
            AlertPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
