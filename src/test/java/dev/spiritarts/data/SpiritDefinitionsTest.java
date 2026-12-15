package dev.spiritarts.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.spiritarts.ability.spatial.RepulseParams;
import dev.spiritarts.ability.spatial.SpatialAbilities;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SpiritDefinitionsTest {
    private static final Identifier REPULSE = id("spatial/repulse");
    private static final Identifier ATTRACT = id("spatial/attract");
    private static final Identifier BARRIER = id("spatial/infinity_barrier");
    private static final Identifier TECH = id("spatial_manipulation");
    private static final Identifier DOME = id("sensory_void");

    @BeforeAll
    static void registerTypes() {
        SpatialAbilities.init();
    }

    private static Identifier id(String path) {
        return Identifier.of("spiritarts", path);
    }

    private static JsonElement json(String s) {
        return JsonParser.parseString(s);
    }

    private static Map<Identifier, JsonElement> validAbilities() {
        Map<Identifier, JsonElement> m = new HashMap<>();
        m.put(REPULSE, json("{\"type\":\"spiritarts:repulse\",\"se_cost\":120,\"cooldown_ticks\":160,\"icon\":\"spiritarts:icon/ability/repulse\"}"));
        m.put(ATTRACT, json("{\"type\":\"spiritarts:attract\",\"se_cost\":180,\"cooldown_ticks\":240,\"icon\":\"spiritarts:icon/ability/attract\"}"));
        m.put(BARRIER, json("{\"type\":\"spiritarts:infinity_barrier\",\"se_cost\":50,\"drain_per_tick\":1.2,\"cooldown_ticks\":80,\"icon\":\"spiritarts:icon/ability/infinity_barrier\"}"));
        return m;
    }

    private static Map<Identifier, JsonElement> technique() {
        return Map.of(TECH, json("{\"abilities\":[\"spiritarts:spatial/repulse\",\"spiritarts:spatial/attract\",\"spiritarts:spatial/infinity_barrier\"],\"ultimate\":\"spiritarts:sensory_void\",\"icon\":\"spiritarts:icon/technique/spatial_manipulation\"}"));
    }

    private static Map<Identifier, JsonElement> dome() {
        return Map.of(DOME, json("{\"icon\":\"spiritarts:icon/dome/sensory_void\"}"));
    }

    @Test
    void validTechniqueResolves() {
        List<String> errors = new ArrayList<>();
        SpiritDefinitions defs = SpiritDefinitions.build(validAbilities(), technique(), dome(), null, errors::add);
        ResolvedTechnique t = defs.technique(TECH);
        assertNotNull(t);
        assertEquals(3, t.abilities().size());
        assertInstanceOf(RepulseParams.class, t.ability(0).params());
        assertTrue(t.ability(2).isToggle());
        assertTrue(errors.isEmpty(), errors.toString());
    }

    @Test
    void unknownAbilityTypeSkipsAbilityAndTechnique() {
        Map<Identifier, JsonElement> abilities = validAbilities();
        abilities.put(REPULSE, json("{\"type\":\"spiritarts:nope\",\"se_cost\":1,\"cooldown_ticks\":1,\"icon\":\"a:b\"}"));
        List<String> errors = new ArrayList<>();
        SpiritDefinitions defs = SpiritDefinitions.build(abilities, technique(), dome(), null, errors::add);
        assertNull(defs.ability(REPULSE));
        assertNull(defs.technique(TECH));
        assertEquals(2, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("spiritarts:spatial/repulse") || errors.get(1).contains("spiritarts:spatial/repulse"));
        assertTrue(errors.stream().anyMatch(e -> e.contains("spiritarts:spatial_manipulation")));
    }

    @Test
    void badParamTypeIsSkipped() {
        Map<Identifier, JsonElement> abilities = validAbilities();
        abilities.put(REPULSE, json("{\"type\":\"spiritarts:repulse\",\"se_cost\":1,\"cooldown_ticks\":1,\"icon\":\"a:b\",\"params\":{\"radius\":\"far\"}}"));
        List<String> errors = new ArrayList<>();
        SpiritDefinitions defs = SpiritDefinitions.build(abilities, Map.of(), Map.of(), null, errors::add);
        assertNull(defs.ability(REPULSE));
        assertTrue(errors.stream().anyMatch(e -> e.contains("spiritarts:spatial/repulse")));
    }

    @Test
    void missingDomeSkipsTechnique() {
        List<String> errors = new ArrayList<>();
        SpiritDefinitions defs = SpiritDefinitions.build(validAbilities(), technique(), Map.of(), null, errors::add);
        assertNull(defs.technique(TECH));
        assertEquals(1, errors.size());
    }

    @Test
    void missingBasicsUsesDefault() {
        SpiritDefinitions defs = SpiritDefinitions.build(Map.of(), Map.of(), Map.of(), null, e -> {});
        assertEquals(BasicsDefinition.DEFAULT, defs.basics());
    }

    @Test
    void rebuildKeepsIds() {
        SpiritDefinitions first = SpiritDefinitions.build(validAbilities(), technique(), dome(), null, e -> {});
        Map<Identifier, JsonElement> changed = validAbilities();
        changed.put(REPULSE, json("{\"type\":\"spiritarts:repulse\",\"se_cost\":120,\"cooldown_ticks\":160,\"icon\":\"a:b\",\"params\":{\"radius\":9}}"));
        SpiritDefinitions second = SpiritDefinitions.build(changed, technique(), dome(), null, e -> {});
        assertEquals(first.technique(TECH).ability(0).id(), second.technique(TECH).ability(0).id());
        assertEquals(9.0, ((RepulseParams) second.ability(REPULSE).params()).radius());
    }

    @Test
    void abilityCanBeTheUltimate() {
        List<String> errors = new ArrayList<>();
        Map<Identifier, JsonElement> tech = Map.of(TECH, json("{\"abilities\":[\"spiritarts:spatial/repulse\"],\"ultimate\":\"spiritarts:spatial/attract\",\"icon\":\"spiritarts:icon/technique/spatial_manipulation\"}"));
        SpiritDefinitions defs = SpiritDefinitions.build(validAbilities(), tech, Map.of(), null, errors::add);
        assertNotNull(defs.technique(TECH), errors.toString());
        assertNull(defs.technique(TECH).dome());
        assertEquals(ATTRACT, defs.technique(TECH).ultimateAbility().id());
    }
}
