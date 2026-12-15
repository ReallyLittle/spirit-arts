package dev.spiritarts.dome;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Every live dome's snapshot, saved with the overworld's data so a crash can be undone on the next start. */
public final class SnapshotStore extends PersistentState {
    private static final String NAME = "spiritarts_domes";
    private static final Type<SnapshotStore> TYPE = new Type<>(SnapshotStore::new, SnapshotStore::fromNbt, null);

    private final Map<UUID, BarrierSnapshot> snapshots = new LinkedHashMap<>();

    public static SnapshotStore get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, NAME);
    }

    /** Stores the snapshot and writes it to disk at once, before any block is changed. */
    public void put(MinecraftServer server, BarrierSnapshot snapshot) {
        snapshots.put(snapshot.domeId(), snapshot);
        markDirty();
        server.getOverworld().getPersistentStateManager().save();
    }

    public void remove(UUID domeId) {
        if (snapshots.remove(domeId) != null) markDirty();
    }

    public Collection<BarrierSnapshot> all() {
        return List.copyOf(snapshots.values());
    }

    private static SnapshotStore fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        SnapshotStore store = new SnapshotStore();
        for (NbtElement el : nbt.getList("domes", NbtElement.COMPOUND_TYPE)) {
            BarrierSnapshot s = BarrierSnapshot.fromNbt((NbtCompound) el);
            store.snapshots.put(s.domeId(), s);
        }
        return store;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        NbtList list = new NbtList();
        for (BarrierSnapshot s : snapshots.values()) list.add(s.toNbt());
        nbt.put("domes", list);
        return nbt;
    }
}
