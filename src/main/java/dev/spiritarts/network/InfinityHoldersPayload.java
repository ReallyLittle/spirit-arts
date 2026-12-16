package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server -> client: entity ids of nearby players whose Infinity is up, so the client predicts being stopped. */
public record InfinityHoldersPayload(int[] entityIds) implements CustomPayload {
    public static final Id<InfinityHoldersPayload> ID = new Id<>(SpiritArts.id("infinity_holders"));
    public static final PacketCodec<PacketByteBuf, InfinityHoldersPayload> CODEC = PacketCodec.of(
            (p, buf) -> buf.writeIntArray(p.entityIds()), buf -> new InfinityHoldersPayload(buf.readIntArray()));

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
