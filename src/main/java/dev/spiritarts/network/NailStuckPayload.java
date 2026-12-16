package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server -> clients: a nail lodged in this entity. Point and direction are in the entity's body frame (body yaw undone). */
public record NailStuckPayload(int entityId, float x, float y, float z, float dx, float dy, float dz, boolean blood)
        implements CustomPayload {
    public static final Id<NailStuckPayload> ID = new Id<>(SpiritArts.id("nail_stuck"));
    public static final PacketCodec<RegistryByteBuf, NailStuckPayload> CODEC = PacketCodec.of(
            (p, buf) -> {
                buf.writeVarInt(p.entityId);
                buf.writeFloat(p.x); buf.writeFloat(p.y); buf.writeFloat(p.z);
                buf.writeFloat(p.dx); buf.writeFloat(p.dy); buf.writeFloat(p.dz);
                buf.writeBoolean(p.blood);
            },
            buf -> new NailStuckPayload(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean()));

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
