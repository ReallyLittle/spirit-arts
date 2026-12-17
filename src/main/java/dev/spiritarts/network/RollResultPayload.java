package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Server -> client: where the roll lands; the client spins the reel to it. */
public record RollResultPayload(Identifier technique) implements CustomPayload {
    public static final Id<RollResultPayload> ID = new Id<>(SpiritArts.id("roll_result"));
    public static final PacketCodec<ByteBuf, RollResultPayload> CODEC =
            Identifier.PACKET_CODEC.xmap(RollResultPayload::new, RollResultPayload::technique);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
