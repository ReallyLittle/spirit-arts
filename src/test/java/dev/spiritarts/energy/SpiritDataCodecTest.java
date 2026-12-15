package dev.spiritarts.energy;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpiritDataCodecTest {
    @Test void oldSaveLoads() {
        SpiritData d = SpiritData.CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString("{\"current_se\":10,\"max_se\":1000}")).getOrThrow();
        assertFalse(d.domeUnlocked());
        assertEquals(0, d.burnoutTicks());
    }

    @Test void roundTrip() {
        SpiritData d = SpiritData.createDefault();
        d.setDomeUnlocked(true);
        d.setBurnoutTicks(1234);
        var json = SpiritData.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
        SpiritData back = SpiritData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertTrue(back.domeUnlocked());
        assertEquals(1234, back.burnoutTicks());
    }

    @Test void burnoutCountsDown() {
        SpiritData d = SpiritData.createDefault();
        d.setBurnoutTicks(2);
        d.tickBurnout(); d.tickBurnout(); d.tickBurnout();
        assertEquals(0, d.burnoutTicks());
    }
}
