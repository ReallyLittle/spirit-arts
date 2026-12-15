package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server -> client: Idle Death Gamble spun. Sent to the caster and everyone trapped, who all see the reels. */
public record GambleSpinPayload(byte effect, byte colour, byte a, byte b, byte c, byte riichi, boolean jackpot,
                                int spinNumber) implements CustomPayload {
    public static final Id<GambleSpinPayload> ID = new Id<>(SpiritArts.id("gamble_spin"));
    public static final PacketCodec<PacketByteBuf, GambleSpinPayload> CODEC = PacketCodec.of(GambleSpinPayload::write,
            buf -> new GambleSpinPayload(buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(),
                    buf.readByte(), buf.readBoolean(), buf.readVarInt()));

    private void write(PacketByteBuf buf) {
        buf.writeByte(effect); buf.writeByte(colour); buf.writeByte(a); buf.writeByte(b); buf.writeByte(c);
        buf.writeByte(riichi); buf.writeBoolean(jackpot); buf.writeVarInt(spinNumber);
    }

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
