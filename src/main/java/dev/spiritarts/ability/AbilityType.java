package dev.spiritarts.ability;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.function.Function;

/**
 * A kind of ability implemented in Java. Datapack ability files pick a type and supply its params.
 *
 * @param placeholders values for {name} placeholders in the ability's description
 */
public record AbilityType<P>(Identifier id, MapCodec<P> paramsCodec, AbilityBehavior<P> behavior,
                             Function<P, Map<String, String>> placeholders) {
    public boolean isToggle() {
        return behavior instanceof ToggleBehavior;
    }
}
