package dev.spiritarts.ability.soul;

import fuzs.alltheheads.init.ModRegistry;
import fuzs.alltheheads.world.item.component.headtype.HeadType;
import fuzs.alltheheads.world.level.block.entity.MobHeadBlockEntity;
import net.minecraft.block.AbstractSkullBlock;
import net.minecraft.block.SkullBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.Optional;

/**
 * Mob heads for Idle Transfiguration. Most heads come from All the Heads (Fuzss, MPL-2.0); the six mobs vanilla
 * already has heads for use the vanilla items.
 */
public final class Heads {
    private Heads() {}

    private static final Map<EntityType<?>, Item> VANILLA = Map.of(
            EntityType.ZOMBIE, Items.ZOMBIE_HEAD, EntityType.SKELETON, Items.SKELETON_SKULL,
            EntityType.CREEPER, Items.CREEPER_HEAD, EntityType.PIGLIN, Items.PIGLIN_HEAD,
            EntityType.WITHER_SKELETON, Items.WITHER_SKELETON_SKULL, EntityType.ENDER_DRAGON, Items.DRAGON_HEAD);
    private static final Map<SkullBlock.SkullType, EntityType<?>> VANILLA_BLOCKS = Map.of(
            SkullBlock.Type.ZOMBIE, EntityType.ZOMBIE, SkullBlock.Type.SKELETON, EntityType.SKELETON,
            SkullBlock.Type.CREEPER, EntityType.CREEPER, SkullBlock.Type.PIGLIN, EntityType.PIGLIN,
            SkullBlock.Type.WITHER_SKELETON, EntityType.WITHER_SKELETON, SkullBlock.Type.DRAGON, EntityType.ENDER_DRAGON);

    /** The head this mob turns into, if any mod or vanilla has one. */
    public static Optional<ItemStack> headFor(ServerWorld world, Entity e) {
        Registry<HeadType> reg = world.getRegistryManager().get(ModRegistry.HEAD_REGISTRY_KEY);
        var match = reg.streamEntries().filter(r -> r.value().matches(e))
                .max(java.util.Comparator.comparingInt(r -> r.registryKey().getValue().getPath().length()));
        if (match.isPresent()) {
            ItemStack stack = new ItemStack(ModRegistry.MOB_HEAD_ITEM.value());
            stack.set(ModRegistry.HEAD_TYPE_DATA_COMPONENT_TYPE.value(), match.get());
            return Optional.of(stack);
        }
        Item v = VANILLA.get(e.getType());
        return v == null ? Optional.empty() : Optional.of(new ItemStack(v));
    }

    /** The mob a head item holds. */
    public static Optional<EntityType<?>> typeOf(ItemStack stack) {
        RegistryEntry<HeadType> type = stack.get(ModRegistry.HEAD_TYPE_DATA_COMPONENT_TYPE.value());
        if (type != null) return Optional.of(type.value().getEntityType());
        return VANILLA.entrySet().stream().filter(en -> stack.isOf(en.getValue())).map(Map.Entry::getKey).findFirst();
    }

    /** The mob a placed head holds. */
    public static Optional<EntityType<?>> typeOf(ServerWorld world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof MobHeadBlockEntity m && m.getHeadType() != null) {
            return Optional.of(m.getHeadType().value().getEntityType());
        }
        if (world.getBlockState(pos).getBlock() instanceof AbstractSkullBlock s) {
            return Optional.ofNullable(VANILLA_BLOCKS.get(s.getSkullType()));
        }
        return Optional.empty();
    }
}
