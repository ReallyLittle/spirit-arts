package dev.spiritarts.ability.vessel;

import com.mojang.serialization.MapCodec;
import dev.spiritarts.SpiritArts;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.entity.FingerBearerEntity;
import dev.spiritarts.registry.ModEntities;
import dev.spiritarts.registry.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.condition.LootConditionType;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.Map;
import java.util.Set;

/** Where fingers come from: Finger Bearers, first boss kills, and a few of the best chests. All capped at 20 a world. */
public final class FingerSources {
    private FingerSources() {}

    /** Finger Bearers only lurk in big structures: checked every 10 s, at most one per structure per player. */
    static final int SPAWN_EVERY = 200;
    static final float SPAWN_CHANCE = 0.25f, CHEST_CHANCE = 0.08f;
    static final net.minecraft.registry.tag.TagKey<net.minecraft.world.gen.structure.Structure> LAIRS = net.minecraft.registry.tag.TagKey.of(
            net.minecraft.registry.RegistryKeys.STRUCTURE, SpiritArts.id("finger_bearer_lairs"));
    /** "player|dimension|structure start" already visited this server session. */
    private static final Set<String> MET = new java.util.HashSet<>();

    private static final Set<EntityType<?>> BOSSES = Set.of(EntityType.WITHER, EntityType.ENDER_DRAGON, EntityType.WARDEN, EntityType.ELDER_GUARDIAN);
    private static final Set<RegistryKey<LootTable>> CHESTS = Set.of(LootTables.ANCIENT_CITY_CHEST, LootTables.BASTION_TREASURE_CHEST,
            LootTables.END_CITY_TREASURE_CHEST, LootTables.TRIAL_CHAMBERS_REWARD_OMINOUS_CHEST);

    /** A loot condition that passes only if the world still has room for a finger (and reserves it). */
    public enum FingerAvailable implements LootCondition {
        INSTANCE;
        static final LootConditionType TYPE = Registry.register(Registries.LOOT_CONDITION_TYPE, SpiritArts.id("finger_available"),
                new LootConditionType(MapCodec.unit(INSTANCE)));

        @Override public LootConditionType getType() { return TYPE; }

        @Override
        public boolean test(LootContext ctx) { return FingerLedger.get(ctx.getWorld().getServer()).tryCreate(); }
    }

    public static void init() {
        FingerAvailable.TYPE.getClass();
        LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
            if (!source.isBuiltin() || !CHESTS.contains(key)) return;
            builder.pool(LootPool.builder().rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(CHEST_CHANCE))
                    .conditionally(() -> FingerAvailable.INSTANCE)
                    .with(ItemEntry.builder(ModItems.CURSED_FINGER)));
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!BOSSES.contains(entity.getType()) || !(source.getAttacker() instanceof ServerPlayerEntity p)) return;
            String key = "finger_boss:" + Registries.ENTITY_TYPE.getId(entity.getType());
            Map<String, Integer> done = SpiritEnergy.get(p).goalCounts();
            if (done.getOrDefault(key, 0) > 0 || !FingerLedger.get(p.getServer()).tryCreate()) return;
            done.put(key, 1);
            entity.dropStack(new ItemStack(ModItems.CURSED_FINGER));
        });
        ServerTickEvents.END_SERVER_TICK.register(FingerSources::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % SPAWN_EVERY != 0) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator()) continue;
            ServerWorld w = p.getServerWorld();
            var start = w.getStructureAccessor().getStructureContaining(p.getBlockPos(), LAIRS);
            if (start == null || !start.hasChildren()) continue;
            String key = p.getUuidAsString() + "|" + w.getRegistryKey().getValue() + "|" + start.getPos().toLong();
            if (MET.contains(key) || p.getRandom().nextFloat() >= SPAWN_CHANCE) continue;
            BlockPos at = lairSpot(w, p);
            if (at == null || !FingerLedger.get(server).tryCreate()) continue;
            FingerBearerEntity b = ModEntities.FINGER_BEARER.create(w);
            if (b == null) { FingerLedger.get(server).lost(); continue; }
            b.refreshPositionAndAngles(at, p.getRandom().nextFloat() * 360, 0);
            b.initialize(w, w.getLocalDifficulty(at), SpawnReason.EVENT, null);
            w.spawnEntity(b);
            MET.add(key);
        }
    }

    /** A free spot 8–16 blocks away, near the player's height (structures are mostly indoors). */
    private static BlockPos lairSpot(ServerWorld w, ServerPlayerEntity p) {
        for (int tries = 0; tries < 16; tries++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, d = 8 + p.getRandom().nextDouble() * 8;
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            for (int dy = 4; dy >= -6; dy--) {
                BlockPos pos = new BlockPos(x, (int) Math.floor(p.getY()) + dy, z);
                if (w.getBlockState(pos.down()).isSolidBlock(w, pos.down()) && w.isAir(pos) && w.isAir(pos.up())
                        && w.isAir(pos.up(2)) && w.isAir(pos.up(3))) return pos;
            }
        }
        return null;
    }


    private static boolean fits(ServerWorld w, BlockPos at) {
        if (!w.getBlockState(at.down()).isSolidBlock(w, at.down())) return false;
        for (int i = 0; i < 4; i++) if (!w.getBlockState(at.up(i)).getCollisionShape(w, at.up(i)).isEmpty()) return false;
        return w.getFluidState(at).isEmpty();
    }
}
