package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;

/** Owner-independent held-item GUI service for configuring a Peripheral Bay module's hardware slots. */
public final class PeripheralBayItemService {

    public static final int GUI_ID = 52;
    public static final int OFFHAND_SLOT = NeuralModuleBayService.OFFHAND_SLOT;

    private PeripheralBayItemService() {}

    public static boolean isEnabled() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled;
    }

    public static boolean canModify(EntityPlayer player, ItemStack stack) {
        return isEnabled() && player != null
            && stack != null
            && player.worldObj != null
            && !player.isDead
            && PeripheralBayHardwareValidation.isBayModuleItem(stack);
    }

    public static int resolveHeldSlot(EntityPlayer player, ItemStack stack) {
        if (player == null || stack == null || !NeuralModuleBayService.isHeldReference(player, stack)) {
            return -1;
        }
        if (player.inventory != null && player.inventory.mainInventory != null) {
            for (int i = 0; i < player.inventory.mainInventory.length; i++) {
                if (player.inventory.mainInventory[i] == stack) {
                    return i;
                }
            }
        }
        if (com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands.off(player)
            .getStack() == stack) {
            return OFFHAND_SLOT;
        }
        return -1;
    }

    public static boolean tryOpen(EntityPlayer player, ItemStack stack) {
        if (player == null || stack == null || player.worldObj == null || player.worldObj.isRemote) {
            return false;
        }
        if (!canModify(player, stack)) {
            com.mrfuzzihead.fuzziperipherals.FuzziPeripherals.LOG
                .info("[peripheral-bay] deny enabled={} stack={}", isEnabled(), stack == null ? null : stack.getItem());
            return false;
        }
        int slot = resolveHeldSlot(player, stack);
        com.mrfuzzihead.fuzziperipherals.FuzziPeripherals.LOG
            .info("[peripheral-bay] open slot={} offhand={}", slot, slot == OFFHAND_SLOT);
        if (slot < 0 && slot != OFFHAND_SLOT) {
            player.addChatMessage(
                new net.minecraft.util.ChatComponentText(
                    "Hold the Peripheral Bay in either hand to open its hardware slots."));
            return false;
        }
        player.openGui(FuzziPeripherals.instance, GUI_ID, player.worldObj, slot, 0, 0);
        return true;
    }

    public static ContainerPeripheralBayItem createServerContainer(EntityPlayer player, int slotIndex) {
        if (!isEnabled() || player == null || player.worldObj == null || player.worldObj.isRemote) {
            return null;
        }
        ItemStack stack = stackAt(player, slotIndex);
        if (!canModify(player, stack) || resolveHeldSlot(player, stack) != slotIndex) {
            return null;
        }
        return new ContainerPeripheralBayItem(player, stack);
    }

    public static ItemStack resolveClientStack(EntityPlayer player, int slotIndex) {
        if (!isEnabled() || player == null || player.worldObj == null) {
            return null;
        }
        ItemStack stack = stackAt(player, slotIndex);
        if (!PeripheralBayHardwareValidation.isBayModuleItem(stack)) {
            stack = player.getHeldItem();
        }
        return PeripheralBayHardwareValidation.isBayModuleItem(stack) ? stack : null;
    }

    private static ItemStack stackAt(EntityPlayer player, int slotIndex) {
        if (player == null || player.inventory == null || player.inventory.mainInventory == null) {
            return null;
        }
        if (slotIndex == OFFHAND_SLOT) {
            return com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands.off(player)
                .getStack();
        }
        if (slotIndex < 0 || slotIndex >= player.inventory.mainInventory.length) {
            return null;
        }
        return player.inventory.mainInventory[slotIndex];
    }
}
