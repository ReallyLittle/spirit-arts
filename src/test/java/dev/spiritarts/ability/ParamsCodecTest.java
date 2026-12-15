package dev.spiritarts.ability;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.spiritarts.ability.spatial.RepulseParams;
import dev.spiritarts.data.AbilityDefinition;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ParamsCodecTest {
    private static RepulseParams repulse(String json) {
        return RepulseParams.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void repulseParamsDefaults() {
        RepulseParams p = repulse("{}");
        assertEquals(7.0, p.radius());
        assertEquals(48, p.maxBlocks());
    }

    @Test
    void repulseParamsOverride() {
        assertEquals(9.0, repulse("{\"radius\":9}").radius());
    }

    @Test
    void placeholdersFormatNumbers() {
        Map<String, String> ph = RepulseParams.placeholders(repulse("{}"));
        assertEquals("7", ph.get("radius"));
        assertEquals("5", ph.get("damage"));
        assertEquals("4", ph.get("block_radius"));
        assertEquals("2.5", NumberText.of(2.5));
    }

    @Test
    void resolvedAddsCommonPlaceholders() {
        AbilityType<RepulseParams> type = new AbilityType<>(Identifier.of("spiritarts", "test_repulse"),
                RepulseParams.CODEC, (caster, data, ability) -> true, RepulseParams::placeholders);
        AbilityDefinition def = new AbilityDefinition(type.id(), 120f, 160, 0f,
                Identifier.of("spiritarts", "icon/ability/repulse"), new JsonObject());
        ResolvedAbility<RepulseParams> resolved = new ResolvedAbility<>(Identifier.of("spiritarts", "spatial/repulse"),
                def, type, repulse("{}"));
        Map<String, String> ph = resolved.placeholders();
        assertEquals("120", ph.get("cost"));
        assertEquals("8", ph.get("cooldown"));
        assertEquals("7", ph.get("radius"));
    }
}
