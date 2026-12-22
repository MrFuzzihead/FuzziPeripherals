package com.mrfuzzihead.fuzziperipherals.content.selector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

class ContainerItemSelectorTest {

    private static EntityPlayer player() {
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = new InventoryPlayer(null);
        player.capabilities = new PlayerCapabilities();
        return player;
    }

    @Test
    void ghostSlotsPlaceAndClearWithoutConsumingTheHeldStack() {
        TileItemSelector tile = new TileItemSelector();
        EntityPlayer player = player();
        ContainerItemSelector container = new ContainerItemSelector(player.inventory, tile);

        player.inventory.setItemStack(TestSelectorItems.stack(TestSelectorItems.STONE, 3));
        container.slotClick(0, 0, 0, player);
        assertEquals(1, tile.getDisplay(0).stackSize);
        assertEquals(3, player.inventory.getItemStack().stackSize);

        container.slotClick(1, 1, 0, player);
        assertNotNull(tile.getDisplay(1));
        assertEquals(3, player.inventory.getItemStack().stackSize);

        player.inventory.setItemStack(null);
        container.slotClick(0, 1, 0, player);
        assertNull(tile.getDisplay(0));
        container.slotClick(1, 0, 0, player);
        assertNull(tile.getDisplay(1));
    }

    @Test
    void creativeMiddleClickClonesDisplayToCursorAtMaxStackSize() {
        TileItemSelector tile = new TileItemSelector();
        EntityPlayer player = player();
        ContainerItemSelector container = new ContainerItemSelector(player.inventory, tile);
        tile.setDisplay(4, TestSelectorItems.stack(TestSelectorItems.STONE));

        player.capabilities.isCreativeMode = true;
        container.slotClick(4, 2, 3, player);
        assertNotNull(player.inventory.getItemStack());
        assertEquals(
            TestSelectorItems.STONE,
            player.inventory.getItemStack()
                .getItem());
        assertEquals(64, player.inventory.getItemStack().stackSize);
        assertEquals(1, tile.getDisplay(4).stackSize);

        // Keyboard pick-block (button 0, mode 3) uses the same path.
        player.inventory.setItemStack(null);
        container.slotClick(4, 0, 3, player);
        assertEquals(64, player.inventory.getItemStack().stackSize);

        // Existing cursor is not overwritten; empty slots and survival mode do nothing.
        player.inventory.setItemStack(TestSelectorItems.stack(TestSelectorItems.STICK, 2));
        container.slotClick(4, 2, 3, player);
        assertEquals(
            TestSelectorItems.STICK,
            player.inventory.getItemStack()
                .getItem());
        assertEquals(2, player.inventory.getItemStack().stackSize);
        player.inventory.setItemStack(null);
        container.slotClick(0, 2, 3, player);
        assertNull(player.inventory.getItemStack());

        player.capabilities.isCreativeMode = false;
        container.slotClick(4, 2, 3, player);
        assertNull(player.inventory.getItemStack());
    }

    @Test
    void shiftClickAndDragAndOtherModesAreBlocked() {
        TileItemSelector tile = new TileItemSelector();
        EntityPlayer player = player();
        ContainerItemSelector container = new ContainerItemSelector(player.inventory, tile);
        tile.setDisplay(0, TestSelectorItems.stack(TestSelectorItems.STONE));
        player.inventory.setItemStack(TestSelectorItems.stack(TestSelectorItems.STICK, 4));

        // Selector shift-click, hotbar swap, drop key, double-click collect and drag clicks.
        for (int[] click : new int[][] { { 0, 0, 1 }, { 0, 0, 2 }, { 0, 0, 4 }, { 0, 0, 5 }, { 0, 0, 6 } }) {
            assertNull(container.slotClick(click[0], click[1], click[2], player));
            assertEquals(
                TestSelectorItems.STONE,
                tile.getDisplay(0)
                    .getItem());
            assertEquals(
                TestSelectorItems.STICK,
                player.inventory.getItemStack()
                    .getItem());
            assertEquals(4, player.inventory.getItemStack().stackSize);
        }

        // Player inventory shift-click must not transfer into the selector.
        player.inventory.setInventorySlotContents(9, TestSelectorItems.stack(TestSelectorItems.APPLE, 5));
        assertNull(container.transferStackInSlot(player, 9));
        assertEquals(5, player.inventory.getStackInSlot(9).stackSize);
        container.slotClick(9, 0, 1, player);
        assertNotNull(player.inventory.getStackInSlot(9));
        assertNull(tile.getDisplay(1));

        assertFalse(container.canDragIntoSlot(container.getSlot(0)));
        assertTrue(container.canDragIntoSlot(container.getSlot(9)));
    }

