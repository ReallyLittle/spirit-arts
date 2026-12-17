package dev.spiritarts.client;

import fuzs.alltheheads.init.ModRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;

/**
 * Draws a technique/ability icon. Most icons are GUI sprites; two kinds are real items instead:
 * {@code namespace:item/<item>} draws that item (e.g. {@code minecraft:item/piglin_head}), and an
 * {@code alltheheads:...} id draws that All the Heads mob head (e.g. {@code alltheheads:minecraft/enderman}).
 */
public final class IconDraw {
    private IconDraw() {}

    public static void draw(DrawContext ctx, Identifier icon, int x, int y) {
        ItemStack item = itemFor(icon);
        if (item != null) ctx.drawItem(item, x, y);
        else ctx.drawGuiTexture(icon, x, y, 16, 16);
    }

    private static ItemStack itemFor(Identifier icon) {
        if (icon.getPath().startsWith("item/")) {
            var item = Registries.ITEM.get(Identifier.of(icon.getNamespace(), icon.getPath().substring(5)));
            return new ItemStack(item);
        }
        if (icon.getNamespace().equals("alltheheads")) {
            var world = MinecraftClient.getInstance().world;
            if (world == null) return null;
            var reg = world.getRegistryManager().getOptional(ModRegistry.HEAD_REGISTRY_KEY).orElse(null);
            var entry = reg == null ? null : reg.getEntry(RegistryKey.of(ModRegistry.HEAD_REGISTRY_KEY, icon)).orElse(null);
            if (entry == null) return null;
            ItemStack stack = new ItemStack(ModRegistry.MOB_HEAD_ITEM.value());
            stack.set(ModRegistry.HEAD_TYPE_DATA_COMPONENT_TYPE.value(), entry);
            return stack;
        }
        return null;
    }
}
