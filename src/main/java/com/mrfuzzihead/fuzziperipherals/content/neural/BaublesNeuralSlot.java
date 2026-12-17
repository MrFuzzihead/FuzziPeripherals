package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Baubles brain/head slot implementation; never touches the vanilla armor/helmet slot. */
public final class BaublesNeuralSlot implements NeuralSlot {

    public static final BaublesNeuralSlot INSTANCE = new BaublesNeuralSlot();

    private BaublesNeuralSlot() {}

    @Override
    public ItemStack get(EntityPlayer player) {
        return BaublesNeuralCompat.getNeural(player);
    }

    @Override
    public void set(EntityPlayer player, ItemStack stack) {
        BaublesNeuralCompat.setNeural(player, stack);
    }

    @Override
    public String getName() {
        return BaublesNeuralCompat.advertisedSlotType();
    }

    @Override
    public boolean isAvailable() {
        return BaublesNeuralCompat.hasNeuralSlot();
    }
}
