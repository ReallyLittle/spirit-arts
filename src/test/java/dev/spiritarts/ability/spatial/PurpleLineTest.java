package dev.spiritarts.ability.spatial;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PurpleLineTest {
    @Test void coversTheTubeOnly() {
        List<BlockPos> cells = PurpleLine.cells(new Vec3d(0.5, 0.5, 0.5), new Vec3d(1, 0, 0), 10, 1.5, p -> false);
        assertTrue(cells.contains(new BlockPos(5, 0, 0)));
        assertTrue(cells.contains(new BlockPos(5, 1, 0)));
        assertTrue(cells.contains(new BlockPos(5, 0, -1)));
        assertFalse(cells.contains(new BlockPos(5, 2, 0)), "outside the radius");
        assertTrue(cells.contains(new BlockPos(5, 1, 1)), "diagonal neighbour is 1.41 from the axis");
        assertFalse(cells.contains(new BlockPos(5, 2, 1)), "2.24 from the axis");
    }

    @Test void skipsProtectedBlocks() {
        BlockPos bedrock = new BlockPos(3, 0, 0);
        List<BlockPos> cells = PurpleLine.cells(new Vec3d(0.5, 0.5, 0.5), new Vec3d(1, 0, 0), 10, 1.5, bedrock::equals);
        assertFalse(cells.contains(bedrock));
        assertTrue(cells.contains(new BlockPos(4, 0, 0)));
    }

    @Test void lengthIsCapped() {
        List<BlockPos> cells = PurpleLine.cells(new Vec3d(0.5, 0.5, 0.5), new Vec3d(1, 0, 0), 10, 1.5, p -> false);
        assertFalse(cells.contains(new BlockPos(13, 0, 0)));
        assertTrue(cells.stream().noneMatch(p -> p.getX() < -2));
    }
}
