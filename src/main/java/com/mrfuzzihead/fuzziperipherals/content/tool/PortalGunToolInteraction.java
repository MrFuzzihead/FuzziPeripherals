package com.mrfuzzihead.fuzziperipherals.content.tool;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;

import com.mrfuzzihead.fuzziperipherals.Config;

import cpw.mods.fml.common.Loader;
import portalgun.common.core.EntityHelper;
import portalgun.common.item.ItemPortalGun;

/** Optional PortalGun support for the Tool Manipulator. */
public final class PortalGunToolInteraction {

    public static final int BLUE = 1;
    public static final int ORANGE = 2;

    interface Shooter {

        boolean shoot(FakePlayer player, ItemStack stack, int portal);
    }

    private PortalGunToolInteraction() {}

    public static boolean isAvailable() {
        if (!Config.toolHostAllowPortalGun) {
            return false;
        }
        try {
            return Loader.isModLoaded("PortalGun");
        } catch (RuntimeException | LinkageError ignored) {
            // Plain JUnit runs without FML's launch class loader.
            return false;
        }
    }

    public static boolean isPortalGun(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemPortalGun;
    }

    public static boolean shoot(FakePlayer player, ItemStack stack, int portal) {
        return isPortalGun(stack) && EntityHelper.shootPortal(player, stack, portal);
    }

    static boolean shootWith(Shooter shooter, FakePlayer player, ItemStack stack, int portal) {
        return isPortalGun(stack) && shooter.shoot(player, stack, portal);
    }
}
