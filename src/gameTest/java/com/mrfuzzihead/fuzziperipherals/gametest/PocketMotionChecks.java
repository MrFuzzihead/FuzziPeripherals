package com.mrfuzzihead.fuzziperipherals.gametest;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketMotionContent;
import com.mrfuzzihead.fuzziperipherals.content.pocket.PocketMotionUpgrade;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.pocket.IPocketAccess;
import dan200.computercraft.api.pocket.IPocketUpgrade;
import dan200.computercraft.shared.pocket.PocketUpgrades;

/** Registration checks for the motion-detector pocket upgrade. */
final class PocketMotionChecks {

    private PocketMotionChecks() {}

    static void run() {
        GameTestChecks.check("pocket motion: module loaded", ModuleRegistry.isLoaded("pocket_motion"));
        GameTestChecks.check("pocket motion: item exists", PocketMotionContent.motionDetector != null);
        IPeripheral peripheral = null;
        IPocketUpgrade upgrade = PocketUpgrades.getUpgrade(PocketMotionUpgrade.UPGRADE_ID);
        GameTestChecks.check("pocket motion: upgrade registered", upgrade != null);
        if (upgrade != null) {
            peripheral = upgrade.createPeripheral(new IPocketAccess() {

                @Override
                public World getWorld() {
                    return null;
                }

                @Override
                public Entity getEntity() {
                    return null;
                }

                @Override
                public ItemStack getStack() {
                    return null;
                }

                @Override
                public NBTTagCompound getUpgradeNBTData() {
                    return new NBTTagCompound();
                }

                @Override
                public void updateUpgradeNBTData() {}

                @Override
                public void invalidatePeripheral() {}
            });
        }
        GameTestChecks.check(
            "pocket motion: peripheral type",
            peripheral != null && "motion_detector".equals(peripheral.getType()));
        GameTestChecks
            .check("pocket motion: no methods", peripheral != null && peripheral.getMethodNames().length == 0);
    }
}
