package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** Hardware-slot container for a held Peripheral Bay module item. */
public final class ContainerPeripheralBayItem extends Container {

    public static final int BAY_X = 8;
    public static final int BAY_Y = 20;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 58;
    public static final int HOTBAR_Y = 116;

    private final EntityPlayer player;
    private final int slotIndex;
    private ItemStack targetStack;
    private final PeripheralBayItemInventory inventory;
    private final int baySlots;

    public ContainerPeripheralBayItem(EntityPlayer player, ItemStack targetStack) {
        this(player, targetStack, PeripheralBayItemService.resolveHeldSlot(player, targetStack));
    }

    public ContainerPeripheralBayItem(EntityPlayer player, ItemStack targetStack, int slotIndex) {
        if (player == null || targetStack == null) {
            throw new IllegalArgumentException("Peripheral Bay container needs a player and bay item stack");
        }
        this.player = player;
        this.slotIndex = slotIndex;
        this.targetStack = targetStack;
        this.inventory = new PeripheralBayItemInventory(targetStack, player.worldObj, new Runnable() {

            @Override
            public void run() {
                markPlayerInventoryDirty();
            }
        });
        this.baySlots = inventory.getBaySlotCount();
        for (int i = 0; i < baySlots; i++) {
            addSlotToContainer(new BaySlot(inventory, i, BAY_X + (i % 9) * 18, BAY_Y + (i / 9) * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(
                    new Slot(player.inventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
        }
    }

    public PeripheralBayItemInventory getBayInventory() {
        return inventory;
    }

    public ItemStack getTargetStack() {
        syncServerTarget();
        return targetStack;
    }

    public int getBaySlotCount() {
        return baySlots;
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        if (playerIn == null) {
            return false;
        }
        if (playerIn.worldObj != null && playerIn.worldObj.isRemote) {
            return PeripheralBayHardwareValidation.isBayModuleItem(targetStack);
        }
        ItemStack live = syncServerTarget();
        if (!PeripheralBayHardwareValidation.isBayModuleItem(live)) {
            return false;
        }
        int heldSlot = PeripheralBayItemService.resolveHeldSlot(playerIn, live);
        boolean held = heldSlot >= 0 || heldSlot == PeripheralBayItemService.OFFHAND_SLOT;
        return held && PeripheralBayItemService.canModify(playerIn, live);
    }

    @Override
    public ItemStack slotClick(int slotId, int clickedButton, int mode, EntityPlayer player) {
        ItemStack result = super.slotClick(slotId, clickedButton, mode, player);
        if (player instanceof EntityPlayerMP) {
            syncServerTarget();
            // Send the authoritative slot changes before processClickWindow enables isChangingQuantityOnly, which
            // otherwise suppresses slot packets and relies entirely on client-side prediction.
            detectAndSendChanges();
        }
        return result;
    }

    @Override
    public void detectAndSendChanges() {
        syncServerTarget();
        super.detectAndSendChanges();
    }

    /**
     * The server use-item packet replaces the held inventory slot with a fresh stack copy after item callbacks run.
     * Containers therefore resolve the live held slot and rebind the NBT inventory instead of holding the orphaned
     * pre-copy stack reference.
     */
    private ItemStack syncServerTarget() {
        if (player == null || targetStack == null || player.worldObj == null || player.worldObj.isRemote) {
            return targetStack;
        }
        if (slotIndex < 0 && slotIndex != PeripheralBayItemService.OFFHAND_SLOT) {
            return targetStack;
        }
        ItemStack live = PeripheralBayItemService.stackAt(player, slotIndex);
        if (!PeripheralBayHardwareValidation.isBayModuleItem(live)) {
            return null;
        }
        if (live != targetStack) {
            targetStack = live;
            inventory.rebindTarget(live);
        }
        return targetStack;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index) {
        if (!canInteractWith(playerIn)) {
            return null;
        }
        Slot slot = index >= 0 && index < inventorySlots.size() ? (Slot) inventorySlots.get(index) : null;
        if (slot == null || !slot.getHasStack()) {
            return null;
        }
        ItemStack stack = slot.getStack();
        ItemStack result = stack.copy();
        if (index < baySlots) {
            if (!mergeItemStack(stack, baySlots, inventorySlots.size(), true)) {
                return null;
            }
        } else {
            if (!inventory.isItemValidForSlot(index - baySlots, stack) || !mergeItemStack(stack, 0, baySlots, false)) {
                return null;
            }
        }
        if (index < baySlots) {
            inventory.decrStackSize(slot.getSlotIndex(), 1);
        } else {
            slot.putStack(null);
        }
        slot.onSlotChanged();
        return result;
    }

    private void markPlayerInventoryDirty() {
        if (player == null || player.inventory == null) {
            return;
        }
        player.inventory.markDirty();
    }

    private final class BaySlot extends Slot {

        BaySlot(PeripheralBayItemInventory inventoryIn, int index, int x, int y) {
            super(inventoryIn, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return stack == null || inventory.isItemValidForSlot(getSlotIndex(), stack);
        }

        @Override
        public int getSlotStackLimit() {
            return 1;
        }
    }
}
