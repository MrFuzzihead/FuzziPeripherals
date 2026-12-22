package com.mrfuzzihead.fuzziperipherals.content.neural;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.FuzziPeripherals;
import com.mrfuzzihead.fuzziperipherals.content.binding.HeldHands;

/**
 * Server-authoritative owner validation and GUI wiring for the Neural Module Bay. The held neural stack identity is
 * passed through the FML GUI open arguments so client and server containers resolve the same physical item.
 */
public final class NeuralModuleBayService {

    /** Unique FML GUI id; the integer args carry x=main inventory slot index or OFFHAND_SLOT. */
    public static final int GUI_ID = 51;
    public static final int OFFHAND_SLOT = -2;

    private NeuralModuleBayService() {}

    public static boolean isEnabled() {
        return Config.coreEnabled && Config.adaptersEnabled && Config.neuralEnabled;
    }

    public static boolean canModify(EntityPlayer player, ItemStack stack) {
        if (!isEnabled() || player == null || stack == null || player.worldObj == null || player.isDead) {
            return false;
        }
        if (!(stack.getItem() instanceof ItemNeuralInterface) || stack.stackSize != 1) {
            return false;
        }
        UUID owner = NeuralNbt.getOwner(stack);
        return owner != null && player.getUniqueID() != null && owner.equals(player.getUniqueID());
    }

    public static boolean isHeldReference(EntityPlayer player, ItemStack stack) {
        if (player == null || stack == null) {
            return false;
        }
        if (player.getHeldItem() == stack || player.getCurrentEquippedItem() == stack) {
            return true;
        }
        if (HeldHands.main(player)
            .getStack() == stack
            || HeldHands.off(player)
                .getStack() == stack) {
            return true;
        }
        InventoryPlayer inventory = player.inventory;
        if (inventory != null) {
            if (inventory.getCurrentItem() == stack) {
                return true;
            }
            if (inventory.mainInventory != null && inventory.currentItem >= 0
                && inventory.currentItem < inventory.mainInventory.length
                && inventory.mainInventory[inventory.currentItem] == stack) {
                return true;
            }
        }
        return false;
    }

    public static int resolveHeldSlot(EntityPlayer player, ItemStack stack) {
        if (player == null || stack == null || !isHeldReference(player, stack)) {
            return -1;
        }
        InventoryPlayer inventory = player.inventory;
        if (inventory != null && inventory.mainInventory != null) {
            for (int i = 0; i < inventory.mainInventory.length; i++) {
                if (inventory.mainInventory[i] == stack) {
                    return i;
                }
            }
        }
        if (HeldHands.off(player)
            .getStack() == stack) {
            return OFFHAND_SLOT;
        }
        return -1;
    }

    public static boolean isStackOwnedByPlayer(EntityPlayer player, ItemStack target) {
        if (player == null || target == null) {
            return false;
        }
        if (isHeldReference(player, target)) {
            return true;
        }
        InventoryPlayer inventory = player.inventory;
        if (inventory != null) {
            if (containsIdentity(inventory.mainInventory, target)) {
                return true;
            }
            if (containsIdentity(inventory.armorInventory, target)) {
                return true;
            }
        }
        return NeuralSlots.worn(player) == target;
    }