    @Test
    void allSlotsUseSharedRowMajorCoordinatesAndGridVisibility() {
        TileItemSelector tile = new TileItemSelector();
        EntityPlayer player = player();
        ContainerItemSelector container = new ContainerItemSelector(player.inventory, tile);
        assertEquals(45, container.inventorySlots.size());

        for (int i = 0; i < TileItemSelector.SLOTS; i++) {
            Slot slot = container.getSlot(i);
            assertEquals(i, slot.slotNumber);
            assertEquals(ContainerItemSelector.SELECTOR_X + (i % 3) * 18, slot.xDisplayPosition);
            assertEquals(ContainerItemSelector.SELECTOR_Y + (i / 3) * 18, slot.yDisplayPosition);
            assertEquals(i, slot.getSlotIndex());
        }
        assertEquals(0, container.getGridSize());
        assertFalse(container.isSlotDisplayed(0));

        tile.setDisplay(0, TestSelectorItems.stack(TestSelectorItems.STONE));
        assertEquals(1, container.getGridSize());
        assertTrue(container.isSlotDisplayed(0));
        assertFalse(container.isSlotDisplayed(1));

        tile.setDisplay(1, TestSelectorItems.stack(TestSelectorItems.STONE));
        assertTrue(container.isSlotDisplayed(0));
        assertTrue(container.isSlotDisplayed(1));
        assertTrue(container.isSlotDisplayed(3));
        assertTrue(container.isSlotDisplayed(4));
        assertFalse(container.isSlotDisplayed(2));

        tile.setDisplay(8, TestSelectorItems.stack(TestSelectorItems.STONE));
        assertEquals(3, container.getGridSize());
        for (int i = 0; i < 9; i++) {
            assertTrue(container.isSlotDisplayed(i));
        }
    }

    @Test
    void selectorInventoryDecrStackAndSyncBehaveSafely() {
        TileItemSelector tile = new TileItemSelector();
        SelectorInventory inventory = new SelectorInventory(tile);
        tile.setDisplay(0, TestSelectorItems.stack(TestSelectorItems.STONE));

        assertNotNull(inventory.getStackInSlot(0));
        assertEquals("container.fuzziperipherals.item_selector", inventory.getInventoryName());
        assertFalse(inventory.hasCustomInventoryName());
        inventory.openInventory();
        inventory.closeInventory();
        inventory.markDirty();
        assertFalse(inventory.isUseableByPlayer(player()));
        assertFalse(inventory.isUseableByPlayer(null));
        inventory.setInventorySlotContents(1, TestSelectorItems.stack(TestSelectorItems.APPLE));
        assertEquals(
            TestSelectorItems.APPLE,
            tile.getDisplay(1)
                .getItem());

        ItemStack removed = inventory.decrStackSize(0, 1);
        assertNotNull(removed);
        assertEquals(1, removed.stackSize);
        assertNull(tile.getDisplay(0));
        assertNull(inventory.decrStackSize(0, 1));
        tile.setDisplay(2, TestSelectorItems.stack(TestSelectorItems.STONE));
        assertNull(inventory.decrStackSize(2, 0));
        assertNull(inventory.getStackInSlotOnClosing(0));
        assertEquals(9, inventory.getSizeInventory());
        assertEquals(1, inventory.getInventoryStackLimit());
        assertTrue(inventory.isItemValidForSlot(0, TestSelectorItems.stack(TestSelectorItems.APPLE)));

        EntityPlayer player = player();
        World world = mock(World.class);
        when(world.getTileEntity(0, 0, 0)).thenReturn(tile);
        tile.setWorldObj(world);
        when(player.getDistanceSq(0.5D, 0.5D, 0.5D)).thenReturn(1.0D);
        assertTrue(inventory.isUseableByPlayer(player));
    }

    @Test
    void containerAccessorsAndGhostSlotCapabilitiesAreEnforced() {
        TileItemSelector tile = new TileItemSelector();
        EntityPlayer player = player();
        ContainerItemSelector container = new ContainerItemSelector(player.inventory, tile);

        assertFalse(container.canInteractWith(null));
        assertFalse(container.canInteractWith(player));
        assertFalse(container.canDragIntoSlot(null));
        assertFalse(
            container.getSlot(0)
                .canTakeStack(player));
        assertEquals(
            1,
            container.getSlot(0)
                .getSlotStackLimit());
        assertTrue(container.canDragIntoSlot(container.getSlot(TileItemSelector.SLOTS)));
        assertNull(container.slotClick(-1, 0, 0, player));
        assertNull(container.slotClick(0, 2, 0, player));
        assertEquals(SelectorLayout.isDisplayed(0, 7), container.isSlotDisplayed(7));
    }

}
