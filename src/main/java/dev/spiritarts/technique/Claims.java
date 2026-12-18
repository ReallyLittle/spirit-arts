package dev.spiritarts.technique;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Who has which character, online or not, so no two players share one. Saved with the overworld. */
public final class Claims extends PersistentState {
    private static final String NAME = "spiritarts_claims";
    private static final Type<Claims> TYPE = new Type<>(Claims::new, Claims::fromNbt, null);

    private record Claim(String technique, String name) {}
    private final Map<UUID, Claim> byPlayer = new HashMap<>();

    public static Claims get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, NAME);
    }

    /** @param technique null to release the player's character */
    public void set(UUID player, String name, @Nullable String technique) {
        if (technique == null) byPlayer.remove(player);
        else byPlayer.put(player, new Claim(technique, name));
        markDirty();
    }

    /** Characters held by anyone but this player. */
    public Set<String> takenExcept(UUID self) {
        Set<String> out = new HashSet<>();
        byPlayer.forEach((id, c) -> { if (!id.equals(self)) out.add(c.technique()); });
        return out;
    }

    /** Every held character and who holds it, sorted by character. */
    public java.util.SortedMap<String, String> holders() {
        java.util.SortedMap<String, String> out = new java.util.TreeMap<>();
        byPlayer.values().forEach(c -> out.put(c.technique(), c.name()));
        return out;
    }

    /** The name of someone else who has this character, or null. */
    @Nullable
    public String holder(String technique, UUID self) {
        for (var e : byPlayer.entrySet()) if (!e.getKey().equals(self) && e.getValue().technique().equals(technique)) return e.getValue().name();
        return null;
    }

    private static Claims fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        Claims c = new Claims();
        NbtCompound list = nbt.getCompound("claims");
        for (String key : list.getKeys()) {
            NbtCompound e = list.getCompound(key);
            c.byPlayer.put(UUID.fromString(key), new Claim(e.getString("technique"), e.getString("name")));
        }
        return c;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        NbtCompound list = new NbtCompound();
        byPlayer.forEach((id, c) -> {
            NbtCompound e = new NbtCompound();
            e.putString("technique", c.technique());
            e.putString("name", c.name());
            list.put(id.toString(), e);
        });
        nbt.put("claims", list);
        return nbt;
    }
}
