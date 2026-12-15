package dev.spiritarts.dome;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The blocks a dome replaced with barrier blocks, each saved as block-state NBT, so they can be put back when the dome
 * ends — or on the next server start if the game stopped or crashed with the dome up.
 */
public record BarrierSnapshot(UUID domeId, RegistryKey<World> world, Map<BlockPos, NbtCompound> replaced) {

    public static BarrierSnapshot empty(UUID domeId, RegistryKey<World> world) {
        return new BarrierSnapshot(domeId, world, new LinkedHashMap<>());
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.put("id", NbtHelper.fromUuid(domeId));
        nbt.putString("world", world.getValue().toString());
        NbtList blocks = new NbtList();
        replaced.forEach((pos, data) -> {
            NbtCompound e = new NbtCompound();
            e.putLong("pos", pos.asLong());
            e.put("data", data);
            blocks.add(e);
        });
        nbt.put("blocks", blocks);
        return nbt;
    }

    public static BarrierSnapshot fromNbt(NbtCompound nbt) {
        UUID id = NbtHelper.toUuid(nbt.get("id"));
        RegistryKey<World> world = RegistryKey.of(RegistryKeys.WORLD, Identifier.of(nbt.getString("world")));
        Map<BlockPos, NbtCompound> replaced = new LinkedHashMap<>();
        for (NbtElement el : nbt.getList("blocks", NbtElement.COMPOUND_TYPE)) {
            NbtCompound e = (NbtCompound) el;
            replaced.put(BlockPos.fromLong(e.getLong("pos")), e.getCompound("data"));
        }
        return new BarrierSnapshot(id, world, replaced);
    }
}
