package dev.spiritarts.ability.doll;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PendingPickTest {
    private final UUID owner = UUID.randomUUID();

    @Test void acceptsTheOwnerOnce() {
        PendingPick p = new PendingPick(owner, 100);
        assertTrue(p.accept(owner, 150));
        assertFalse(p.accept(owner, 151));
    }

    @Test void rejectsOthersAndLatePicks() {
        assertFalse(new PendingPick(owner, 100).accept(UUID.randomUUID(), 150));
        assertFalse(new PendingPick(owner, 100).accept(owner, 260));
        assertTrue(new PendingPick(owner, 100).expired(260));
    }
}
