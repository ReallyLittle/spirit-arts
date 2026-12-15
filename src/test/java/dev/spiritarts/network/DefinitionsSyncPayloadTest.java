package dev.spiritarts.network;

import dev.spiritarts.data.BasicsDefinition;
import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DefinitionsSyncPayloadTest {
    private static Identifier id(String p) { return Identifier.of("spiritarts", p); }

    @Test
    void roundTripPreservesEverything() {
        DefinitionsSyncPayload payload = new DefinitionsSyncPayload(
                List.of(new ClientInfo.Technique(id("spatial_manipulation"), id("icon/technique/spatial_manipulation"),
                        List.of(id("spatial/repulse"), id("spatial/attract"), id("spatial/infinity_barrier")),
                        id("sensory_void"))),
                List.of(new ClientInfo.Ability(id("spatial/repulse"), id("icon/ability/repulse"), 120f, 160, 0f, false,
                        Map.of("radius", "7"))),
                List.of(new ClientInfo.Dome(id("sensory_void"), id("icon/dome/sensory_void"), 0.8f, 18, 600, 20, 200f, 1f, 4f)),
                BasicsDefinition.DEFAULT);
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        DefinitionsSyncPayload.CODEC.encode(buf, payload);
        DefinitionsSyncPayload decoded = DefinitionsSyncPayload.CODEC.decode(buf);
        assertEquals(payload, decoded);
    }
}
