package com.mrfuzzihead.fuzziperipherals.content.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import cpw.mods.fml.common.registry.GameRegistry;

class TicketMachineTest {

    @BeforeAll
    static void registerTileEntity() {
        GameRegistry.registerTileEntity(TileTicketMachine.class, "fuzziperipherals:test_ticket_machine");
    }

    @Test
    void exposesThreeSlotsAndOutputExtraction() {
        TileTicketMachine tile = new TileTicketMachine();
        assertEquals(3, tile.getSizeInventory());
        assertTrue(tile.canExtractItem(TileTicketMachine.SLOT_OUTPUT, new ItemStack(new Item()), 0));
        assertFalse(tile.canExtractItem(TileTicketMachine.SLOT_PAPER, new ItemStack(new Item()), 0));
    }

    @Test
    void readsOwnerFromNbt() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("owner", "Tester");
        tag.setString("ownerId", "00000000-0000-0000-0000-000000000001");

        TileTicketMachine loaded = new TileTicketMachine();
        loaded.readFromNBT(tag);

        assertEquals("Tester", loaded.getOwnerName());
        assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000001"), loaded.getOwnerId());
    }

    @Test
    void dropsAndClearsContents() {
        TileTicketMachine tile = new TileTicketMachine();
        tile.setInventorySlotContents(TileTicketMachine.SLOT_PAPER, new ItemStack(new Item(), 2));
        assertEquals(
            1,
            tile.dropContents()
                .size());
        assertNull(tile.getStackInSlot(TileTicketMachine.SLOT_PAPER));
    }
}
