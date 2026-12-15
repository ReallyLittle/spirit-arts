package dev.spiritarts.dome;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Which block positions belong to a live dome's shell (barrier blocks and the terrain the shell runs through). Those
 * can't be broken, blown up or pushed while the dome stands.
 */
public final class DomeProtection {
    private static final Map<RegistryKey<World>, Map<BlockPos, UUID>> SHELLS = new HashMap<>();

    private DomeProtection() {}

    public static void add(RegistryKey<World> world, BlockPos pos, UUID domeId) {
        SHELLS.computeIfAbsent(world, k -> new HashMap<>()).put(pos.toImmutable(), domeId);
    }

    public static void removeDome(UUID domeId) {
        for (Map<BlockPos, UUID> shell : SHELLS.values()) shell.values().removeIf(domeId::equals);
    }

    public static boolean isProtected(World world, BlockPos pos) {
        if (world.isClient()) return false;
        Map<BlockPos, UUID> shell = SHELLS.get(world.getRegistryKey());
        return shell != null && shell.containsKey(pos);
    }

    /** The dome a shell position belongs to, or null. */
    public static UUID domeAt(World world, BlockPos pos) {
        Map<BlockPos, UUID> shell = SHELLS.get(world.getRegistryKey());
        return shell == null ? null : shell.get(pos);
    }

    /** Puts the replaced blocks back. Only positions still holding a barrier block are touched. */
    public static void restore(ServerWorld world, BarrierSnapshot snapshot) {
        var blocks = world.createCommandRegistryWrapper(RegistryKeys.BLOCK);
        snapshot.replaced().forEach((pos, data) -> {
            if (!world.getBlockState(pos).isOf(ModBlocks.DOME_BARRIER)) return;
            BlockState state = NbtHelper.toBlockState(blocks, data);
            world.setBlockState(pos, state, Block.NOTIFY_ALL);
        });
    }

    /** Undoes every stored snapshot (crash recovery on start, clean-up on stop) and clears the store. */
    public static void restoreAll(MinecraftServer server) {
        SnapshotStore store = SnapshotStore.get(server);
        for (BarrierSnapshot s : store.all()) {
            ServerWorld world = server.getWorld(s.world());
            if (world != null) {
                restore(world, s);
                SpiritArts.LOGGER.info("Restored {} blocks from dome {}", s.replaced().size(), s.domeId());
            }
            store.remove(s.domeId());
        }
        SHELLS.clear();
    }
}
