package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.doll.BloodNailItem;
import dev.spiritarts.ability.doll.StrawDollItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModItems {
    private ModItems() {}

    public static final Item NAIL = register("nail", new Item(new Item.Settings()));
    public static final Item STRAW_DOLL = register("straw_doll", new StrawDollItem(new Item.Settings().maxCount(1)));
    /** Only drawn above a Mahoraga's Wheel user's head; never in a creative tab. */
    public static final Item WHEEL = register("wheel", new Item(new Item.Settings().maxCount(1)));
    public static final Item WHEEL_SEAL = register("wheel_seal", new dev.spiritarts.item.WheelSealItem(new Item.Settings().maxCount(16)));
    /** Nobara's hammer: Straw Doll's other locked off-hand item. A focus, not a weapon. */
    public static final Item HAMMER = register("hammer", new Item(new Item.Settings().maxCount(1)));
    public static final Item BLOOD_NAIL = register("blood_nail", new BloodNailItem(new Item.Settings().maxCount(16)));

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, SpiritArts.id(name), item);
    }

    public static void init() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(NAIL));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.add(WHEEL_SEAL));
    }
}
