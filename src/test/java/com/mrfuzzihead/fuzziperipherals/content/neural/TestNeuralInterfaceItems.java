package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Shared test-only Neural Interface item registered once per unit-test JVM so MobNeuralSlot's
 * {@code ItemStack.loadItemStackFromNBT} round-trips exactly like production item serialization.
 */
final class TestNeuralInterfaceItems {

    private static final int FALLBACK_ID = 300;
    static final ItemNeuralInterface ITEM;

    static {
        ITEM = new ItemNeuralInterface();
        register(ITEM, "fuzziperipherals:test_neural_interface_slot", FALLBACK_ID);
    }

    private TestNeuralInterfaceItems() {}

    static ItemStack stack() {
        return new ItemStack(ITEM);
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
            throw new AssertionError("could not register test neural interface item: " + e, e);
        }
    }
}
