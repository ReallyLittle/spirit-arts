package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server -> client: open the Straw Doll screen for a Resonance against {@code targets}. */
public record OpenDollPayload(String targets, boolean mass) implements CustomPayload {
    public static final Id<OpenDollPayload> ID = new Id<>(SpiritArts.id("open_doll"));
    public static final PacketCodec<ByteBuf, OpenDollPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, OpenDollPayload::targets, PacketCodecs.BOOL, OpenDollPayload::mass, OpenDollPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
