package dev.spiritarts.progression;

import dev.spiritarts.SpiritArts;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModCriteria {
    private ModCriteria() {}

    public static final AwakenedCriterion AWAKENED =
            Registry.register(Registries.CRITERION, SpiritArts.id("awakened"), new AwakenedCriterion());

    public static void init() {}
}
