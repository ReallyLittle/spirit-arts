package dev.spiritarts.dome.sensory;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SensoryVoidParamsTest {
    @Test void defaults() {
        SensoryVoidParams p = SensoryVoidParams.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow();
        assertEquals(1.0, p.spareRadius());
        assertEquals(200, p.lingerMaxTicks());
        assertEquals(3, p.lingerDivisor());
    }
}
