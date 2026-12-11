package com.mrfuzzihead.fuzziperipherals.content.player;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;

import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;

import dan200.computercraft.api.lua.LuaException;

class PlayerAccessTest {

    @Test
    void cardFlagsAreCheckedAtOperationTime() throws Exception {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        GameProfile profile = new GameProfile(UUID.randomUUID(), "Alice");
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getGameProfile()).thenReturn(profile);

        ItemStack card = new ItemStack(new ItemPermissionCard());
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound profileTag = new NBTTagCompound();
        NBTUtil.func_152460_a(profileTag, profile);
        tag.setTag(ItemPermissionCard.TAG_PROFILE, profileTag);
        tag.setBoolean(ItemPermissionCard.TAG_GET_STACKS, true);
        card.setTagCompound(tag);
        tile.setCard(0, card);

        PlayerAccess access = PlayerAccess.remote(tile, player);
        access.requireRead();
        assertThrows(LuaException.class, access::requireWithdraw);

        tag.setBoolean(ItemPermissionCard.TAG_GET_STACKS, false);
        assertThrows(LuaException.class, access::requireRead);

        tile.setCard(0, null);
        assertThrows(LuaException.class, access::requireRead);
    }

    @Test
    void multipleCardsUseTheUnionOfTheirFlags() throws Exception {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        GameProfile profile = new GameProfile(UUID.randomUUID(), "Alice");
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getGameProfile()).thenReturn(profile);

        ItemStack read = card(profile, true, false, false);
        ItemStack withdraw = card(profile, false, true, false);
        tile.setCard(0, read);
        tile.setCard(1, withdraw);

        PlayerAccess access = PlayerAccess.remote(tile, player);
        access.requireRead();
        access.requireWithdraw();
        assertThrows(LuaException.class, access::requireDeposit);
    }

    private static ItemStack card(GameProfile profile, boolean read, boolean withdraw, boolean deposit) {
        ItemStack card = new ItemStack(new ItemPermissionCard());
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound profileTag = new NBTTagCompound();
        NBTUtil.func_152460_a(profileTag, profile);
        tag.setTag(ItemPermissionCard.TAG_PROFILE, profileTag);
        tag.setBoolean(ItemPermissionCard.TAG_GET_STACKS, read);
        tag.setBoolean(ItemPermissionCard.TAG_WITHDRAW, withdraw);
        tag.setBoolean(ItemPermissionCard.TAG_DEPOSIT, deposit);
        card.setTagCompound(tag);
        return card;
    }

    @Test
    void localAccessDoesNotNeedACard() throws Exception {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getGameProfile()).thenReturn(new GameProfile(UUID.randomUUID(), "Alice"));
        when(player.getCommandSenderName()).thenReturn("Alice");
        player.inventory = mock(net.minecraft.entity.player.InventoryPlayer.class);
        tile.setStandingPlayer(player);
        PlayerAccess access = PlayerAccess.local(tile, player);
        access.requireRead();
        access.requireWithdraw();
        access.requireDeposit();
    }

    @Test
    void localAccessEndsWhenThePlayerStepsOff() throws Exception {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getGameProfile()).thenReturn(new GameProfile(UUID.randomUUID(), "Alice"));
        when(player.getCommandSenderName()).thenReturn("Alice");
        player.inventory = mock(net.minecraft.entity.player.InventoryPlayer.class);
        tile.setStandingPlayer(player);
        PlayerAccess access = PlayerAccess.local(tile, player);

        tile.setStandingPlayer(null);
        assertThrows(LuaException.class, access::requireRead);
    }
}
