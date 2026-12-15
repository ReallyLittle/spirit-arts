package dev.spiritarts.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DefinitionCodecTest {
    private static <T> DataResult<T> decode(Codec<T> codec, String json) {
        JsonElement el = JsonParser.parseString(json);
        return codec.parse(JsonOps.INSTANCE, el);
    }

    @Test
    void abilityDecodesWithDefaults() {
        AbilityDefinition def = decode(AbilityDefinition.CODEC,
                "{\"type\":\"spiritarts:repulse\",\"se_cost\":120,\"cooldown_ticks\":160,\"icon\":\"spiritarts:icon/ability/repulse\"}")
                .getOrThrow();
        assertEquals(0f, def.drainPerTick());
        assertFalse(def.isToggle());
        assertEquals(0, def.params().size());
        assertEquals(120f, def.seCost());
        assertEquals(160, def.cooldownTicks());
    }

    @Test
    void techniqueRejectsTwoAbilities() {
        DataResult<TechniqueDefinition> result = decode(TechniqueDefinition.CODEC,
                "{\"abilities\":[\"a:b\",\"a:c\"],\"ultimate\":\"a:d\",\"icon\":\"a:e\"}");
        assertTrue(result.error().isPresent());
    }

    @Test
    void domeDefaultsCost() {
        DomeDefinition dome = decode(DomeDefinition.CODEC, "{\"icon\":\"spiritarts:icon/dome/sensory_void\"}").getOrThrow();
        assertEquals(0.8f, dome.seCostFraction());
    }

    @Test
    void emptyBasicsEqualsDefault() {
        BasicsDefinition basics = decode(BasicsDefinition.CODEC, "{}").getOrThrow();
        assertEquals(BasicsDefinition.DEFAULT, basics);
        assertEquals(3.0f, BasicsDefinition.DEFAULT.soulStrike().windowTicks());
    }
}
