package com.mrfuzzihead.fuzziperipherals.content.pocket;

import net.minecraft.item.Item;

import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;

/** Crafting item for the motion-detector pocket upgrade. */
public final class ItemMotionDetector extends Item {

    public ItemMotionDetector() {
        setUnlocalizedName("fuzziperipherals.motion_detector");
        setTextureName("fuzziperipherals:motion_detector");
        setMaxStackSize(16);
        setCreativeTab(ContentRegistry.CREATIVE_TAB);
    }
}
