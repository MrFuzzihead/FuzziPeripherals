package com.mrfuzzihead.fuzziperipherals.content.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerPlayerInterface extends Container {

    public static final int CARD_X = 16;
    public static final int CARD_Y = 20;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 84;
    public static final int HOTBAR_Y = 142;

    private final PlayerInterfaceTile tile;

    public ContainerPlayerInterface(EntityPlayer player, PlayerInterfaceTile tile) {
        this.tile = tile;
        PermissionCardInventory cards = new PermissionCardInventory(tile);

        for (int i = 0; i < PlayerInterfaceTile.CARD_SLOTS; i++) {
            addSlotToContainer(new Slot(cards, i, CARD_X + i * 18, CARD_Y) {

                @Override
                public boolean isItemValid(ItemStack stack) {
                    return stack == null || stack.getItem() instanceof ItemPermissionCard;
                }

                @Override
                public int getSlotStackLimit() {
                    return 1;
                }
            });
        }

        InventoryPlayer inventory = player.inventory;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(
                    new Slot(inventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(inventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
        }
    }

    public PlayerInterfaceTile getTile() {
        return tile;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tile.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack result = null;
        Slot slot = index >= 0 && index < inventorySlots.size() ? (Slot) inventorySlots.get(index) : null;
        if (slot == null || !slot.getHasStack()) {
            return null;
        }
        ItemStack stack = slot.getStack();
        result = stack.copy();
        if (index < PlayerInterfaceTile.CARD_SLOTS) {
            if (!mergeItemStack(stack, PlayerInterfaceTile.CARD_SLOTS, inventorySlots.size(), true)) {
                return null;
            }
        } else if (stack.getItem() instanceof ItemPermissionCard) {
            if (!mergeItemStack(stack, 0, PlayerInterfaceTile.CARD_SLOTS, false)) {
                return null;
            }
        } else {
            return null;
        }
        if (stack.stackSize == 0) {
            slot.putStack(null);
        } else {
            slot.onSlotChanged();
        }
        return result;
    }
}
