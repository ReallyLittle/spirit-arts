package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.technique.AbilityInput;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client -> server: R / V / G pressed. */
public record AbilityInputPayload(AbilityInput input) implements CustomPayload {
    public static final Id<AbilityInputPayload> ID = new Id<>(SpiritArts.id("ability_input"));
    public static final PacketCodec<ByteBuf, AbilityInputPayload> CODEC = PacketCodecs.VAR_INT.xmap(
            i -> new AbilityInputPayload(AbilityInput.byId(i)), p -> p.input().ordinal());

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
