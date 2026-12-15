package dev.spiritarts.ability.doll;

import dev.spiritarts.registry.ModComponents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Nobara's doll. Lives locked in the off hand ({@link OffhandLock}); a pinned piece links its owner. */
public class StrawDollItem extends Item {
    public StrawDollItem(Settings settings) { super(settings); }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        ModComponents.Blood pinned = stack.get(ModComponents.PINNED);
        tooltip.add(pinned == null
                ? Text.translatable("item.spiritarts.straw_doll.empty").formatted(Formatting.GRAY)
                : Text.translatable("item.spiritarts.straw_doll.pinned", pinned.name()).formatted(Formatting.RED));
    }
}
