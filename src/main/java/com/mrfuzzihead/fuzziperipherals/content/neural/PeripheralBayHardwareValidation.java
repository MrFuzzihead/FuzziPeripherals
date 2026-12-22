package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.item.ItemStack;

/** Shared physical bay-module item validation without exposing client or container details. */
final class PeripheralBayHardwareValidation {

    private PeripheralBayHardwareValidation() {}

    static boolean isBayModuleItem(ItemStack stack) {
        return stack != null && stack.stackSize == 1
            && NeuralModuleItems.PERIPHERAL_BAY_MODULE_ID.equals(NeuralModuleItems.moduleId(stack));
    }
}
