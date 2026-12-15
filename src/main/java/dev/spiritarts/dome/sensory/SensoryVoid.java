package dev.spiritarts.dome.sensory;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.dome.DomeType;
import dev.spiritarts.dome.DomeTypes;

/** Registers the Sensory Void dome type ({@code spiritarts:sensory_void}). */
public final class SensoryVoid {
    public static final DomeType<SensoryVoidParams> TYPE = DomeTypes.register(new DomeType<>(
            SpiritArts.id("sensory_void"), SensoryVoidParams.CODEC, new SensoryVoidBehavior()));

    private SensoryVoid() {}

    public static void init() {}
}
