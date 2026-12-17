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

    /** Gojo-style blindfold: no protection, but it stops the Six Eyes overload (ClientSixEyes). Head slot. */
    public static final net.minecraft.registry.entry.RegistryEntry<net.minecraft.item.ArmorMaterial> BLINDFOLD_MATERIAL =
            net.minecraft.registry.Registry.registerReference(net.minecraft.registry.Registries.ARMOR_MATERIAL, dev.spiritarts.SpiritArts.id("blindfold"),
                    new net.minecraft.item.ArmorMaterial(java.util.Map.of(net.minecraft.item.ArmorItem.Type.HELMET, 0), 0,
                            net.minecraft.sound.SoundEvents.ITEM_ARMOR_EQUIP_LEATHER,
                            () -> net.minecraft.recipe.Ingredient.ofItems(net.minecraft.item.Items.STRING),
                            java.util.List.of(new net.minecraft.item.ArmorMaterial.Layer(dev.spiritarts.SpiritArts.id("blindfold"))), 0f, 0f));
    public static final Item BLINDFOLD = register("blindfold", new net.minecraft.item.ArmorItem(BLINDFOLD_MATERIAL,
            net.minecraft.item.ArmorItem.Type.HELMET, new Item.Settings().maxCount(1)));
    /** One of Sukuna's fingers (Vessel). Never craftable; at most 20 a world (FingerLedger). */
    public static final Item CURSED_FINGER = register("cursed_finger", new dev.spiritarts.item.CursedFingerItem(
            new Item.Settings().maxCount(1).rarity(net.minecraft.util.Rarity.EPIC).fireproof()));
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
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(BLINDFOLD));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(CURSED_FINGER));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.add(WHEEL_SEAL));
    }
}
