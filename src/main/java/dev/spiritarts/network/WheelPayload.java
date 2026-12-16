package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server -> clients: a player's Mahoraga wheel (shown or not, total notches turned, adapting right now). */
public record WheelPayload(int entityId, boolean active, int turns, boolean adapting) implements CustomPayload {
    public static final Id<WheelPayload> ID = new Id<>(SpiritArts.id("wheel"));
    public static final PacketCodec<PacketByteBuf, WheelPayload> CODEC = PacketCodec.of(
            (p, buf) -> { buf.writeVarInt(p.entityId()); buf.writeBoolean(p.active()); buf.writeVarInt(p.turns()); buf.writeBoolean(p.adapting()); },
            buf -> new WheelPayload(buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean()));

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
