package dev.spiritarts.network;

import dev.spiritarts.SpiritArts;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Server -> owning client: everything the HUD needs.
 *
 * @param domeState {@code DomeAccess.State} ordinal for the dome slot
 */
public record SyncSpiritPayload(float currentSe, float maxSe, Identifier techniqueId, int selectedAbility,
                                boolean reinforcing, int zoneTicks, int[] cooldowns, int activeMask,
                                byte domeState, int burnoutTicks, int burnoutTotal, int domeTicksLeft, int domeTotal)
        implements CustomPayload {
    public static final Id<SyncSpiritPayload> ID = new Id<>(SpiritArts.id("sync_spirit"));
    public static final PacketCodec<PacketByteBuf, SyncSpiritPayload> CODEC =
            PacketCodec.of(SyncSpiritPayload::write, SyncSpiritPayload::read);

    private void write(PacketByteBuf buf) {
        buf.writeFloat(currentSe);
        buf.writeFloat(maxSe);
        buf.writeIdentifier(techniqueId);
        buf.writeVarInt(selectedAbility);
        buf.writeBoolean(reinforcing);
        buf.writeVarInt(zoneTicks);
        buf.writeIntArray(cooldowns);
        buf.writeVarInt(activeMask);
        buf.writeByte(domeState);
        buf.writeVarInt(burnoutTicks);
        buf.writeVarInt(burnoutTotal);
        buf.writeVarInt(domeTicksLeft);
        buf.writeVarInt(domeTotal);
    }

    private static SyncSpiritPayload read(PacketByteBuf buf) {
        return new SyncSpiritPayload(buf.readFloat(), buf.readFloat(), buf.readIdentifier(), buf.readVarInt(),
                buf.readBoolean(), buf.readVarInt(), buf.readIntArray(), buf.readVarInt(),
                buf.readByte(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    @Override
    public Id<? extends CustomPayload> getId() { return ID; }
}
