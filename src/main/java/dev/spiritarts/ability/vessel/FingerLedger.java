package dev.spiritarts.ability.vessel;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/** The world's finger count (at most 20 exist at once; eaten ones still count). Saved with the overworld. */
public final class FingerLedger extends PersistentState {
    private static final String NAME = "spiritarts_fingers";
    private static final Type<FingerLedger> TYPE = new Type<>(FingerLedger::new, FingerLedger::fromNbt, null);

    private FingerCount count = new FingerCount(0);

    public static FingerLedger get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, NAME);
    }

    /** Reserves a new finger if the world has room. */
    public boolean tryCreate() {
        boolean ok = count.tryCreate();
        if (ok) markDirty();
        return ok;
    }

    /** A finger was destroyed: it returns to the pool. */
    public void lost() {
        count.lost();
        markDirty();
    }

    public int existing() { return count.existing(); }

    private static FingerLedger fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        FingerLedger l = new FingerLedger();
        l.count = new FingerCount(nbt.getInt("existing"));
        return l;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        nbt.putInt("existing", count.existing());
        return nbt;
    }
}
