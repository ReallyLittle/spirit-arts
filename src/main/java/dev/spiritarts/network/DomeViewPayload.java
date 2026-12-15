package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Server -> client: the domes near this player, so the client can draw them. Replaces the previous list. */
public record DomeViewPayload(List<View> domes) implements CustomPayload {
    public static final Id<DomeViewPayload> ID = new Id<>(SpiritArts.id("dome_view"));
    public static final PacketCodec<PacketByteBuf, DomeViewPayload> CODEC =
            PacketCodec.of(DomeViewPayload::write, DomeViewPayload::read);

    /**
     * @param inside     the receiving player is inside this dome's wall
     * @param clashOwn   barrier strength of the receiver's own dome in a clash (0 when not clashing)
     * @param clashOther barrier strength of the rival dome in that clash
     */
    public record View(UUID id, Identifier type, Vec3d center, float radius, boolean inside,
                       float clashOwn, float clashOther) {}

    private void write(PacketByteBuf buf) {
        buf.writeVarInt(domes.size());
        for (View v : domes) {
            buf.writeUuid(v.id());
            buf.writeIdentifier(v.type());
            buf.writeDouble(v.center().x);
            buf.writeDouble(v.center().y);
            buf.writeDouble(v.center().z);
            buf.writeFloat(v.radius());
            buf.writeBoolean(v.inside());
            buf.writeFloat(v.clashOwn());
            buf.writeFloat(v.clashOther());
        }
    }

    private static DomeViewPayload read(PacketByteBuf buf) {
        int n = buf.readVarInt();
        List<View> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new View(buf.readUuid(), buf.readIdentifier(),
                    new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    buf.readFloat(), buf.readBoolean(), buf.readFloat(), buf.readFloat()));
        }
        return new DomeViewPayload(List.copyOf(list));
    }

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
