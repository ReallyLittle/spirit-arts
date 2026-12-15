package dev.spiritarts.energy;

import net.minecraft.util.Identifier;

/** Narrow write access to toggle state for the technique package. */
public final class SpiritToggles {
    private SpiritToggles() {}

    public static void set(SpiritData data, Identifier abilityId, boolean active) {
        data.setToggle(abilityId, active);
    }
}
