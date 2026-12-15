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
    void techniqueAcceptsTwoAbilities() {
        DataResult<TechniqueDefinition> result = decode(TechniqueDefinition.CODEC,
                "{\"abilities\":[\"a:b\",\"a:c\"],\"ultimate\":\"a:d\",\"icon\":\"a:e\"}");
        assertTrue(result.result().isPresent());
    }

    @Test
    void techniqueRejectsNoAbilitiesOrFour() {
        assertTrue(decode(TechniqueDefinition.CODEC,
                "{\"abilities\":[],\"ultimate\":\"a:d\",\"icon\":\"a:e\"}").error().isPresent());
        assertTrue(decode(TechniqueDefinition.CODEC,
                "{\"abilities\":[\"a:b\",\"a:c\",\"a:f\",\"a:g\"],\"ultimate\":\"a:d\",\"icon\":\"a:e\"}").error().isPresent());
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

    @Test
    void domeDefaults() {
        DomeDefinition d = decode(DomeDefinition.CODEC, "{\"icon\":\"spiritarts:icon/dome/sensory_void\"}").getOrThrow();
        assertEquals(net.minecraft.util.Identifier.of("spiritarts", "sensory_void"), d.type());
        assertEquals(0.8f, d.seCostFraction());
        assertEquals(4f, d.backlashPctPerHp());
        assertEquals(18, d.radius());
        assertEquals(600, d.maxDurationTicks());
        assertEquals(20, d.windupTicks());
        assertEquals(200f, d.wallHp());
        assertEquals(1f, d.refinement());
        assertEquals(0, d.params().size());
    }

    @Test
    void domeFull() {
        DomeDefinition d = decode(DomeDefinition.CODEC, "{\"type\":\"a:b\",\"icon\":\"a:c\",\"se_cost_fraction\":0.5,"
                + "\"backlash_pct_per_hp\":2,\"radius\":10,\"max_duration_ticks\":100,\"windup_ticks\":5,"
                + "\"wall_hp\":50,\"refinement\":1.5,\"params\":{\"x\":1}}").getOrThrow();
        assertEquals("a:b", d.type().toString());
        assertEquals(0.5f, d.seCostFraction());
        assertEquals(2f, d.backlashPctPerHp());
        assertEquals(10, d.radius());
        assertEquals(100, d.maxDurationTicks());
        assertEquals(5, d.windupTicks());
        assertEquals(50f, d.wallHp());
        assertEquals(1.5f, d.refinement());
        assertEquals(1, d.params().size());
    }

    @Test
    void basicsSimpleDomainDefaults() {
        BasicsDefinition b = decode(BasicsDefinition.CODEC, "{}").getOrThrow();
        assertEquals(2.5f, b.simpleDomain().radius());
        assertEquals(0.4f, b.simpleDomain().drainPerTick());
        assertEquals(120, b.simpleDomain().holdTicks());
    }

    @Test
    void drawbacksAreOptional() {
        assertEquals(java.util.List.of(), decode(TechniqueDefinition.CODEC,
                "{\"abilities\":[\"a:b\"],\"ultimate\":\"a:d\",\"icon\":\"a:e\"}").result().orElseThrow().drawbacks());
        assertEquals(java.util.List.of(net.minecraft.util.Identifier.of("a", "x")), decode(TechniqueDefinition.CODEC,
                "{\"abilities\":[\"a:b\"],\"ultimate\":\"a:d\",\"icon\":\"a:e\",\"drawbacks\":[\"a:x\"]}").result().orElseThrow().drawbacks());
    }
}
