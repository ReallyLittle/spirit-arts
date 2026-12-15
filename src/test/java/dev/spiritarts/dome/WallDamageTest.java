package dev.spiritarts.dome;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WallDamageTest {
    @Test void projectileFlat() { assertEquals(4f, WallDamage.amount(true, 12f)); }
    @Test void meleeUsesAttack() { assertEquals(7f, WallDamage.amount(false, 7f)); }
    @Test void meleeMinimumOne() { assertEquals(1f, WallDamage.amount(false, 0f)); }
}
