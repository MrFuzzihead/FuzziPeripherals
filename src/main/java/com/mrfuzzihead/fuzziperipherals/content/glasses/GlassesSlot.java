package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Equipment-slot abstraction so glasses can move from the helmet slot to Baubles later. */
public interface GlassesSlot {

    ItemStack get(EntityPlayer player);

    void set(EntityPlayer player, ItemStack stack);

    String getName();
}
