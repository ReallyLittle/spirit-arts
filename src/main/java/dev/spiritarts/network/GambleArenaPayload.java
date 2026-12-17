package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/**
 * Server -> client: the Idle Death Gamble standoff started or ended for you. {@code mine} is true for the caster;
 * the enemy sees whose gamble it is by {@code casterName}.
 */
public record GambleArenaPayload(boolean active, boolean mine, String casterName) implements CustomPayload {
    public static final Id<GambleArenaPayload> ID = new Id<>(SpiritArts.id("gamble_arena"));
    public static final PacketCodec<PacketByteBuf, GambleArenaPayload> CODEC = PacketCodec.of(
            (p, buf) -> { buf.writeBoolean(p.active); buf.writeBoolean(p.mine); buf.writeString(p.casterName); },
            buf -> new GambleArenaPayload(buf.readBoolean(), buf.readBoolean(), buf.readString()));

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
