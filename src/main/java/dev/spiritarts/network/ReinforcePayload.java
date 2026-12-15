package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client -> server: reinforcement key pressed / released. */
public record ReinforcePayload(boolean active) implements CustomPayload {
    public static final Id<ReinforcePayload> ID = new Id<>(SpiritArts.id("reinforce"));
    public static final PacketCodec<ByteBuf, ReinforcePayload> CODEC =
            PacketCodecs.BOOL.xmap(ReinforcePayload::new, ReinforcePayload::active);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
