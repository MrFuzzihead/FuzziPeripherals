package com.mrfuzzihead.fuzziperipherals.content.pocket;

import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.pocket.IPocketAccess;
import dan200.computercraft.api.pocket.IPocketUpgrade;

/** Pocket upgrade that reports the holder's movement and look changes as events. */
public final class PocketMotionUpgrade implements IPocketUpgrade {

    public static final int UPGRADE_ID = 21;

    @Override
    public int getUpgradeID() {
        return UPGRADE_ID;
    }

    @Override
    public String getUnlocalisedAdjective() {
        return "upgrade.fuzziperipherals.motion_detector.adjective";
    }

    @Override
    public ItemStack getCraftingItem() {
        return Config.pocketMotionDetectorEnabled && PocketMotionContent.motionDetector != null
            ? new ItemStack(PocketMotionContent.motionDetector)
            : null;
    }

    @Override
    public IPeripheral createPeripheral(IPocketAccess access) {
        return new PocketMotionPeripheral();
    }

    @Override
    public void update(IPocketAccess access, IPeripheral peripheral) {
        if (peripheral instanceof PocketMotionPeripheral) {
            ((PocketMotionPeripheral) peripheral).update(access.getEntity());
        }
    }
}
