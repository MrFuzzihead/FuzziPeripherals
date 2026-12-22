package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

/**
 * Explicit stable mapping between physical neural module item registry names and neural module IDs. Module storage,
 * definitions and the module bay reject stacks whose item mapping or stack size does not match the required module.
 */
public final class NeuralModuleItems {

    public static final String NEURAL_CONTROL_MODULE_ID = "fuzziperipherals:neural_control";
    public static final String NEURAL_CONTROL_ITEM_NAME = "neural_control_chip";
    public static final String PERIPHERAL_BAY_MODULE_ID = "fuzziperipherals:peripheral_bay";
    public static final String PERIPHERAL_BAY_ITEM_NAME = "peripheral_bay";
    public static final String NEURAL_LINK_MODULE_ID = "fuzziperipherals:neural_link";
    public static final String NEURAL_LINK_ITEM_NAME = "neural_link";

    private static final Map<String, String> ITEM_NAME_BY_MODULE_ID;

    static {
        Map<String, String> mapping = new LinkedHashMap<>();
        mapping.put(NEURAL_CONTROL_MODULE_ID, NEURAL_CONTROL_ITEM_NAME);
        mapping.put(PERIPHERAL_BAY_MODULE_ID, PERIPHERAL_BAY_ITEM_NAME);
        mapping.put(NEURAL_LINK_MODULE_ID, NEURAL_LINK_ITEM_NAME);
        ITEM_NAME_BY_MODULE_ID = Collections.unmodifiableMap(mapping);
    }

    private NeuralModuleItems() {}

    public static boolean isKnownMapping(String moduleId, String registryItemName) {
        return moduleId != null && registryItemName != null
            && registryItemName.equals(ITEM_NAME_BY_MODULE_ID.get(moduleId));
    }

    public static String expectedItemName(String moduleId) {
        return moduleId == null ? null : ITEM_NAME_BY_MODULE_ID.get(moduleId);
    }

    /** Returns the stable module ID for a valid physical module item stack, or null. */
    public static String moduleId(ItemStack stack) {
        if (stack == null || stack.getItem() == null || stack.stackSize <= 0) {
            return null;
        }
        if (!(stack.getItem() instanceof ItemNeuralModule)) {
            return null;
        }
        ItemNeuralModule item = (ItemNeuralModule) stack.getItem();
        String moduleId = item.getModuleId();
        if (!isKnownMapping(moduleId, item.getRegistryItemName())) {
            return null;
        }
        if (!NeuralModuleId.isValid(moduleId)) {
            return null;
        }
        if (hasMalformedBayNbt(stack, moduleId)) {
            return null;
        }
        return moduleId;
    }

    /** Whether this exact stack is a valid size-1 physical item for the expected module ID. */
    public static boolean matchesModule(ItemStack stack, String expectedModuleId) {
        if (stack == null || expectedModuleId == null || stack.stackSize != 1) {
            return false;
        }
        return expectedModuleId.equals(moduleId(stack));
    }

    /** Whether the stack is any recognized size-1 physical neural module item. */
    public static boolean isModuleItem(ItemStack stack) {
        return stack != null && stack.stackSize == 1 && moduleId(stack) != null;
    }

    private static boolean hasMalformedBayNbt(ItemStack stack, String moduleId) {
        if (!PERIPHERAL_BAY_MODULE_ID.equals(moduleId)) {
            return false;
        }
        return !PeripheralBayStorage.isStructurallyValid(stack);
    }
}
