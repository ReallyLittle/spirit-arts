package dev.spiritarts.ability;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.spiritarts.ability.spatial.RedParams;
import dev.spiritarts.data.AbilityDefinition;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ParamsCodecTest {
    private static RedParams repulse(String json) {
        return RedParams.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void repulseParamsDefaults() {
        RedParams p = repulse("{}");
        assertEquals(24.0, p.range());
        assertEquals(24, p.maxBlocks());
    }

    @Test
    void repulseParamsOverride() {
        assertEquals(9.0, repulse("{\"range\":9}").range());
    }

    @Test
    void placeholdersFormatNumbers() {
        Map<String, String> ph = RedParams.placeholders(repulse("{}"));
        assertEquals("24", ph.get("range"));
        assertEquals("9", ph.get("damage"));
        assertEquals("3", ph.get("burst_radius"));
        assertEquals("2.5", NumberText.of(2.5));
    }

    @Test
    void resolvedAddsCommonPlaceholders() {
        AbilityType<RedParams> type = new AbilityType<>(Identifier.of("spiritarts", "test_repulse"),
                RedParams.CODEC, (caster, data, ability) -> true, RedParams::placeholders);
        AbilityDefinition def = new AbilityDefinition(type.id(), 120f, 160, 0f,
                Identifier.of("spiritarts", "icon/ability/red"), new JsonObject());
        ResolvedAbility<RedParams> resolved = new ResolvedAbility<>(Identifier.of("spiritarts", "spatial/red"),
                def, type, repulse("{}"));
        Map<String, String> ph = resolved.placeholders();
        assertEquals("120", ph.get("cost"));
        assertEquals("8", ph.get("cooldown"));
        assertEquals("24", ph.get("range"));
    }
}
