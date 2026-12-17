package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.List;

/** Server -> client: open the technique screen ({@code picker} = roll mode, with each character's tier, odds and holder). */
public record OpenTechniqueScreenPayload(boolean picker, List<Entry> entries) implements CustomPayload {
    /** @param holder who already has it ("" if nobody) */
    public record Entry(String technique, String tier, float percent, String holder) {
        public static final PacketCodec<ByteBuf, Entry> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, Entry::technique, PacketCodecs.STRING, Entry::tier,
                PacketCodecs.FLOAT, Entry::percent, PacketCodecs.STRING, Entry::holder, Entry::new);
    }

    public static final Id<OpenTechniqueScreenPayload> ID = new Id<>(SpiritArts.id("open_technique_screen"));
    public static final PacketCodec<ByteBuf, OpenTechniqueScreenPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, OpenTechniqueScreenPayload::picker,
            Entry.CODEC.collect(PacketCodecs.toList()), OpenTechniqueScreenPayload::entries,
            OpenTechniqueScreenPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
