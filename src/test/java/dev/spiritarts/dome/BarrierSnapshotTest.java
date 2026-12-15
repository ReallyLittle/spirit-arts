package dev.spiritarts.dome;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BarrierSnapshotTest {
    @Test void roundTrip() {
        NbtCompound air = new NbtCompound();
        air.putString("Name", "minecraft:air");
        NbtCompound water = new NbtCompound();
        water.putString("Name", "minecraft:water");
        NbtCompound be = new NbtCompound();
        be.putString("id", "minecraft:sign");
        water.put("be", be);
        Map<BlockPos, NbtCompound> replaced = new LinkedHashMap<>();
        replaced.put(new BlockPos(1, 2, 3), air);
        replaced.put(new BlockPos(-4, 70, 9), water);
        var snap = new BarrierSnapshot(UUID.randomUUID(),
                RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld")), replaced);
        assertEquals(snap, BarrierSnapshot.fromNbt(snap.toNbt()));
    }

    @Test void emptySnapshotRoundTrips() {
        var snap = BarrierSnapshot.empty(UUID.randomUUID(),
                RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "the_nether")));
        assertTrue(snap.replaced().isEmpty());
        assertEquals(snap, BarrierSnapshot.fromNbt(snap.toNbt()));
    }
}
