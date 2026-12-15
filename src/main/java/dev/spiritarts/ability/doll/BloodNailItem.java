package dev.spiritarts.ability.doll;

import dev.spiritarts.registry.ModComponents;
import dev.spiritarts.registry.ModItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** A nail with someone's blood on it. Use it to pin them to your Straw Doll. Rusts into a plain Nail after 3 minutes. */
public class BloodNailItem extends Item {
    public BloodNailItem(Settings settings) { super(settings); }

    @Override
    public Text getName(ItemStack stack) {
        ModComponents.Blood b = stack.get(ModComponents.BLOOD);
        return b == null ? super.getName(stack) : Text.translatable("item.spiritarts.blood_nail.named", b.name());
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("item.spiritarts.blood_nail.tip").formatted(Formatting.GRAY));
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        ModComponents.Blood b = stack.get(ModComponents.BLOOD);
        if (!world.isClient && entity instanceof PlayerEntity p && (b == null || !DollRules.fresh(b.createdAt(), world.getTime()))) {
            p.getInventory().setStack(slot, new ItemStack(ModItems.NAIL, stack.getCount())); // rusted: just a nail now
        }
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        ModComponents.Blood b = stack.get(ModComponents.BLOOD);
        ItemStack doll = user.getOffHandStack();
        if (b == null || !doll.isOf(ModItems.STRAW_DOLL)) return TypedActionResult.pass(stack);
        if (!world.isClient && user instanceof ServerPlayerEntity sp) {
            doll.set(ModComponents.PINNED, b);
            stack.decrementUnlessCreative(1, sp);
            world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_GRASS_PLACE, SoundCategory.PLAYERS, 1f, 0.7f);
            sp.sendMessage(Text.translatable("message.spiritarts.doll.pinned", b.name()).formatted(Formatting.RED), true);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