    public static boolean tryOpen(EntityPlayer player, ItemStack stack) {
        if (player == null || stack == null || player.worldObj == null || player.worldObj.isRemote) {
            return false;
        }
        if (!isEnabled() || !(stack.getItem() instanceof ItemNeuralInterface) || stack.stackSize != 1) {
            auditDenied(player, "invalid-or-unowned");
            return false;
        }
        UUID owner = NeuralNbt.getOwner(stack);
        if (owner == null) {
            if (player.isSneaking()) {
                return false;
            }
            if (!NeuralHostManager.ensureOwnedBy(player, stack)) {
                auditDenied(player, "claim-denied");
                return false;
            }
            markPlayerInventoryDirty(player);
            player.addChatMessage(
                new ChatComponentText("Neural Interface claimed by " + player.getCommandSenderName() + "."));
            owner = NeuralNbt.getOwner(stack);
        }
        if (owner == null || player.getUniqueID() == null
            || !owner.equals(player.getUniqueID())
            || !canModify(player, stack)) {
            com.mrfuzzihead.fuzziperipherals.FuzziPeripherals.LOG
                .info("[module-bay] denied enabled={} owner={} player={}", isEnabled(), owner, player.getUniqueID());
            auditDenied(player, "invalid-or-unowned");
            player.addChatMessage(new ChatComponentText("You do not own this Neural Interface."));
            return false;
        }
        int slot = resolveHeldSlot(player, stack);
        if (slot < 0 && slot != OFFHAND_SLOT) {
            auditDenied(player, "wrong-slot");
            player.addChatMessage(
                new ChatComponentText("Hold the claimed Neural Interface in either hand to open the module bay."));
            return false;
        }
        player.openGui(FuzziPeripherals.instance, GUI_ID, player.worldObj, slot, 0, 0);
        return true;
    }

    public static ContainerNeuralModuleBay createServerContainer(EntityPlayer player, int slotIndex) {
        if (!isEnabled() || player == null || player.worldObj == null || player.worldObj.isRemote) {
            return null;
        }
        ItemStack stack = stackAt(player, slotIndex);
        if (stack == null || !canModify(player, stack)) {
            return null;
        }
        if (resolveHeldSlot(player, stack) != slotIndex) {
            return null;
        }
        return new ContainerNeuralModuleBay(player, stack, slotIndex);
    }

    /**
     * Resolves the client-side stack for the GUI open payload. Ownership and holding rules remain authoritative on
     * the server; the client only needs the local item reference to construct/render the container and may have a
     * stale copy of newly claimed NBT.
     */
    public static ItemStack resolveClientStack(EntityPlayer player, int slotIndex) {
        if (!isEnabled() || player == null || player.worldObj == null) {
            return null;
        }
        ItemStack stack = stackAt(player, slotIndex);
        if (stack == null || !(stack.getItem() instanceof ItemNeuralInterface)) {
            stack = player.getHeldItem();
        }
        if (stack == null || !(stack.getItem() instanceof ItemNeuralInterface) || stack.stackSize != 1) {
            return null;
        }
        return stack;
    }

    public static ContainerNeuralModuleBay createClientContainer(EntityPlayer player, ItemStack target) {
        if (!isEnabled() || player == null
            || player.worldObj == null
            || target == null
            || !(target.getItem() instanceof ItemNeuralInterface)
            || target.stackSize != 1) {
            return null;
        }
        return new ContainerNeuralModuleBay(player, target);
    }

    static ItemStack stackAt(EntityPlayer player, int slotIndex) {
        if (player == null || player.inventory == null || player.inventory.mainInventory == null) {
            return null;
        }
        if (slotIndex == OFFHAND_SLOT) {
            return HeldHands.off(player)
                .getStack();
        }
        if (slotIndex < 0 || slotIndex >= player.inventory.mainInventory.length) {
            return null;
        }
        return player.inventory.mainInventory[slotIndex];
    }

    private static boolean containsIdentity(ItemStack[] stacks, ItemStack target) {
        if (stacks == null || target == null) {
            return false;
        }
        for (ItemStack stack : stacks) {
            if (stack == target) {
                return true;
            }
        }
        return false;
    }

    private static void markPlayerInventoryDirty(EntityPlayer player) {
        if (player == null || player.inventory == null) {
            return;
        }
        player.inventory.markDirty();
        if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
            net.minecraft.entity.player.EntityPlayerMP mp = (net.minecraft.entity.player.EntityPlayerMP) player;
            if (mp.inventoryContainer != null) {
                mp.inventoryContainer.detectAndSendChanges();
            }
        }
    }

    private static void auditDenied(EntityPlayer player, String detail) {
        UUID id = player == null ? null : player.getUniqueID();
        NeuralHostManager.auditDenied(id, "module-bay-denied", detail);
    }
}
