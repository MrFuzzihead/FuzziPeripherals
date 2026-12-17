package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/**
 * Resolves the single active neural slot. The default is the Baubles brain/head resolver; there is intentionally no
 * helmet or armor fallback. {@link #setActive(NeuralSlot)} is a test seam.
 */
public final class NeuralSlots {

    private static volatile NeuralSlot active = BaublesNeuralSlot.INSTANCE;

    private NeuralSlots() {}

    public static NeuralSlot active() {
        return active;
    }

    public static void setActive(NeuralSlot slot) {
        active = slot == null ? BaublesNeuralSlot.INSTANCE : slot;
    }

    public static boolean hasAvailableSlot() {
        NeuralSlot current = active;
        return current != null && current.isAvailable();
    }

    public static ItemStack worn(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        NeuralSlot current = active;
        if (current == null || !current.isAvailable()) {
            return null;
        }
        ItemStack stack = current.get(player);
        return stack != null && stack.getItem() instanceof ItemNeuralInterface ? stack : null;
    }

    public static boolean isWearing(EntityPlayer player) {
        return worn(player) != null;
    }

    public static void resetForTest() {
        active = BaublesNeuralSlot.INSTANCE;
        BaublesNeuralCompat.resetForTest();
    }
}
