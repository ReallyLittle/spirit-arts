package dev.spiritarts.technique;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PickerStateTest {
    @Test
    void openRecordsAnchor() {
        PickerState state = new PickerState();
        UUID id = UUID.randomUUID();
        state.open(id, new Vec3d(1, 2, 3));
        assertTrue(state.isPicking(id));
        assertEquals(new Vec3d(1, 2, 3), state.anchor(id));
    }

    @Test
    void clearOnDisconnectLeavesNoLock() {
        PickerState state = new PickerState();
        UUID id = UUID.randomUUID();
        state.open(id, Vec3d.ZERO);
        state.clear(id);
        assertFalse(state.isPicking(id));
        assertNull(state.anchor(id));
    }

    @Test
    void reopenAfterRejoinMovesAnchor() {
        PickerState state = new PickerState();
        UUID id = UUID.randomUUID();
        state.open(id, Vec3d.ZERO);
        state.clear(id);
        state.open(id, new Vec3d(5, 64, 5));
        assertEquals(new Vec3d(5, 64, 5), state.anchor(id));
    }
}
