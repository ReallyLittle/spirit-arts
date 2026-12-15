package dev.spiritarts.dome;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrapRulesTest {
    @Test void mobsTrapped() { assertTrue(TrapRules.canTrap(false, false, true, false)); }
    @Test void creativeNotTrapped() { assertFalse(TrapRules.canTrap(true, true, true, false)); }
    @Test void playersSafeWithoutPvp() { assertFalse(TrapRules.canTrap(true, false, false, false)); }
    @Test void dragonNotTrapped() { assertFalse(TrapRules.canTrap(false, false, true, true)); }
    @Test void touchingCasterSpared() { assertTrue(TrapRules.spared(0.9, 1.0)); assertFalse(TrapRules.spared(1.5, 1.0)); }
}
