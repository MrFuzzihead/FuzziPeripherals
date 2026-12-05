package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

class ContainerItemSelectorTest {

    @Test
    void ghostSlotClickSetsWithoutConsumingTheHeldStack() {
        TileItemSelector tile = new TileItemSelector();
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = new InventoryPlayer(null);
        ContainerItemSelector container = new ContainerItemSelector(player.inventory, tile);

        player.inventory.setItemStack(new ItemStack(Blocks.stone, 3));
        container.slotClick(0, 0, 0, player);

        assertEquals(1, tile.getDisplay(0).stackSize);
        assertEquals(3, player.inventory.getItemStack().stackSize);

        player.inventory.setItemStack(null);
        container.slotClick(0, 0, 0, player);
        assertNull(tile.getDisplay(0));
    }

    @Test
    void ghostSlotsDoNotShiftIntoThePlayerInventory() {
        TileItemSelector tile = new TileItemSelector();
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = new InventoryPlayer(null);
        ContainerItemSelector container = new ContainerItemSelector(player.inventory, tile);
        tile.setDisplay(0, new ItemStack(Blocks.stone));

        assertNull(container.transferStackInSlot(player, 0));
    }
}
