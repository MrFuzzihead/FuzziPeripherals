package com.mrfuzzihead.fuzziperipherals.content.pocket;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/** Crafting item for the motion-detector pocket upgrade. */
public final class ItemMotionDetector extends Item {

    public ItemMotionDetector() {
        setUnlocalizedName("fuzziperipherals.motion_detector");
        setTextureName("fuzziperipherals:motion_detector");
        setMaxStackSize(16);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("item.fuzziperipherals.motion_detector.tooltip"));
    }
}
