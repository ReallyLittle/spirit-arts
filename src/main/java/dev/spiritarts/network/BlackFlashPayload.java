package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server -> nearby clients: a Black Flash landed here. The attacker and target get the screen effects. */
public record BlackFlashPayload(double x, double y, double z, int chain, int attackerId, int targetId) implements CustomPayload {
    public static final Id<BlackFlashPayload> ID = new Id<>(SpiritArts.id("black_flash"));
    public static final PacketCodec<RegistryByteBuf, BlackFlashPayload> CODEC = PacketCodec.of(
            (p, buf) -> {
                buf.writeDouble(p.x); buf.writeDouble(p.y); buf.writeDouble(p.z);
                buf.writeVarInt(p.chain); buf.writeVarInt(p.attackerId); buf.writeVarInt(p.targetId);
            },
            buf -> new BlackFlashPayload(buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
