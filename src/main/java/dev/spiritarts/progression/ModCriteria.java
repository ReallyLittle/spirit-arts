package dev.spiritarts.progression;

import dev.spiritarts.SpiritArts;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModCriteria {
    private ModCriteria() {}

    public static final AwakenedCriterion AWAKENED =
            Registry.register(Registries.CRITERION, SpiritArts.id("awakened"), new AwakenedCriterion());

    public static final GoalCriterion GOAL =
            Registry.register(Registries.CRITERION, SpiritArts.id("goal"), new GoalCriterion());

    public static void init() {}
}
