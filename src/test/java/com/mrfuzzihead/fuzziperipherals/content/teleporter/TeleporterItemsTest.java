package com.mrfuzzihead.fuzziperipherals.content.teleporter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

class TeleporterItemsTest {

    @Test
    void upgradeRaisesCapacityAndConsumesOneItem() {
        ItemTeleporterUpgrade upgrade = new ItemTeleporterUpgrade();
        ItemStack stack = new ItemStack(upgrade, 2);
        TileTeleporter tile = new TileTeleporter();
        EntityPlayer player = mock(EntityPlayer.class);
        PlayerCapabilities capabilities = new PlayerCapabilities();
        capabilities.isCreativeMode = false;
        player.capabilities = capabilities;
        World world = mock(World.class);

        assertTrue(upgrade.useOnTeleporter(stack, player, world, tile));
        assertEquals(8, tile.getMaxLinks());
        assertEquals(1, stack.stackSize);
        assertFalse(tile.upgrade());
    }
}
