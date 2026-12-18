package com.mrfuzzihead.fuzziperipherals.content.neural;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import baubles.api.IBauble;
import baubles.api.expanded.IBaubleExpanded;

class BaublesNeuralCompatTest {

    @AfterEach
    void reset() {
        BaublesNeuralCompat.resetForTest();
        NeuralSlots.resetForTest();
    }

    @Test
    void noBaublesRuntimeIsInertAndDoesNotThrow() {
        assertFalse(BaublesNeuralCompat.isExpandedAvailable());
        assertFalse(BaublesNeuralCompat.isAvailable());
        BaublesNeuralCompat.registerSlot();
        assertFalse(BaublesNeuralCompat.hasNeuralSlot());

        assertNull(BaublesNeuralCompat.getNeural(null));
        assertNull(BaublesNeuralCompat.getNeural(player()));
        BaublesNeuralCompat.setNeural(null, new ItemStack(new ItemNeuralInterface()));
        BaublesNeuralCompat.setNeural(player(), new ItemStack(new ItemNeuralInterface()));
        assertFalse(NeuralSlots.hasAvailableSlot());
        assertNull(NeuralSlots.worn(player()));
    }

    @Test
    void brainSlotWinsWhenAssignedAndHeadSlotsAreOrderedDeduplicated() {
        if (!BaublesNeuralCompat.isExpandedAvailable()) {
            assertNull(BaublesNeuralCompat.getNeural(player()));
        }
        assertArrayEquals(
            new int[] { 2, 0, 1 },
            BaublesNeuralCompat.rankSlotIndexes(new int[] { 2, 0 }, new int[] { 0, 1 }));
        assertTrue(
            BaublesNeuralCompat.preferredSlotType(new int[] { 3 }, new int[] { 1 })
                .equals(BaublesNeuralCompat.BRAIN_SLOT_TYPE));
        assertTrue(
            BaublesNeuralCompat.preferredSlotType(new int[0], new int[] { 1 })
                .equals(BaublesNeuralCompat.HEAD_SLOT_TYPE));
        assertTrue(
            BaublesNeuralCompat.preferredSlotType(null, null)
                .equals(BaublesNeuralCompat.HEAD_SLOT_TYPE));
        assertArrayEquals(new int[0], BaublesNeuralCompat.rankSlotIndexes(null, null));
    }

    @Test
    void baublesVariantAdvertisesHeadFallbackWhenNoBrainSlotAndStaysIsolated() {
        ItemBaublesNeuralInterface item = new ItemBaublesNeuralInterface();
        ItemStack stack = new ItemStack(item);

        assertArrayEquals(new String[] { BaublesNeuralCompat.HEAD_SLOT_TYPE }, item.getBaubleTypes(stack));
        assertNull(item.getBaubleType(stack));
        assertTrue(item.canEquip(stack, null));
        assertTrue(item.canUnequip(stack, null));
        item.onWornTick(stack, null);
        item.onEquipped(stack, null);
        item.onUnequipped(stack, null);
        assertTrue(item instanceof ItemNeuralInterface);
        assertTrue(item instanceof IBauble);
        assertTrue(item instanceof IBaubleExpanded);
    }

    private static EntityPlayer player() {
        EntityPlayer player = mock(EntityPlayer.class);
        player.inventory = new InventoryPlayer(player);
        return player;
    }
}
