package com.mrfuzzihead.fuzziperipherals.content.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;
import com.mrfuzzihead.fuzziperipherals.api.rack.TileItemNbt;

import cpw.mods.fml.common.registry.GameRegistry;

class PlayerInterfaceItemNbtTest {

    @BeforeAll
    static void registerTileEntity() {
        GameRegistry.registerTileEntity(PlayerInterfaceTile.class, "fuzziperipherals:test_player_interface_item_nbt");
    }

    @Test
    void tileItemNbtRoundTripsCardsSidesAndPreservesTargetCoordinates() {
        PlayerInterfaceTile tile = new PlayerInterfaceTile();
        ItemStack card = new ItemStack(net.minecraft.init.Items.paper);
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound profile = new NBTTagCompound();
        NBTUtil.func_152460_a(profile, new GameProfile(UUID.randomUUID(), "Alice"));
        tag.setTag(ItemPermissionCard.TAG_PROFILE, profile);
        tag.setBoolean(ItemPermissionCard.TAG_GET_STACKS, true);
        card.setTagCompound(tag);
        tile.setCard(2, card);
        tile.setInputSide(ForgeDirection.NORTH);
        tile.setOutputSide(ForgeDirection.SOUTH);
        tile.xCoord = 10;
        tile.yCoord = 20;
        tile.zCoord = 30;
        assertTrue(tile.hasStoredState());

        ItemStack item = new ItemStack(new Item());
        assertFalse(TileItemNbt.apply(item, new PlayerInterfaceTile()));
        assertNull(TileItemNbt.read(item));
        assertTrue(TileItemNbt.write(item, tile));
        NBTTagCompound stored = TileItemNbt.read(item);
        assertNotNull(stored);
        assertTrue(stored.hasKey("card2", 10));

        PlayerInterfaceTile loaded = new PlayerInterfaceTile();
        loaded.xCoord = 1;
        loaded.yCoord = 2;
        loaded.zCoord = 3;
        assertTrue(TileItemNbt.apply(item, loaded));
        assertEquals(ForgeDirection.NORTH, loaded.getInputSide());
        assertEquals(ForgeDirection.SOUTH, loaded.getOutputSide());
        assertEquals(1, loaded.xCoord);
        assertEquals(2, loaded.yCoord);
        assertEquals(3, loaded.zCoord);
        assertFalse(new PlayerInterfaceTile().hasStoredState());
    }
}
