package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server -> client: show the first-time hint popup with this id. */
public record HintPayload(String id) implements CustomPayload {
    public static final Id<HintPayload> ID = new Id<>(SpiritArts.id("hint"));
    public static final PacketCodec<ByteBuf, HintPayload> CODEC = PacketCodecs.STRING.xmap(HintPayload::new, HintPayload::id);

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
