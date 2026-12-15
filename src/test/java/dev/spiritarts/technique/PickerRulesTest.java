package dev.spiritarts.technique;

import com.google.gson.JsonParser;
import dev.spiritarts.ability.spatial.SpatialAbilities;
import dev.spiritarts.data.SpiritDefinitions;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PickerRulesTest {
    private static final Identifier TECH = Identifier.of("spiritarts", "spatial_manipulation");
    private static SpiritDefinitions defs;

    @BeforeAll
    static void build() {
        SpatialAbilities.init();
        defs = SpiritDefinitions.build(
                Map.of(Identifier.of("spiritarts", "a"), JsonParser.parseString("{\"type\":\"spiritarts:repulse\",\"se_cost\":1,\"cooldown_ticks\":1,\"icon\":\"a:b\"}"),
                        Identifier.of("spiritarts", "b"), JsonParser.parseString("{\"type\":\"spiritarts:attract\",\"se_cost\":1,\"cooldown_ticks\":1,\"icon\":\"a:b\"}"),
                        Identifier.of("spiritarts", "c"), JsonParser.parseString("{\"type\":\"spiritarts:infinity_barrier\",\"se_cost\":1,\"drain_per_tick\":1,\"cooldown_ticks\":1,\"icon\":\"a:b\"}")),
                Map.of(TECH, JsonParser.parseString("{\"abilities\":[\"spiritarts:a\",\"spiritarts:b\",\"spiritarts:c\"],\"ultimate\":\"spiritarts:d\",\"icon\":\"a:b\"}")),
                Map.of(Identifier.of("spiritarts", "d"), JsonParser.parseString("{\"icon\":\"a:b\"}")),
                null, e -> fail(e));
    }

    @Test
    void needsPickerWhenNoTechnique() {
        assertTrue(PickerRules.needsPicker(defs, null));
        assertFalse(PickerRules.needsPicker(defs, defs.technique(TECH)));
    }

    @Test
    void rejectsChoiceWhenNotPicking() {
        assertEquals(Optional.of("not_picking"), PickerRules.validateChoice(defs, false, TECH));
    }

    @Test
    void rejectsUnknownTechnique() {
        assertEquals(Optional.of("unknown_technique"),
                PickerRules.validateChoice(defs, true, Identifier.of("spiritarts", "nope")));
    }

    @Test
    void acceptsKnownTechniqueWhilePicking() {
        assertEquals(Optional.empty(), PickerRules.validateChoice(defs, true, TECH));
    }

    /** One broken file must not freeze everyone: with nothing to pick, nobody is held. */
    @Test
    void noPickerWhenNoTechniquesExist() {
        assertFalse(PickerRules.needsPicker(SpiritDefinitions.EMPTY, null));
    }

    @Test
    void releasesWhenTechniqueBecomesValid() {
        assertTrue(PickerRules.shouldRelease(defs, true, defs.technique(TECH)));
        assertFalse(PickerRules.shouldRelease(defs, true, null));
        assertFalse(PickerRules.shouldRelease(defs, false, defs.technique(TECH)));
    }

    @Test
    void releasesWhenNoTechniquesLeft() {
        assertTrue(PickerRules.shouldRelease(SpiritDefinitions.EMPTY, true, null));
    }
}
