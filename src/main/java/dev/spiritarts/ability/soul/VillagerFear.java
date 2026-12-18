package dev.spiritarts.ability.soul;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.entity.TransfiguredHumanEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

/** Villagers panic and run from Mahito, and from the people he has transfigured. */
public final class VillagerFear {
    private VillagerFear() {}

    static final Identifier TECHNIQUE = SpiritArts.id("idle_transfiguration");
    static final double RANGE = 10;
    private static final int EVERY = 10;
    private static final long PANIC_TICKS = 100;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(VillagerFear::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % EVERY != 0) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isSpectator() && TECHNIQUE.equals(SpiritEnergy.get(p).techniqueId())) scare(p.getServerWorld(), p);
        }
        // Transfigured humans scare villagers from their own tick (see TransfiguredHumanEntity#mobTick),
        // so no scan of every entity in every world is needed here.
    }

    /** Called by each transfigured human every {@link #EVERY} ticks. */
    public static void fromTransfigured(ServerWorld w, TransfiguredHumanEntity h) {
        if (h.age % EVERY == 0) scare(w, h);
    }

    private static void scare(ServerWorld w, Entity source) {
        for (VillagerEntity v : w.getEntitiesByClass(VillagerEntity.class, source.getBoundingBox().expand(RANGE),
                v -> SoulRules.scared(v.squaredDistanceTo(source), RANGE))) {
            var brain = v.getBrain();
            brain.remember(MemoryModuleType.HURT_BY, w.getDamageSources().generic(), PANIC_TICKS);
            if (source instanceof net.minecraft.entity.LivingEntity l) brain.remember(MemoryModuleType.HURT_BY_ENTITY, l, PANIC_TICKS);
        }
    }
}
