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
    public static final Item BLOOD_NAIL = register("blood_nail", new BloodNailItem(new Item.Settings().maxCount(16)));

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, SpiritArts.id(name), item);
    }

    public static void init() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(NAIL));
    }
}
