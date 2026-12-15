package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client -> server: the technique chosen in the picker. */
public record ChooseTechniquePayload(Identifier technique) implements CustomPayload {
    public static final Id<ChooseTechniquePayload> ID = new Id<>(SpiritArts.id("choose_technique"));
    public static final PacketCodec<ByteBuf, ChooseTechniquePayload> CODEC =
            Identifier.PACKET_CODEC.xmap(ChooseTechniquePayload::new, ChooseTechniquePayload::technique);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
