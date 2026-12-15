package dev.spiritarts.ability;

import dev.spiritarts.data.AbilityDefinition;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** An ability definition paired with its Java type and decoded params. */
public record ResolvedAbility<P>(Identifier id, AbilityDefinition definition, AbilityType<P> type, P params) {

    public boolean isToggle() {
        return type.isToggle();
    }

    /** Description placeholders: the type's own values plus {cost}, {cooldown} (s) and {drain} (SE/s). */
    public Map<String, String> placeholders() {
        Map<String, String> out = new HashMap<>(type.placeholders().apply(params));
        out.put("cost", NumberText.of(definition.seCost()));
        out.put("cooldown", NumberText.of(definition.cooldownTicks() / 20.0));
        out.put("drain", NumberText.of(definition.drainPerTick() * 20.0));
        return out;
    }
}
