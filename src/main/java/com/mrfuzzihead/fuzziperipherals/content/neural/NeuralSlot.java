package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Equipment-slot abstraction for the neural interface Brain bauble. No helmet/armor fallback exists. */
public interface NeuralSlot {

    ItemStack get(EntityPlayer player);

    void set(EntityPlayer player, ItemStack stack);

    String getName();

    default boolean isAvailable() {
        return true;
    }
}
