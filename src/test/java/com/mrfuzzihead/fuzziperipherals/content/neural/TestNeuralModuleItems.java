package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Shared test-only physical neural module item instances registered with the item registry once per test JVM so
 * ItemStack NBT serialization/deserialization round-trips exactly like production items.
 */
final class TestNeuralModuleItems {

    private static final int NEXT_ID_BASE = 292;

    static final ItemNeuralModule KINETIC_ITEM;
    static final ItemNeuralModule PERIPHERAL_BAY_ITEM;
    static final ItemNeuralModule NEURAL_LINK_ITEM;

    static {
        KINETIC_ITEM = new ItemNeuralModule(
            NeuralModuleItems.NEURAL_CONTROL_MODULE_ID,
            NeuralModuleItems.NEURAL_CONTROL_ITEM_NAME);
        PERIPHERAL_BAY_ITEM = new ItemNeuralModule(
            NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID,
            NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME);
        NEURAL_LINK_ITEM = new ItemNeuralModule(
            NeuralModuleItems.NEURAL_LINK_MODULE_ID,
            NeuralModuleItems.NEURAL_LINK_ITEM_NAME);
        register(KINETIC_ITEM, "fuzziperipherals:" + NeuralModuleItems.NEURAL_CONTROL_ITEM_NAME, NEXT_ID_BASE);
        register(
            PERIPHERAL_BAY_ITEM,
            "fuzziperipherals:" + NeuralModuleItems.PERIPHERAL_BAY_ITEM_NAME,
            NEXT_ID_BASE + 1);
        register(NEURAL_LINK_ITEM, "fuzziperipherals:" + NeuralModuleItems.NEURAL_LINK_ITEM_NAME, NEXT_ID_BASE + 2);
    }

    private TestNeuralModuleItems() {}

    static ItemStack neuralControlStack() {
        return new ItemStack(KINETIC_ITEM);
    }

    static ItemStack peripheralBayStack() {
        return new ItemStack(PERIPHERAL_BAY_ITEM);
    }

    static ItemStack neuralLinkStack() {
        return new ItemStack(NEURAL_LINK_ITEM);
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
            throw new AssertionError("could not register test neural module item: " + e, e);
        }
    }
}
