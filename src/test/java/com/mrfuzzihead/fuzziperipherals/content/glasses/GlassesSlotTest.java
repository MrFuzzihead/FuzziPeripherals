package com.mrfuzzihead.fuzziperipherals.content.glasses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

class GlassesSlotTest {

    @Test
    void readsTerminalFromHelmetSlot() {
        EntityPlayer player = mock(EntityPlayer.class);
        InventoryPlayer inventory = new InventoryPlayer(player);
        player.inventory = inventory;
        ItemGlasses item = new ItemGlasses();
        ItemStack stack = new ItemStack(item);
        TerminalId.set(stack, 12345L);
        inventory.armorInventory[3] = stack;

        assertSame(stack, GlassesSlots.worn(player));
        assertEquals(12345L, GlassesSlots.terminalId(player));
        assertEquals(
            "helmet",
            GlassesSlots.active()
                .getName());
    }
}
