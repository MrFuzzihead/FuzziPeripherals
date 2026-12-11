package com.mrfuzzihead.fuzziperipherals.content.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;

class ItemPermissionCardTest {

    @Test
    void flagsAreReadFromNbt() {
        ItemStack card = new ItemStack(new ItemPermissionCard());
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean(ItemPermissionCard.TAG_GET_STACKS, true);
        tag.setBoolean(ItemPermissionCard.TAG_WITHDRAW, false);
        tag.setBoolean(ItemPermissionCard.TAG_DEPOSIT, true);
        card.setTagCompound(tag);

        assertTrue(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_GET_STACKS));
        assertFalse(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_WITHDRAW));
        assertTrue(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_DEPOSIT));
        assertTrue(
            ItemPermissionCard.permissions(card)
                .contains("read=true"));
        assertTrue(
            ItemPermissionCard.permissions(card)
                .contains("withdraw=false"));
        assertTrue(
            ItemPermissionCard.permissions(card)
                .contains("deposit=true"));
        assertFalse(ItemPermissionCard.flag(null, ItemPermissionCard.TAG_GET_STACKS));
    }

    @Test
    void rightClickBindsAndSneakCyclesPermissionPresets() {
        ItemStack card = new ItemStack(new ItemPermissionCard());
        World world = mock(World.class);
        GameProfile profile = new GameProfile(UUID.randomUUID(), "Alice");
        EntityPlayer player = mock(EntityPlayer.class);
        when(player.getGameProfile()).thenReturn(profile);
        when(player.getCommandSenderName()).thenReturn("Alice");
        when(player.isSneaking()).thenReturn(false);

        new ItemPermissionCard().onItemRightClick(card, world, player);
        assertTrue(ItemPermissionCard.isOwner(card, player));
        assertFalse(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_GET_STACKS));

        when(player.isSneaking()).thenReturn(true);
        new ItemPermissionCard().onItemRightClick(card, world, player);
        assertTrue(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_GET_STACKS));
        assertFalse(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_WITHDRAW));

        new ItemPermissionCard().onItemRightClick(card, world, player);
        assertTrue(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_WITHDRAW));
        assertFalse(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_DEPOSIT));

        new ItemPermissionCard().onItemRightClick(card, world, player);
        assertTrue(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_GET_STACKS));
        assertFalse(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_WITHDRAW));
        assertTrue(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_DEPOSIT));

        new ItemPermissionCard().onItemRightClick(card, world, player);
        assertTrue(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_GET_STACKS));
        assertTrue(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_WITHDRAW));
        assertTrue(ItemPermissionCard.flag(card, ItemPermissionCard.TAG_DEPOSIT));
    }

    @Test
    void ownershipComparesTheProfileUuid() {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "Alice");
        ItemStack card = new ItemStack(new ItemPermissionCard());
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound profileTag = new NBTTagCompound();
        NBTUtil.func_152460_a(profileTag, profile);
        tag.setTag(ItemPermissionCard.TAG_PROFILE, profileTag);
        card.setTagCompound(tag);

        EntityPlayer owner = mock(EntityPlayer.class);
        when(owner.getGameProfile()).thenReturn(profile);
        EntityPlayer other = mock(EntityPlayer.class);
        when(other.getGameProfile()).thenReturn(new GameProfile(UUID.randomUUID(), "Bob"));

        assertTrue(ItemPermissionCard.isOwner(card, owner));
        assertFalse(ItemPermissionCard.isOwner(card, other));
        assertFalse(ItemPermissionCard.isOwner(card, null));
    }
}
