package dev.spiritarts.network;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SyncSpiritPayloadTest {
    @Test void roundTripsDomeFields() {
        SyncSpiritPayload p = new SyncSpiritPayload(500f, 1000f, Identifier.of("spiritarts", "spatial_manipulation"), 1,
                false, 0, new int[]{1, 2, 3}, 2, (byte) 4, 1234, 3000, 400, 600);
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        SyncSpiritPayload.CODEC.encode(buf, p);
        SyncSpiritPayload back = SyncSpiritPayload.CODEC.decode(buf);
        assertEquals(4, back.domeState());
        assertEquals(1234, back.burnoutTicks());
        assertEquals(3000, back.burnoutTotal());
        assertEquals(400, back.domeTicksLeft());
        assertEquals(600, back.domeTotal());
        assertArrayEquals(new int[]{1, 2, 3}, back.cooldowns());
    }
}
