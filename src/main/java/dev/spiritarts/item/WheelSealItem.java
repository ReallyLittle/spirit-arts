package dev.spiritarts.item;

import dev.spiritarts.adapt.Adaptation;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Locks one fully finished adaptation so it survives death. Used up only when a lock succeeds. */
public class WheelSealItem extends Item {
    public WheelSealItem(Settings settings) { super(settings); }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user instanceof ServerPlayerEntity sp) {
            if (!Adaptation.has(sp)) {
                sp.sendMessage(Text.translatable("message.spiritarts.wheel.not_yours").formatted(Formatting.RED), true);
                return TypedActionResult.fail(stack);
            }
            Adaptation.sendList(sp, true);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, java.util.List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("item.spiritarts.wheel_seal.tooltip").formatted(Formatting.GRAY));
    }
}
