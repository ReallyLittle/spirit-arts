package dev.spiritarts.technique;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.ability.ToggleBehavior;
import dev.spiritarts.data.AbilityDefinition;
import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritToggles;
import net.minecraft.util.Identifier;
import net.minecraft.util.Unit;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ToggleReconcileTest {
    private static int disabled;
    private static final Identifier TYPE = Identifier.of("spiritarts_test", "toggle");
    private static final AbilityType<Unit> TOGGLE_TYPE = AbilityTypes.register(new AbilityType<>(TYPE,
            MapCodec.unit(Unit.INSTANCE), new ToggleBehavior<Unit>() {
        @Override public boolean activate(net.minecraft.server.network.ServerPlayerEntity c, SpiritData d, ResolvedAbility<Unit> a) { return true; }
        @Override public void onTick(net.minecraft.server.network.ServerPlayerEntity c, SpiritData d, ResolvedAbility<Unit> a) {}
        @Override public void onDisable(net.minecraft.server.network.ServerPlayerEntity c, SpiritData d, ResolvedAbility<Unit> a) { disabled++; }
    }, p -> Map.of()));

    /** A toggle that /reload removes must still get its shutdown, using the instance it was started with. */
    @Test
    void removedToggleIsShutDown() {
        Identifier id = Identifier.of("spiritarts_test", "barrier");
        ResolvedAbility<Unit> ability = new ResolvedAbility<>(id,
                new AbilityDefinition(TYPE, 1f, 20, 1f, Identifier.of("a", "b"), new JsonObject()), TOGGLE_TYPE, Unit.INSTANCE);
        SpiritData data = new SpiritData(100, 100, SpiritData.NO_TECHNIQUE, 0, Map.of());
        SpiritToggles.set(data, id, true);
        data.rememberToggle(ability);
        disabled = 0;

        TechniqueManager.reconcileToggles(null, data, SpiritDefinitions.EMPTY);

        assertEquals(1, disabled, "onDisable ran");
        assertFalse(data.isToggleActive(id));
    }
}
