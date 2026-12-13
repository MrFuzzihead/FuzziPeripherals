package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

class GlassesCaptureEventsAuthTest {

    @Test
    void authorizesOnlyTheCurrentlyWornTerminal() {
        EntityPlayerMP player = mock(EntityPlayerMP.class);
        InventoryPlayer inventory = new InventoryPlayer(player);
        player.inventory = inventory;
        player.worldObj = mock(World.class);
        ItemStack glasses = new ItemStack(new ItemGlasses());
        TerminalId.set(glasses, 99L);
        inventory.armorInventory[3] = glasses;

        assertTrue(GlassesCaptureEvents.isAuthorized(player, 99L));
        assertFalse(GlassesCaptureEvents.isAuthorized(player, 100L));
        assertFalse(GlassesCaptureEvents.isAuthorized(player, 0L));
        assertFalse(GlassesCaptureEvents.isAuthorized(null, 99L));
    }
}
