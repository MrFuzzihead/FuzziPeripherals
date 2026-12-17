package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Helmet-slot implementation for the first glasses item. */
public final class HelmetGlassesSlot implements GlassesSlot {

    public static final HelmetGlassesSlot INSTANCE = new HelmetGlassesSlot();

    private HelmetGlassesSlot() {}

    @Override
    public ItemStack get(EntityPlayer player) {
        if (player == null || player.inventory == null) {
            return null;
        }
        return player.inventory.armorInventory[3];
    }

    @Override
    public void set(EntityPlayer player, ItemStack stack) {
        if (player == null || player.inventory == null) {
            return;
        }
        player.inventory.armorInventory[3] = stack;
    }

    @Override
    public String getName() {
        return "helmet";
    }
}
