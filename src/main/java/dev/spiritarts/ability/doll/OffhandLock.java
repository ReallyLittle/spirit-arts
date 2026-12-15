package dev.spiritarts.ability.doll;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.registry.ModComponents;
import dev.spiritarts.registry.ModItems;
import dev.spiritarts.technique.TechniqueManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

/**
 * Straw Doll's drawback: the doll always sits in the off hand, alone. Fixed every tick, so swapping, dropping, dying
 * or emptying the slot can't get rid of it, and it can never be copied.
 */
public final class OffhandLock {
    public static final Identifier DRAWBACK = SpiritArts.id("offhand_doll");

    public enum Action { KEEP, REPLACE, MOVE_OUT, SWAP_BACK }

    private OffhandLock() {}

    public static Action fix(boolean offEmpty, boolean offIsDoll, int offCount, boolean mainIsDoll) {
        if (mainIsDoll && !offIsDoll) return Action.SWAP_BACK;
        if (offIsDoll) return offCount == 1 ? Action.KEEP : Action.REPLACE;
        return offEmpty ? Action.REPLACE : Action.MOVE_OUT;
    }

    public static boolean applies(ServerPlayerEntity p) {
        ResolvedTechnique t = TechniqueManager.techniqueOf(p);
        return t != null && t.hasDrawback(DRAWBACK);
    }

    public static void tick(ServerPlayerEntity p) {
        if (p.isSpectator() || !p.isAlive()) return;
        var inv = p.getInventory();
        if (!applies(p)) {
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(ModItems.STRAW_DOLL)) inv.setStack(i, ItemStack.EMPTY);
            return;
        }
        ItemStack off = p.getOffHandStack(), main = p.getMainHandStack();
        switch (fix(off.isEmpty(), off.isOf(ModItems.STRAW_DOLL), off.getCount(), main.isOf(ModItems.STRAW_DOLL))) {
            case SWAP_BACK -> {
                ItemStack doll = main.copyWithCount(1);
                p.setStackInHand(Hand.MAIN_HAND, off);
                p.setStackInHand(Hand.OFF_HAND, doll);
            }
            case MOVE_OUT -> {
                ItemStack out = off.copy();
                p.setStackInHand(Hand.OFF_HAND, new ItemStack(ModItems.STRAW_DOLL));
                if (!inv.insertStack(out)) p.dropItem(out, false);
            }
            case REPLACE -> {
                ItemStack doll = new ItemStack(ModItems.STRAW_DOLL);
                if (off.get(ModComponents.PINNED) != null) doll.set(ModComponents.PINNED, off.get(ModComponents.PINNED));
                p.setStackInHand(Hand.OFF_HAND, doll);
            }
            case KEEP -> {}
        }
        // The only doll is the one in the off hand.
        for (int i = 0; i < inv.main.size(); i++) if (inv.main.get(i).isOf(ModItems.STRAW_DOLL)) inv.main.set(i, ItemStack.EMPTY);
        for (int i = 0; i < inv.armor.size(); i++) if (inv.armor.get(i).isOf(ModItems.STRAW_DOLL)) inv.armor.set(i, ItemStack.EMPTY);
        if (p.currentScreenHandler.getCursorStack().isOf(ModItems.STRAW_DOLL)) p.currentScreenHandler.setCursorStack(ItemStack.EMPTY);
    }

    /** A doll on the ground (dropped, or from a death) just vanishes; its owner gets theirs back. */
    public static void cleanUp(Entity e) {
        if (e instanceof ItemEntity item && item.getStack().isOf(ModItems.STRAW_DOLL)) e.discard();
    }
}
