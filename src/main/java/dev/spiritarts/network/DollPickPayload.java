package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client -> server: the body part picked on the doll (its ordinal), or -1 to cancel. */
public record DollPickPayload(int part) implements CustomPayload {
    public static final Id<DollPickPayload> ID = new Id<>(SpiritArts.id("doll_pick"));
    public static final PacketCodec<ByteBuf, DollPickPayload> CODEC =
            PacketCodecs.VAR_INT.xmap(DollPickPayload::new, DollPickPayload::part);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
