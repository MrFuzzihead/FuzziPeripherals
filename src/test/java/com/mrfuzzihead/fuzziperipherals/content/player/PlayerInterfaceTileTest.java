package com.mrfuzzihead.fuzziperipherals.content.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.registry.GameRegistry;
import dan200.computercraft.api.peripheral.IComputerAccess;

class PlayerInterfaceTileTest {

    @BeforeAll
    static void registerTileEntity() {
        GameRegistry.registerTileEntity(PlayerInterfaceTile.class, "fuzziperipherals:test_player_interface");
    }

    @Test
    void cardsAndSidesAreStored() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        ItemStack card = card(new GameProfile(UUID.randomUUID(), "Alice"), Items.paper);
        tile.setCard(2, card);
        tile.setInputSide(ForgeDirection.NORTH);
        tile.setOutputSide(ForgeDirection.SOUTH);

        assertSame(card, tile.getCard(2));
        assertEquals(ForgeDirection.NORTH, tile.getInputSide());
        assertEquals(ForgeDirection.SOUTH, tile.getOutputSide());
    }

    @Test
    void sidesSurviveNbt() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        tile.setInputSide(ForgeDirection.NORTH);
        tile.setOutputSide(ForgeDirection.SOUTH);

        NBTTagCompound tag = new NBTTagCompound();
        tile.writeToNBT(tag);

        PlayerInterfaceTile loaded = new PlayerInterfaceTile();
        loaded.readFromNBT(tag);
        assertEquals(ForgeDirection.NORTH, loaded.getInputSide());
        assertEquals(ForgeDirection.SOUTH, loaded.getOutputSide());
    }

    @Test
    void findsTheCardForTheMatchingOwner() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        GameProfile profile = new GameProfile(UUID.randomUUID(), "Alice");
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getGameProfile()).thenReturn(profile);
        assertNull(tile.getCardFor(player));

        ItemStack card = card(profile, new ItemPermissionCard());
        tile.setCard(0, card);
        assertSame(card, tile.getCardFor(player));

        EntityPlayer other = mock(EntityPlayer.class);
        when(other.getGameProfile()).thenReturn(new GameProfile(UUID.randomUUID(), "Bob"));
        assertNull(tile.getCardFor(other));
    }

    @Test
    void containerCardSlotsRejectNonPermissionCards() {
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = mock(net.minecraft.entity.player.InventoryPlayer.class);
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        ContainerPlayerInterface container = new ContainerPlayerInterface(player, tile);

        Slot cardSlot = (Slot) container.inventorySlots.get(0);
        assertTrue(cardSlot.isItemValid(new ItemStack(new ItemPermissionCard())));
        assertFalse(cardSlot.isItemValid(new ItemStack(Items.paper)));
    }

    @Test
    void containerShiftClickMovesACardIntoTheCardRow() {
        EntityPlayer player = mock(EntityPlayer.class);
        InventoryPlayer inventory = mock(InventoryPlayer.class);
        player.inventory = inventory;
        when(inventory.getStackInSlot(9)).thenReturn(new ItemStack(new ItemPermissionCard()));
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        ContainerPlayerInterface container = new ContainerPlayerInterface(player, tile);

        ItemStack moved = container.transferStackInSlot(player, PlayerInterfaceTile.CARD_SLOTS);
        assertNotNull(moved);
        assertNotNull(tile.getCard(0));
    }

    @Test
    void tileHasNoLocalInventoryWithoutAStandingPlayer() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        assertEquals(0, tile.getSizeInventory());
        assertNull(tile.getStackInSlot(0));
        assertFalse(tile.hasCustomInventoryName());
        tile.openInventory();
        tile.closeInventory();
    }

    @Test
    void standingPlayerFiresOnAndOffEvents() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        IComputerAccess computer = mock(IComputerAccess.class);
        tile.attach(computer);

        GameProfile profile = new GameProfile(UUID.randomUUID(), "Alice");
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getGameProfile()).thenReturn(profile);
        player.inventory = mock(InventoryPlayer.class);

        tile.setStandingPlayer(player);
        verify(computer).queueEvent(
            eq("player_on"),
            aryEq(
                new Object[] { "Alice", profile.getId()
                    .toString() }));
        tile.setStandingPlayer(null);
        verify(computer).queueEvent(
            eq("player_off"),
            aryEq(
                new Object[] { "Alice", profile.getId()
                    .toString() }));

        tile.detach(computer);
        tile.setStandingPlayer(player);
        org.mockito.Mockito.verifyNoMoreInteractions(computer);
    }

    @Test
    void detachedComputerDoesNotReceiveEvents() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        IComputerAccess computer = mock(IComputerAccess.class);
        tile.attach(computer);
        tile.detach(computer);

        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getGameProfile()).thenReturn(new GameProfile(UUID.randomUUID(), "Alice"));
        player.inventory = mock(InventoryPlayer.class);
        tile.setStandingPlayer(player);

        verify(computer, org.mockito.Mockito.never())
            .queueEvent(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any(Object[].class));
    }

    @Test
    void localInventoryDelegatesOnlyWhilePlayerIsStanding() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.getGameProfile()).thenReturn(new GameProfile(UUID.randomUUID(), "Alice"));
        InventoryPlayer inventory = mock(InventoryPlayer.class);
        when(inventory.getSizeInventory()).thenReturn(36);
        when(inventory.getInventoryStackLimit()).thenReturn(64);
        player.inventory = inventory;

        tile.setStandingPlayer(player);
        assertEquals(36, tile.getSizeInventory());
        assertEquals(64, tile.getInventoryStackLimit());
        assertEquals("Alice", tile.getInventoryName());
        verify(inventory).markDirty();

        tile.setStandingPlayer(null);
        assertEquals(0, tile.getSizeInventory());
    }

    private static ItemStack card(GameProfile profile, net.minecraft.item.Item item) {
        ItemStack stack = new ItemStack(item);
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound profileTag = new NBTTagCompound();
        NBTUtil.func_152460_a(profileTag, profile);
        tag.setTag(ItemPermissionCard.TAG_PROFILE, profileTag);
        stack.setTagCompound(tag);
        return stack;
    }
}
