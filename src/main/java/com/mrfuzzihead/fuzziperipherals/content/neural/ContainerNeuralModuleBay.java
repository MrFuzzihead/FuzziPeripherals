package com.mrfuzzihead.fuzziperipherals.content.neural;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** Owner-only Neural Module Bay container: module slots, bay hardware slots and player inventory. */
public final class ContainerNeuralModuleBay extends Container {

    public static final int MODULE_X = 8;
    public static final int MODULE_Y = 20;
    public static final int BAY_X = 8;
    public static final int INVENTORY_X = 8;
    public static final int HOTBAR_Y_OFFSET = 58;
    private static final int COLUMN_STEP = 18;

    private final EntityPlayer player;
    private final int slotIndex;
    private ItemStack targetStack;
    private final NeuralModuleBayInventory inventory;
    private final int moduleSlots;
    private final int baySlots;
    private final int moduleColumns;
    private final int bayY;
    private final int inventoryY;
    private final int hotbarY;

    public ContainerNeuralModuleBay(EntityPlayer player, ItemStack targetStack) {
        this(player, targetStack, NeuralModuleBayService.resolveHeldSlot(player, targetStack));
    }

    public ContainerNeuralModuleBay(EntityPlayer player, ItemStack targetStack, int slotIndex) {
        if (player == null || targetStack == null) {
            throw new IllegalArgumentException("Neural Module Bay needs a player and neural item stack");
        }
        this.player = player;
        this.slotIndex = slotIndex;
        this.targetStack = targetStack;
        this.moduleSlots = NeuralModuleBayInventory.moduleSlotCount();
        this.baySlots = NeuralModuleBayInventory.baySlotCount();
        this.moduleColumns = Math.max(1, Math.min(9, moduleSlots));
        int moduleRows = (moduleSlots + moduleColumns - 1) / moduleColumns;
        this.bayY = MODULE_Y + moduleRows * COLUMN_STEP + 12;
        this.inventoryY = bayY + COLUMN_STEP + 14;
        this.hotbarY = inventoryY + HOTBAR_Y_OFFSET;
        this.inventory = new NeuralModuleBayInventory(targetStack, player.worldObj, new Runnable() {

            @Override
            public void run() {
                markPlayerInventoryDirty();
            }
        });

        for (int i = 0; i < moduleSlots; i++) {
            addSlotToContainer(
                new BaySlot(
                    inventory,
                    i,
                    MODULE_X + (i % moduleColumns) * COLUMN_STEP,
                    MODULE_Y + (i / moduleColumns) * COLUMN_STEP));
        }
        int bayColumns = Math.max(1, Math.min(9, baySlots));
        for (int i = 0; i < baySlots; i++) {
            addSlotToContainer(
                new BaySlot(
                    inventory,
                    moduleSlots + i,
                    BAY_X + (i % bayColumns) * COLUMN_STEP,
                    bayY + (i / bayColumns) * COLUMN_STEP));
        }

        InventoryPlayer playerInventory = player.inventory;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(
                    new Slot(
                        playerInventory,
                        col + row * 9 + 9,
                        INVENTORY_X + col * COLUMN_STEP,
                        inventoryY + row * COLUMN_STEP));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInventory, col, INVENTORY_X + col * COLUMN_STEP, hotbarY));
        }
    }

    public NeuralModuleBayInventory getBayInventory() {
        return inventory;
    }

    public ItemStack getTargetStack() {
        syncServerTarget();
        return targetStack;
    }

    public int getModuleSlotCount() {
        return moduleSlots;
    }

    public int getBaySlotCount() {
        return baySlots;
    }

    public int getModuleColumns() {
        return moduleColumns;
    }

    public int getBayY() {
        return bayY;
    }

    public int getInventoryY() {
        return inventoryY;
    }

    public int getHotbarY() {
        return hotbarY;
    }

    public boolean isBaySlotEnabled() {
        return inventory.isBayInstalled();
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        if (playerIn == null) {
            return false;
        }
        if (playerIn.worldObj != null && playerIn.worldObj.isRemote) {
            // Server-side SlotClick still validates owner/hold state; client may have stale claimed NBT.
            return targetStack != null && targetStack.getItem() instanceof ItemNeuralInterface
                && targetStack.stackSize == 1;
        }
        ItemStack live = syncServerTarget();
        if (live == null || !(live.getItem() instanceof ItemNeuralInterface) || live.stackSize != 1) {
            return false;
        }
        return NeuralModuleBayService.canModify(playerIn, live)
            && NeuralModuleBayService.isStackOwnedByPlayer(playerIn, live);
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
        if (slotIndex < 0 && slotIndex != NeuralModuleBayService.OFFHAND_SLOT) {
            return targetStack;
        }
        ItemStack live = NeuralModuleBayService.stackAt(player, slotIndex);
        if (live == null || !(live.getItem() instanceof ItemNeuralInterface)) {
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
        if (index < moduleSlots + baySlots) {
            if (!mergeItemStack(stack, moduleSlots + baySlots, inventorySlots.size(), true)) {
                return null;
            }
        } else {
            boolean moved = false;
            if (inventory.isItemValidForSlot(0, stack)) {
                moved = mergeItemStack(stack, 0, moduleSlots, false);
            }
            if (!moved) {
                for (int bay = 0; bay < baySlots && !moved; bay++) {
                    if (inventory.isItemValidForSlot(moduleSlots + bay, stack)) {
                        moved = mergeItemStack(stack, moduleSlots + bay, moduleSlots + bay + 1, false);
                    }
                }
            }
            if (!moved) {
                return null;
            }
        }
        // Module and hardware stacks move as whole single items; explicitly remove the source entry so client
        // prediction compacts ordered slots the same way as the server.
        if (index < moduleSlots + baySlots) {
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

        BaySlot(NeuralModuleBayInventory inventoryIn, int index, int x, int y) {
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
