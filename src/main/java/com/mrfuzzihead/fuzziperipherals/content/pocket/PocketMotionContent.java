package com.mrfuzzihead.fuzziperipherals.content.pocket;

import net.minecraft.item.Item;

import cpw.mods.fml.common.registry.GameRegistry;

/** Registration for the optional motion-detector pocket upgrade. */
public final class PocketMotionContent {

    public static Item motionDetector;

    private PocketMotionContent() {}

    public static void register() {
        if (motionDetector != null) {
            return;
        }
        motionDetector = new ItemMotionDetector();
        GameRegistry.registerItem(motionDetector, "motion_detector");
    }
}
