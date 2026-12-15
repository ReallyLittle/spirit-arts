package dev.spiritarts.technique;

/** Client technique key presses. */
public enum AbilityInput {
    CYCLE,     // R
    ACTIVATE,  // V
    ULTIMATE;  // G

    private static final AbilityInput[] VALUES = values();

    public static AbilityInput byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : CYCLE;
    }
}
