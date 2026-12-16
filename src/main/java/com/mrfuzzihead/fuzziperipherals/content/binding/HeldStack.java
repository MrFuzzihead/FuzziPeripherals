package com.mrfuzzihead.fuzziperipherals.content.binding;

import net.minecraft.item.ItemStack;

/** A held item stack together with the hand that holds it. */
public final class HeldStack {

    private final HeldHand hand;
    private final ItemStack stack;

    public HeldStack(HeldHand hand, ItemStack stack) {
        this.hand = hand == null ? HeldHand.MAIN_HAND : hand;
        this.stack = stack;
    }

    public HeldHand getHand() {
        return hand;
    }

    public ItemStack getStack() {
        return stack;
    }

    public boolean isEmpty() {
        return stack == null;
    }
}
