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
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import java.util.List;

/**
 * Straw Doll's drawback: the off hand holds the hammer or the doll, alone, and nothing else. The swap-hands key (F)
 * flips between them; the other is stashed (a flag on SpiritData, plus the doll's pinned link). Fixed every tick, so
 * swapping, dropping, dying or emptying the slot can't get rid of them, and they can never be copied.
 * Abilities can require one of the two ({@code requires_offhand}); cycling and the HUD follow what's out.
 */
public final class OffhandLock {
    public static final Identifier DRAWBACK = SpiritArts.id("offhand_doll");

    public enum Action { KEEP, REPLACE, MOVE_OUT, SWAP_BACK }

    private OffhandLock() {}

    /**
     * @param offIsWanted the off hand holds the item that should be out
     * @param offIsOther  the off hand holds the other locked item (the stashed one)
     * @param mainIsLocked the main hand holds either locked item
     */
    public static Action fix(boolean offEmpty, boolean offIsWanted, boolean offIsOther, int offCount, boolean mainIsLocked) {
        if (mainIsLocked && !offIsWanted) return Action.SWAP_BACK;
        if (offIsWanted) return offCount == 1 ? Action.KEEP : Action.REPLACE;
        return offEmpty || offIsOther ? Action.REPLACE : Action.MOVE_OUT;
    }

    /** An ability's off-hand requirement ({@code null} = none) against the item id in the off hand. */
    public static boolean usable(String required, String offhand) {
        return required == null || required.isEmpty() || required.equals(offhand);
    }

    /** The next usable ability after {@code current}, wrapping; {@code current} itself if nothing else is usable. */
    public static int nextUsable(int current, List<Boolean> usable) {
        int n = usable.size();
        for (int step = 1; step <= n; step++) {
            int i = Math.floorMod(current + step, n);
            if (usable.get(i)) return i;
        }
        return current;
    }

    public static int firstUsable(List<Boolean> usable) {
        for (int i = 0; i < usable.size(); i++) if (usable.get(i)) return i;
        return 0;
    }

    public static boolean applies(ServerPlayerEntity p) {
        ResolvedTechnique t = TechniqueManager.techniqueOf(p);
        return t != null && t.hasDrawback(DRAWBACK);
    }

    private static boolean locked(ItemStack s) { return s.isOf(ModItems.STRAW_DOLL) || s.isOf(ModItems.HAMMER); }

    private static ItemStack wanted(SpiritData data) {
        if (data.hammerOut()) return new ItemStack(ModItems.HAMMER);
        ItemStack doll = new ItemStack(ModItems.STRAW_DOLL);
        if (data.stashedPin() != null) doll.set(ModComponents.PINNED, data.stashedPin());
        return doll;
    }

    /** F: put the other item out. Refused while the doll screen is open. */
    public static void swap(ServerPlayerEntity p) {
        if (Resonance.picking(p)) return;
        SpiritData data = SpiritEnergy.get(p);
        ItemStack off = p.getOffHandStack();
        if (off.isOf(ModItems.STRAW_DOLL)) data.setStashedPin(off.get(ModComponents.PINNED));
        data.setHammerOut(!data.hammerOut());
        p.setStackInHand(Hand.OFF_HAND, wanted(data));
        var ability = TechniqueManager.techniqueOf(p);
        if (ability != null) data.setSelectedAbility(firstUsable(TechniqueManager.usableAbilities(p, ability)));
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(),
                data.hammerOut() ? SoundEvents.ITEM_ARMOR_EQUIP_IRON.value() : SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(),
                SoundCategory.PLAYERS, 0.8f, 1.2f);
        SpiritEnergy.sync(p);
    }

    public static void tick(ServerPlayerEntity p) {
        if (p.isSpectator() || !p.isAlive()) return;
        var inv = p.getInventory();
        if (!applies(p)) {
            for (int i = 0; i < inv.size(); i++) if (locked(inv.getStack(i))) inv.setStack(i, ItemStack.EMPTY);
            return;
        }
        SpiritData data = SpiritEnergy.get(p);
        var wantedItem = data.hammerOut() ? ModItems.HAMMER : ModItems.STRAW_DOLL;
        var otherItem = data.hammerOut() ? ModItems.STRAW_DOLL : ModItems.HAMMER;
        ItemStack off = p.getOffHandStack(), main = p.getMainHandStack();
        switch (fix(off.isEmpty(), off.isOf(wantedItem), off.isOf(otherItem), off.getCount(), locked(main))) {
            case SWAP_BACK -> {
                ItemStack keep = locked(main) ? off : main;
                p.setStackInHand(Hand.MAIN_HAND, locked(keep) ? ItemStack.EMPTY : keep);
                p.setStackInHand(Hand.OFF_HAND, wanted(data));
            }
            case MOVE_OUT -> {
                ItemStack out = off.copy();
                p.setStackInHand(Hand.OFF_HAND, wanted(data));
                if (!inv.insertStack(out)) p.dropItem(out, false);
            }
            case REPLACE -> {
                if (off.isOf(ModItems.STRAW_DOLL) && off.get(ModComponents.PINNED) != null && !data.hammerOut())
                    data.setStashedPin(off.get(ModComponents.PINNED));
                p.setStackInHand(Hand.OFF_HAND, wanted(data));
            }
            case KEEP -> {}
        }
        // The only hammer or doll is the one in the off hand.
        for (int i = 0; i < inv.main.size(); i++) if (locked(inv.main.get(i))) inv.main.set(i, ItemStack.EMPTY);
        for (int i = 0; i < inv.armor.size(); i++) if (locked(inv.armor.get(i))) inv.armor.set(i, ItemStack.EMPTY);
        if (locked(p.currentScreenHandler.getCursorStack())) p.currentScreenHandler.setCursorStack(ItemStack.EMPTY);
    }

    /** A hammer or doll on the ground (dropped, or from a death) just vanishes; its owner gets theirs back. */
    public static void cleanUp(Entity e) {
        if (e instanceof ItemEntity item && locked(item.getStack())) e.discard();
    }

    /** Id of the off-hand item, for {@link #usable}. */
    public static String offhandId(net.minecraft.entity.player.PlayerEntity p) {
        return Registries.ITEM.getId(p.getOffHandStack().getItem()).toString();
    }
}
