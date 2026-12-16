package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client -> server: open the adaptation list (key empty), or lock this key with the Wheel Seal in hand. */
public record AdaptationRequestPayload(String lockKey) implements CustomPayload {
    public static final Id<AdaptationRequestPayload> ID = new Id<>(SpiritArts.id("adaptation_request"));
    public static final PacketCodec<ByteBuf, AdaptationRequestPayload> CODEC =
            PacketCodecs.STRING.xmap(AdaptationRequestPayload::new, AdaptationRequestPayload::lockKey);

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
