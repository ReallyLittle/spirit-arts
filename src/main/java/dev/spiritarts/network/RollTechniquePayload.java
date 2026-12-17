package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Client -> server: the Roll button was pressed. The server decides the character. */
public record RollTechniquePayload() implements CustomPayload {
    public static final RollTechniquePayload INSTANCE = new RollTechniquePayload();
    public static final Id<RollTechniquePayload> ID = new Id<>(SpiritArts.id("roll_technique"));
    public static final PacketCodec<ByteBuf, RollTechniquePayload> CODEC = PacketCodec.unit(INSTANCE);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
