package com.mrfuzzihead.fuzziperipherals.content.selector;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Test-only registered items so selector unit tests can exercise real ItemStack NBT and item-table lookup. */
final class TestSelectorItems {

    static final Item STONE;
    static final Item STICK;
    static final Item APPLE;

    static {
        STONE = new Item().setUnlocalizedName("selector_test_stone");
        STICK = new Item().setUnlocalizedName("selector_test_stick");
        APPLE = new Item().setUnlocalizedName("selector_test_apple");
        register(STONE, "fuzziperipherals:selector_test_stone", 310);
        register(STICK, "fuzziperipherals:selector_test_stick", 311);
        register(APPLE, "fuzziperipherals:selector_test_apple", 312);
    }

    private TestSelectorItems() {}

    static ItemStack stack(Item item) {
        return new ItemStack(item);
    }

    static ItemStack stack(Item item, int count) {
        return new ItemStack(item, count);
    }

    private static void register(Item item, String name, int fallbackId) {
        if (Item.getIdFromItem(item) > 0) {
            return;
        }
        if (Item.itemRegistry.getObject(name) != null) {
            return;
        }
        try {
            java.lang.reflect.Method addRaw = Item.itemRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            addRaw.setAccessible(true);
            addRaw.invoke(Item.itemRegistry, fallbackId, name, item);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("could not register test selector item: " + e, e);
        }
    }
}
