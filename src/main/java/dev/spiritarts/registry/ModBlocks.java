package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.block.DomeBarrierBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModBlocks {
    private ModBlocks() {}

    public static final Block DOME_BARRIER = Registry.register(Registries.BLOCK, SpiritArts.id("dome_barrier"),
            new DomeBarrierBlock(AbstractBlock.Settings.create()
                    .strength(-1.0f, 3_600_000.0f)
                    .dropsNothing()
                    .nonOpaque()
                    .allowsSpawning((state, world, pos, type) -> false)
                    .noBlockBreakParticles()
                    .pistonBehavior(PistonBehavior.BLOCK)));

    public static void init() {}
}
