package dev.spiritarts.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.spiritarts.ability.spatial.RedParams;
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
    private static final Identifier REPULSE = id("spatial/red");
    private static final Identifier ATTRACT = id("spatial/blue");
    private static final Identifier BARRIER = id("spatial/hollow_purple");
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
        m.put(REPULSE, json("{\"type\":\"spiritarts:red\",\"se_cost\":120,\"cooldown_ticks\":160,\"icon\":\"spiritarts:icon/ability/red\"}"));
        m.put(ATTRACT, json("{\"type\":\"spiritarts:blue\",\"se_cost\":180,\"cooldown_ticks\":240,\"icon\":\"spiritarts:icon/ability/blue\"}"));
        m.put(BARRIER, json("{\"type\":\"spiritarts:hollow_purple\",\"se_cost\":300,\"cooldown_ticks\":80,\"icon\":\"spiritarts:icon/ability/hollow_purple\"}"));
        return m;
    }

    private static Map<Identifier, JsonElement> technique() {
        return Map.of(TECH, json("{\"abilities\":[\"spiritarts:spatial/red\",\"spiritarts:spatial/blue\",\"spiritarts:spatial/hollow_purple\"],\"ultimate\":\"spiritarts:sensory_void\",\"icon\":\"spiritarts:icon/technique/spatial_manipulation\"}"));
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
        assertInstanceOf(RedParams.class, t.ability(0).params());
        assertFalse(t.ability(2).isToggle());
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
        assertTrue(errors.get(0).contains("spiritarts:spatial/red") || errors.get(1).contains("spiritarts:spatial/red"));
        assertTrue(errors.stream().anyMatch(e -> e.contains("spiritarts:spatial_manipulation")));
    }

    @Test
    void badParamTypeIsSkipped() {
        Map<Identifier, JsonElement> abilities = validAbilities();
        abilities.put(REPULSE, json("{\"type\":\"spiritarts:red\",\"se_cost\":1,\"cooldown_ticks\":1,\"icon\":\"a:b\",\"params\":{\"range\":\"far\"}}"));
        List<String> errors = new ArrayList<>();
        SpiritDefinitions defs = SpiritDefinitions.build(abilities, Map.of(), Map.of(), null, errors::add);
        assertNull(defs.ability(REPULSE));
        assertTrue(errors.stream().anyMatch(e -> e.contains("spiritarts:spatial/red")));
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
        changed.put(REPULSE, json("{\"type\":\"spiritarts:red\",\"se_cost\":120,\"cooldown_ticks\":160,\"icon\":\"a:b\",\"params\":{\"range\":9}}"));
        SpiritDefinitions second = SpiritDefinitions.build(changed, technique(), dome(), null, e -> {});
        assertEquals(first.technique(TECH).ability(0).id(), second.technique(TECH).ability(0).id());
        assertEquals(9.0, ((RedParams) second.ability(REPULSE).params()).range());
    }

    @Test
    void abilityCanBeTheUltimate() {
        List<String> errors = new ArrayList<>();
        Map<Identifier, JsonElement> tech = Map.of(TECH, json("{\"abilities\":[\"spiritarts:spatial/red\"],\"ultimate\":\"spiritarts:spatial/blue\",\"icon\":\"spiritarts:icon/technique/spatial_manipulation\"}"));
        SpiritDefinitions defs = SpiritDefinitions.build(validAbilities(), tech, Map.of(), null, errors::add);
        assertNotNull(defs.technique(TECH), errors.toString());
        assertNull(defs.technique(TECH).dome());
        assertEquals(ATTRACT, defs.technique(TECH).ultimateAbility().id());
    }
}
