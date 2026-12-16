package com.mrfuzzihead.fuzziperipherals.content.glasses;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import baubles.api.BaubleType;
import baubles.api.expanded.IBaubleExpanded;

/** Glasses item variant that can also be equipped in the dedicated Baubles glasses slot. */
public final class ItemBaublesGlasses extends ItemGlasses implements IBaubleExpanded {

    @Override
    public String[] getBaubleTypes(ItemStack itemstack) {
        return new String[] { BaublesGlassesCompat.SLOT_TYPE };
    }

    @Override
    public BaubleType getBaubleType(ItemStack itemstack) {
        // IBaubleExpanded uses getBaubleTypes; the legacy type is not used for the glasses slot.
        return null;
    }

    @Override
    public void onWornTick(ItemStack itemstack, EntityLivingBase player) {}

    @Override
    public void onEquipped(ItemStack itemstack, EntityLivingBase player) {}

    @Override
    public void onUnequipped(ItemStack itemstack, EntityLivingBase player) {}

    @Override
    public boolean canEquip(ItemStack itemstack, EntityLivingBase player) {
        return true;
    }

    @Override
    public boolean canUnequip(ItemStack itemstack, EntityLivingBase player) {
        return true;
    }
}
