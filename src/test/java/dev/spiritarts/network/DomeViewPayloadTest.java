package dev.spiritarts.network;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DomeViewPayloadTest {
    @Test void roundTrip() {
        DomeViewPayload p = new DomeViewPayload(List.of(
                new DomeViewPayload.View(UUID.randomUUID(), Identifier.of("spiritarts", "sensory_void"),
                        new Vec3d(1.5, 64, -3.25), 18f, true, 80f, 40f),
                new DomeViewPayload.View(UUID.randomUUID(), Identifier.of("a", "b"), Vec3d.ZERO, 10f, false, 0f, 0f)));
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        DomeViewPayload.CODEC.encode(buf, p);
        assertEquals(p, DomeViewPayload.CODEC.decode(buf));
    }
}
