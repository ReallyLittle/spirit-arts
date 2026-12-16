package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server -> client: the wheel's adaptation list, to show (lockMode: a Wheel Seal is waiting for a pick). */
public record AdaptationListPayload(List<Row> rows, String current, boolean lockMode, int mastery) implements CustomPayload {
    public record Row(String key, int notches, boolean locked) {}

    public static final Id<AdaptationListPayload> ID = new Id<>(SpiritArts.id("adaptation_list"));
    public static final PacketCodec<PacketByteBuf, AdaptationListPayload> CODEC = PacketCodec.of(
            (p, buf) -> {
                buf.writeVarInt(p.rows().size());
                for (Row r : p.rows()) { buf.writeString(r.key()); buf.writeVarInt(r.notches()); buf.writeBoolean(r.locked()); }
                buf.writeString(p.current());
                buf.writeBoolean(p.lockMode());
                buf.writeVarInt(p.mastery());
            },
            buf -> {
                int n = Math.min(buf.readVarInt(), 64);
                List<Row> rows = new ArrayList<>(n);
                for (int i = 0; i < n; i++) rows.add(new Row(buf.readString(), buf.readVarInt(), buf.readBoolean()));
                return new AdaptationListPayload(rows, buf.readString(), buf.readBoolean(), buf.readVarInt());
            });

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
