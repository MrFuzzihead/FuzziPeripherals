package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import baubles.api.BaubleType;
import baubles.api.expanded.IBaubleExpanded;

/** Baubles variant advertising the assigned brain slot, or the head fallback when no brain slot exists. */
public final class ItemBaublesNeuralInterface extends ItemNeuralInterface implements IBaubleExpanded {

    @Override
    public String[] getBaubleTypes(ItemStack stack) {
        return new String[] { BaublesNeuralCompat.advertisedSlotType() };
    }

    @Override
    public BaubleType getBaubleType(ItemStack stack) {
        return null;
    }

    @Override
    public void onWornTick(ItemStack stack, EntityLivingBase player) {}

    @Override
    public void onEquipped(ItemStack stack, EntityLivingBase player) {}

    @Override
    public void onUnequipped(ItemStack stack, EntityLivingBase player) {}

    @Override
    public boolean canEquip(ItemStack stack, EntityLivingBase player) {
        return true;
    }

    @Override
    public boolean canUnequip(ItemStack stack, EntityLivingBase player) {
        return true;
    }
}
