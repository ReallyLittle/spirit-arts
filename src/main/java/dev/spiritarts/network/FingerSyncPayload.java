package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server -> client: fingers eaten, and where the nearest finger is (Yuji's sense), if any. */
public record FingerSyncPayload(int fingers, boolean sensed, double x, double y, double z) implements CustomPayload {
    public static final Id<FingerSyncPayload> ID = new Id<>(SpiritArts.id("fingers"));
    public static final PacketCodec<ByteBuf, FingerSyncPayload> CODEC = PacketCodec.of(
            (p, buf) -> { buf.writeInt(p.fingers); buf.writeBoolean(p.sensed); buf.writeDouble(p.x); buf.writeDouble(p.y); buf.writeDouble(p.z); },
            buf -> new FingerSyncPayload(buf.readInt(), buf.readBoolean(), buf.readDouble(), buf.readDouble(), buf.readDouble()));

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
