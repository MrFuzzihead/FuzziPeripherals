package com.mrfuzzihead.fuzziperipherals.content.binding;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import xonin.backhand.api.core.BackhandUtils;
import xonin.backhand.api.core.IBackhandPlayer;

/**
 * Optional GTNH Backhand API bridge. This class is only loaded when Backhand is present; callers guard it through
 * the mod-loaded check in {@link HeldHands}. The dependency is dev-only at build time, so the published mod still has
 * no hard Backhand requirement.
 */
final class BackhandHands {

    private static final Set<Class<? extends Item>> PRIORITY_REGISTERED = new HashSet<>();

    private BackhandHands() {}

    static ItemStack offhand(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        return BackhandUtils.getOffhandItem(player);
    }

    static ItemStack mainhand(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        if (BackhandUtils.isUsingOffhand(player)) {
            return ((IBackhandPlayer) player).getMainhandItem();
        }
        return player.getCurrentEquippedItem();
    }

    static boolean isUsingOffhand(EntityPlayer player) {
        return player != null && BackhandUtils.isUsingOffhand(player);
    }

    static void setOffhand(EntityPlayer player, ItemStack stack) {
        if (player != null) {
            BackhandUtils.setPlayerOffhandItem(player, stack);
        }
    }

    static void registerOffhandPriority(Class<? extends Item> itemClass) {
        if (itemClass == null) {
            return;
        }
        synchronized (PRIORITY_REGISTERED) {
            if (PRIORITY_REGISTERED.add(itemClass)) {
                BackhandUtils.addOffhandPriorityItem(itemClass);
            }
        }
    }
}
