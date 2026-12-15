package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server -> client: open the technique screen ({@code picker} = mandatory choice mode). */
public record OpenTechniqueScreenPayload(boolean picker) implements CustomPayload {
    public static final Id<OpenTechniqueScreenPayload> ID = new Id<>(SpiritArts.id("open_technique_screen"));
    public static final PacketCodec<ByteBuf, OpenTechniqueScreenPayload> CODEC =
            PacketCodecs.BOOL.xmap(OpenTechniqueScreenPayload::new, OpenTechniqueScreenPayload::picker);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
