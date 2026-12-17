package com.mrfuzzihead.fuzziperipherals.api.glasses;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Fixed-Computer binding stored on a glasses item.
 *
 * <p>
 * The binding is the ComputerCraft computer id plus the item's terminal id. The terminal id lives in the OPA-shaped
 * {@link TerminalId} tag; the computer id lives in its own tag so unbinding never destroys the terminal identity.
 * Nothing is keyed by item-stack identity or block position.
 * </p>
 */
public final class ComputerBinding {

    public static final String BOUND_COMPUTER_TAG = "fuzziperipherals_bound_computer";

    private ComputerBinding() {}

    /** @return the bound computer id, or 0 when unbound or invalid */
    public static int getComputerId(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return 0;
        }
        NBTTagCompound root = stack.getTagCompound();
        if (!root.hasKey(BOUND_COMPUTER_TAG)) {
            return 0;
        }
        int computerId = root.getInteger(BOUND_COMPUTER_TAG);
        return computerId > 0 ? computerId : 0;
    }

    public static boolean isBound(ItemStack stack) {
        return getComputerId(stack) > 0;
    }

    /**
     * Bind an item to a computer id. A missing terminal id gets a fresh one so the pair is always complete.
     *
     * @throws IllegalArgumentException when the computer id is not positive
     */
    public static void bind(ItemStack stack, int computerId) {
        if (stack == null) {
            throw new IllegalArgumentException("Cannot bind a null item stack");
        }
        if (computerId <= 0) {
            throw new IllegalArgumentException("Computer id must be positive");
        }
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        root.setInteger(BOUND_COMPUTER_TAG, computerId);
        if (TerminalId.get(stack) <= 0L) {
            TerminalId.set(stack, TerminalId.random());
        }
    }

    /** Remove the fixed-Computer binding. The terminal identity survives. */
    public static void clear(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return;
        }
        NBTTagCompound root = stack.getTagCompound();
        root.removeTag(BOUND_COMPUTER_TAG);
        if (root.hasNoTags()) {
            stack.setTagCompound(null);
        }
    }
}
